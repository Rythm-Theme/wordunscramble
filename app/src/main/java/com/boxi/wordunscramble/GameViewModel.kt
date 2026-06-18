package com.boxi.wordunscramble

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel that owns the word list, score, timer, and structured level progression.
 *
 * The game is organized into three difficulty levels (see [Level]). Each level is a session of
 * [Level.rounds] words filtered by length, with no word repeated within the level. Completing a
 * level awards a heart; clearing all three levels completes the game.
 *
 * Word validation, hint generation, scoring, scrambling, and high-score persistence are unchanged
 * from the original single-mode game.
 */
class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("word_unscramble", Context.MODE_PRIVATE)
    private val dictionary = mutableSetOf<String>()
    private var allWords = listOf<String>()
    private var timerJob: Job? = null

    /** Words already served in the current level session, so we never repeat within a level. */
    private val usedWords = mutableSetOf<String>()

    private val _uiState = MutableStateFlow(GameUiState(highScore = prefs.getInt(HIGH_SCORE_KEY, 0)))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        loadWords()
    }

    private fun loadWords() {
        viewModelScope.launch(Dispatchers.IO) {
            val words = WordUtils.loadWordList(getApplication())
            allWords = words
            dictionary.clear()
            dictionary.addAll(words)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(highScore = prefs.getInt(HIGH_SCORE_KEY, 0)) }
            }
        }
    }

    // ---- Level lifecycle -----------------------------------------------------------------------

    /** Start a brand-new playthrough at [level] from the level picker (resets score and hearts). */
    fun selectLevel(level: Level) {
        if (allWords.isEmpty()) return
        startLevel(level, resetProgress = true)
    }

    /** Advance to the next difficulty, carrying score and hearts forward. */
    fun nextLevel() {
        val next = _uiState.value.level.next() ?: return
        startLevel(next, resetProgress = false)
    }

    /** Replay the current level (used by the in-game "New Round" button). */
    fun restartLevel() {
        startLevel(_uiState.value.level, resetProgress = false)
    }

    /** Return to the main menu and stop the round. */
    fun backToMenu() {
        stopTimer()
        _uiState.update { it.copy(phase = GamePhase.MENU, navEvent = null, message = null) }
    }

    private fun startLevel(level: Level, resetProgress: Boolean) {
        if (allWords.isEmpty()) return

        stopTimer()
        usedWords.clear()
        val first = pickWordForLevel(level) ?: return
        usedWords.add(first)

        _uiState.update { current ->
            current.copy(
                phase = GamePhase.PLAYING,
                level = level,
                wordIndex = 1,
                currentWord = first,
                scramble = WordUtils.scrambleWord(first),
                timer = ROUND_SECONDS,
                score = if (resetProgress) 0 else current.score,
                hearts = if (resetProgress) 0 else current.hearts,
                wordsFound = if (resetProgress) 0 else current.wordsFound,
                foundWords = emptySet(),
                message = "${level.emoji} ${level.displayName} level — find ${level.rounds} words!",
                wrongAttempts = 0,
                navEvent = null,
            )
        }
        startTimer()
    }

    private fun pickWordForLevel(level: Level): String? {
        val fresh = allWords.filter { it.length in level.minLen..level.maxLen && it !in usedWords }
        if (fresh.isNotEmpty()) return fresh.random()
        // Fallback (pool exhausted): allow reuse rather than stalling the level.
        return allWords.filter { it.length in level.minLen..level.maxLen }.randomOrNull()
    }

    // ---- Gameplay ------------------------------------------------------------------------------

    fun submitWord(typedWord: String) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING) return

        val candidate = typedWord.trim().lowercase()
        if (candidate.isBlank()) {
            flagWrongAnswer("Type a word before submitting.")
            return
        }

        if (candidate in state.foundWords) {
            flagWrongAnswer("That word was already found.")
            return
        }

        if (!WordUtils.isValidWord(candidate, dictionary)) {
            flagWrongAnswer("Not a valid word. Try again.")
            return
        }

        if (!WordUtils.canFormFromLetters(candidate, state.scramble)) {
            flagWrongAnswer("Those letters do not match the scramble.")
            return
        }

        val points = 10
        val updatedFoundWords = state.foundWords + candidate

        val updatedScore = state.score + points
        val updatedWordsFound = state.wordsFound + 1

        _uiState.update {
            it.copy(
                score = updatedScore,
                wordsFound = updatedWordsFound,
                foundWords = updatedFoundWords,
                message = "Great! +$points points"
            )
        }

        updateHighScore(updatedScore)

        if (candidate == state.currentWord) {
            // The target word for this round is solved: advance the level or finish it.
            if (state.wordIndex >= state.level.rounds) {
                setMessage("Level complete! Awarding your heart…")
                viewModelScope.launch {
                    delay(500)
                    completeLevel()
                }
            } else {
                setMessage("Solved! Loading the next word…")
                viewModelScope.launch {
                    delay(500)
                    advanceWord()
                }
            }
        }
    }

    private fun advanceWord() {
        if (_uiState.value.phase != GamePhase.PLAYING) return

        stopTimer()
        val next = pickWordForLevel(_uiState.value.level) ?: return
        usedWords.add(next)
        _uiState.update {
            it.copy(
                wordIndex = it.wordIndex + 1,
                currentWord = next,
                scramble = WordUtils.scrambleWord(next),
                timer = ROUND_SECONDS,
                message = null
            )
        }
        startTimer()
    }

    private fun completeLevel() {
        stopTimer()
        val current = _uiState.value
        updateHighScore(current.score)
        val isFinalLevel = current.level.next() == null
        _uiState.update {
            it.copy(
                hearts = it.hearts + 1,
                phase = if (isFinalLevel) GamePhase.GAME_COMPLETE else GamePhase.LEVEL_COMPLETE,
                navEvent = if (isFinalLevel) NavEvent.GAME_COMPLETE else NavEvent.LEVEL_COMPLETE,
                message = null,
            )
        }
    }

    fun hint() {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING) return

        val hintText = "Hint: the word starts with ${state.currentWord.first().uppercase()} and has ${state.currentWord.length} letters."
        _uiState.update { it.copy(message = hintText) }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    /** Clear a pending navigation event after the UI has acted on it. */
    fun consumeNavEvent() {
        _uiState.update { it.copy(navEvent = null) }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.phase == GamePhase.PLAYING) {
                delay(1000L)
                val current = _uiState.value
                if (current.phase != GamePhase.PLAYING) break

                val nextTimer = current.timer - 1
                if (nextTimer <= 0) {
                    stopTimer()
                    val finalScore = current.score
                    updateHighScore(finalScore)
                    _uiState.update {
                        it.copy(
                            phase = GamePhase.GAME_OVER,
                            timer = 0,
                            message = "Time is up! Final score: $finalScore",
                            navEvent = NavEvent.GAME_OVER,
                        )
                    }
                    break
                }

                _uiState.update { it.copy(timer = nextTimer) }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun setMessage(message: String) {
        _uiState.update { it.copy(message = message) }
    }

    /** Records an incorrect submission so the UI can flash the input red and shake it. */
    private fun flagWrongAnswer(message: String) {
        _uiState.update { it.copy(message = message, wrongAttempts = it.wrongAttempts + 1) }
    }

    private fun updateHighScore(score: Int) {
        val currentHighScore = prefs.getInt(HIGH_SCORE_KEY, 0)
        if (score > currentHighScore) {
            prefs.edit().putInt(HIGH_SCORE_KEY, score).apply()
            _uiState.update { it.copy(highScore = score) }
        }
    }

    companion object {
        private const val HIGH_SCORE_KEY = "high_score"
    }
}

enum class GamePhase { MENU, PLAYING, LEVEL_COMPLETE, GAME_COMPLETE, GAME_OVER }

/** One-shot navigation signals emitted by the ViewModel for the NavHost to react to. */
enum class NavEvent { LEVEL_COMPLETE, GAME_COMPLETE, GAME_OVER }

/**
 * The three difficulty levels. Each filters the word list by length and runs for [rounds] words.
 */
enum class Level(
    val displayName: String,
    val emoji: String,
    val minLen: Int,
    val maxLen: Int,
    val rounds: Int,
) {
    EASY("Easy", "🟢", 3, 4, 10),
    MEDIUM("Medium", "🟡", 4, 5, 10),
    HARD("Hard", "🔴", 5, 7, 10);

    fun next(): Level? = when (this) {
        EASY -> MEDIUM
        MEDIUM -> HARD
        HARD -> null
    }
}

const val ROUND_SECONDS = 60

data class GameUiState(
    val phase: GamePhase = GamePhase.MENU,
    val level: Level = Level.EASY,
    val wordIndex: Int = 1,
    val currentWord: String = "",
    val scramble: String = "",
    val score: Int = 0,
    val wordsFound: Int = 0,
    val hearts: Int = 0,
    val timer: Int = ROUND_SECONDS,
    val highScore: Int = 0,
    val foundWords: Set<String> = emptySet(),
    val message: String? = null,
    val wrongAttempts: Int = 0,
    val navEvent: NavEvent? = null,
)
