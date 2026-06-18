package com.boxi.wordunscramble

import android.content.Context

/**
 * Small utility layer that handles the bundled word list and simple validation rules.
 * The game uses the asset list as the dictionary source and validates letters by frequency.
 */
object WordUtils {

    private const val WORDS_ASSET = "words.txt"

    /**
     * Load the word list from assets/words.txt and keep only common dictionary entries.
     */
    fun loadWordList(context: Context): List<String> {
        return context.assets.open(WORDS_ASSET)
            .bufferedReader()
            .use { reader ->
                reader.readLines()
                    .map { it.trim().lowercase() }
                    .filter { it.isNotEmpty() && it.length in 3..9 && it.all(Char::isLetter) }
                    .distinct()
            }
    }

    /**
     * A very small word validator that checks the candidate against the loaded dictionary.
     */
    fun isValidWord(candidate: String, dictionary: Set<String>): Boolean {
        return candidate.lowercase() in dictionary
    }

    /**
     * Verify that the candidate can be formed from the available tiles using each letter only once.
     */
    fun canFormFromLetters(candidate: String, availableLetters: String): Boolean {
        val available = mutableMapOf<Char, Int>()
        for (letter in availableLetters.lowercase()) {
            available[letter] = (available[letter] ?: 0) + 1
        }

        for (letter in candidate.lowercase()) {
            val remaining = available[letter] ?: 0
            if (remaining <= 0) return false
            available[letter] = remaining - 1
        }

        return true
    }

    /**
     * Shuffle the answer into a displayable scramble. The method guarantees the scramble is not
     * identical to the original word.
     */
    fun scrambleWord(word: String): String {
        val letters = word.lowercase().toCharArray().toList()
        var shuffled = letters.shuffled()
        while (shuffled.joinToString("") == word.lowercase()) {
            shuffled = letters.shuffled()
        }
        return shuffled.joinToString("").uppercase()
    }
}
