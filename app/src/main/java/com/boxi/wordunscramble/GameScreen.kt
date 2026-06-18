package com.boxi.wordunscramble

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Navigation route names for the shared single-activity NavHost. */
private object Routes {
    const val MENU = "menu"
    const val SETTINGS = "settings"
    const val LEVEL_SELECT = "levelSelect"
    const val GAME = "game"
    const val LEVEL_COMPLETE = "levelComplete"
    const val GAME_COMPLETE = "gameComplete"
    const val GAME_OVER = "gameOver"
}

/**
 * Single-activity app shell. Hosts the NavHost and owns a single shared [GameViewModel] so that
 * level progression, score, and hearts persist across every screen. The background gradient,
 * status-bar padding, and the toast-style message banner wrap all routes.
 */
@Composable
fun WordUnscrambleApp(
    viewModel: GameViewModel = viewModel(),
    darkThemeEnabled: Boolean = false,
    onDarkThemeChanged: (Boolean) -> Unit = {},
    onExitApp: () -> Unit = {},
) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsState()
    val message = state.message.orEmpty()

    // Back button: never close abruptly. Confirm first; from any in-game screen the user is
    // returned to the main menu, and only a confirmed back press on the menu exits the app.
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val onMenu = currentRoute == null || currentRoute == Routes.MENU
    var showExitDialog by remember { mutableStateOf(false) }

    BackHandler { showExitDialog = true }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(if (onMenu) "Exit Word Unscramble?" else "Leave the game?") },
            text = {
                Text(
                    if (onMenu) "Are you sure you want to exit the app?"
                    else "Return to the main menu? Your current round progress will be lost."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    if (onMenu) {
                        onExitApp()
                    } else {
                        viewModel.backToMenu()
                        navController.navigate(Routes.MENU) {
                            popUpTo(Routes.MENU) { inclusive = true }
                        }
                    }
                }) {
                    Text(if (onMenu) "Exit" else "Main Menu")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val backgroundGradient = if (darkThemeEnabled) {
        listOf(Color(0xFF07111F), Color(0xFF12263A), Color(0xFF1B3B5A))
    } else {
        listOf(Color(0xFF0B4F8A), Color(0xFF1F6FB8), Color(0xFF81C4FF))
    }
    val cardColor = if (darkThemeEnabled) Color(0xCC102A44) else Color(0xCCFFFFFF)
    val cardText = if (darkThemeEnabled) Color.White else Color(0xFF12335A)

    LaunchedEffect(message) {
        // Show hints and warnings as a toast-style banner for 10 seconds, then dismiss.
        if (message.isNotBlank()) {
            delay(10_000)
            viewModel.consumeMessage()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(backgroundGradient)
            )
            // Keep content below the system status bar (time, battery, signal icons).
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            Box(modifier = Modifier.weight(1f)) {
                NavHost(navController = navController, startDestination = Routes.MENU) {
                    composable(Routes.MENU) {
                        MenuScreen(
                            darkThemeEnabled = darkThemeEnabled,
                            cardColor = cardColor,
                            cardText = cardText,
                            onPlay = { navController.navigate(Routes.LEVEL_SELECT) },
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            darkThemeEnabled = darkThemeEnabled,
                            cardColor = cardColor,
                            cardText = cardText,
                            onDarkThemeChanged = onDarkThemeChanged,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(Routes.LEVEL_SELECT) {
                        LevelSelectScreen(
                            cardColor = cardColor,
                            cardText = cardText,
                            onSelectLevel = { level ->
                                viewModel.selectLevel(level)
                                navController.navigate(Routes.GAME) {
                                    popUpTo(Routes.LEVEL_SELECT) { inclusive = true }
                                }
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(Routes.GAME) {
                        GamePlayRoute(
                            viewModel = viewModel,
                            state = state,
                            darkThemeEnabled = darkThemeEnabled,
                            cardColor = cardColor,
                            cardText = cardText,
                            navController = navController,
                        )
                    }

                    composable(Routes.LEVEL_COMPLETE) {
                        LevelCompleteScreen(
                            state = state,
                            cardColor = cardColor,
                            cardText = cardText,
                            onNextLevel = {
                                viewModel.nextLevel()
                                navController.navigate(Routes.GAME) {
                                    popUpTo(Routes.LEVEL_COMPLETE) { inclusive = true }
                                }
                            },
                            onMainMenu = {
                                viewModel.backToMenu()
                                navController.navigate(Routes.MENU) {
                                    popUpTo(Routes.MENU) { inclusive = true }
                                }
                            },
                        )
                    }

                    composable(Routes.GAME_COMPLETE) {
                        GameCompleteScreen(
                            state = state,
                            cardColor = cardColor,
                            cardText = cardText,
                            onPlayAgain = {
                                navController.navigate(Routes.LEVEL_SELECT) {
                                    popUpTo(Routes.MENU)
                                }
                            },
                            onMainMenu = {
                                viewModel.backToMenu()
                                navController.navigate(Routes.MENU) {
                                    popUpTo(Routes.MENU) { inclusive = true }
                                }
                            },
                        )
                    }

                    composable(Routes.GAME_OVER) {
                        GameOverScreen(
                            score = state.score,
                            highScore = state.highScore,
                            hearts = state.hearts,
                            darkThemeEnabled = darkThemeEnabled,
                            cardColor = cardColor,
                            cardText = cardText,
                            onPlayAgain = {
                                navController.navigate(Routes.LEVEL_SELECT) {
                                    popUpTo(Routes.MENU)
                                }
                            },
                            onMainMenu = {
                                viewModel.backToMenu()
                                navController.navigate(Routes.MENU) {
                                    popUpTo(Routes.MENU) { inclusive = true }
                                }
                            },
                        )
                    }
                }
            }
            AdMobBanner(modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
        }

        if (message.isNotBlank()) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF173A77)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = message,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    fontSize = 14.sp
                )
            }
        }
    }
}

/**
 * Hosts the in-game play screen, owns the transient input/tile state, and reacts to one-shot
 * navigation events (level complete, game complete, time up) emitted by the ViewModel.
 */
@Composable
private fun GamePlayRoute(
    viewModel: GameViewModel,
    state: GameUiState,
    darkThemeEnabled: Boolean,
    cardColor: Color,
    cardText: Color,
    navController: NavHostController,
) {
    var input by rememberSaveable { mutableStateOf("") }
    val usedIndices = remember { mutableStateListOf<Int>() }

    LaunchedEffect(state.navEvent) {
        when (state.navEvent) {
            NavEvent.LEVEL_COMPLETE -> {
                navController.navigate(Routes.LEVEL_COMPLETE) {
                    popUpTo(Routes.GAME) { inclusive = true }
                }
                viewModel.consumeNavEvent()
            }
            NavEvent.GAME_COMPLETE -> {
                navController.navigate(Routes.GAME_COMPLETE) {
                    popUpTo(Routes.GAME) { inclusive = true }
                }
                viewModel.consumeNavEvent()
            }
            NavEvent.GAME_OVER -> {
                navController.navigate(Routes.GAME_OVER) {
                    popUpTo(Routes.GAME) { inclusive = true }
                }
                viewModel.consumeNavEvent()
            }
            null -> {}
        }
    }

    GamePlayScreen(
        state = state,
        input = input,
        darkThemeEnabled = darkThemeEnabled,
        cardColor = cardColor,
        cardText = cardText,
        onInputChange = { value -> input = value.uppercase() },
        usedIndices = usedIndices,
        onTileTap = { index, letter ->
            if (index !in usedIndices) {
                usedIndices.add(index)
                input += letter
            }
        },
        onDelete = {
            if (input.isNotEmpty()) {
                input = input.dropLast(1)
                if (usedIndices.isNotEmpty()) usedIndices.removeAt(usedIndices.lastIndex)
            }
        },
        onSubmit = {
            viewModel.submitWord(input)
            input = ""
            usedIndices.clear()
        },
        onHint = { viewModel.hint() },
        onReset = { viewModel.restartLevel(); input = ""; usedIndices.clear() },
        onMessageConsumed = { viewModel.consumeMessage() },
    )
}

/**
 * Premium animated title: gold→white shimmer sweep, infinite scale pulse, blinking gold glow,
 * and a crown above the heading to emphasize the premium feel.
 */
@Composable
private fun PremiumTitle(text: String) {
    val gold = Color(0xFFFFD700)
    val amber = Color(0xFFFFB300)

    val transition = rememberInfiniteTransition(label = "premiumTitle")

    // Shimmer sweep: a moving gold/white gradient that travels across the text.
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer"
    )
    // Subtle scale pulse to make the title feel alive.
    val scale by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    // Blinking/pulsing gold glow behind the text.
    val glowAlpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(amber, gold, Color.White, gold, amber),
        start = Offset(shimmer, 0f),
        end = Offset(shimmer + 500f, 0f),
        tileMode = TileMode.Mirror
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "👑", fontSize = 34.sp, modifier = Modifier.padding(bottom = 2.dp))
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                fontSize = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .scale(scale)
                    .drawBehind {
                        // Soft blurred gold glow halo behind the title.
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(gold.copy(alpha = glowAlpha), Color.Transparent),
                                center = center,
                                radius = size.maxDimension * 0.75f
                            ),
                            radius = size.maxDimension * 0.75f
                        )
                    },
                style = TextStyle(
                    brush = shimmerBrush,
                    shadow = Shadow(
                        color = gold.copy(alpha = 0.7f),
                        offset = Offset(0f, 0f),
                        blurRadius = 24f
                    )
                )
            )
        }
    }
}

@Composable
private fun MenuScreen(
    darkThemeEnabled: Boolean,
    cardColor: Color,
    cardText: Color,
    onPlay: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Open settings",
                tint = Color.White
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        PremiumTitle(text = stringResource(R.string.title))
        Text(
            text = stringResource(R.string.subtitle),
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.padding(top = 8.dp, bottom = 28.dp),
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onPlay,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2ECC71)),
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .heightIn(min = 56.dp)
        ) {
            Text(text = stringResource(R.string.play), color = Color.White, fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onOpenSettings) {
            Text(text = "Settings", color = Color.White)
        }
        TextButton(onClick = { /* compact help dialog */ }) {
            Text(text = stringResource(R.string.how_to_play), color = Color.White)
        }
        Card(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .padding(top = 18.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(
                text = stringResource(R.string.how_to_play_text),
                color = cardText,
                modifier = Modifier.padding(16.dp),
                textAlign = TextAlign.Start,
                fontSize = 14.sp
            )
        }
        }
    }
}

@Composable
private fun GamePlayScreen(
    state: GameUiState,
    input: String,
    darkThemeEnabled: Boolean,
    cardColor: Color,
    cardText: Color,
    onInputChange: (String) -> Unit,
    usedIndices: List<Int>,
    onTileTap: (Int, String) -> Unit,
    onDelete: () -> Unit,
    onSubmit: () -> Unit,
    onHint: () -> Unit,
    onReset: () -> Unit,
    onMessageConsumed: () -> Unit,
) {
    // Red border + shake feedback when a submission is wrong; cleared as soon as the user types again.
    var showError by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(state.wrongAttempts) {
        if (state.wrongAttempts > 0) {
            showError = true
            repeat(3) {
                shakeOffset.animateTo(18f, tween(50))
                shakeOffset.animateTo(-18f, tween(50))
            }
            shakeOffset.animateTo(0f, tween(50))
        }
    }
    val clearError = { showError = false }

    Column(modifier = Modifier.fillMaxSize()) {
        // Shift the layout down slightly so the header sits clearly below the status bar.
        Spacer(modifier = Modifier.height(24.dp))

        // Level badge + cumulative hearts earned across levels.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LevelBadge(level = state.level)
            HeartsRow(hearts = state.hearts)
        }

        // Word progress within the level + running score.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Word ${state.wordIndex}/${state.level.rounds}",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.score_label, state.score),
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        LinearProgressIndicator(
            progress = { state.wordIndex.toFloat() / state.level.rounds.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            color = Color(0xFF2ECC71),
            trackColor = Color.White.copy(alpha = 0.25f),
        )

        Text(
            text = "Timer: ${state.timer}s",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp)
        )

        Text(
            text = "Find the hidden word using all letters",
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            state.scramble.toCharArray().forEachIndexed { index, ch ->
                val isUsed = index in usedIndices
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(4.dp, RoundedCornerShape(12.dp))
                        .background(
                            if (isUsed) Color(0xFFB7B7B7) else Color(0xFFFFD54F),
                            RoundedCornerShape(12.dp)
                        )
                        .border(1.dp, Color(0xFF8E6B00), RoundedCornerShape(12.dp))
                        .clickable(enabled = !isUsed) { clearError(); onTileTap(index, ch.toString()) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(ch.toString(), color = Color(0xFF11355B), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }

        OutlinedTextField(
            value = input,
            onValueChange = { clearError(); onInputChange(it.uppercase()) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp)
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            placeholder = { Text(stringResource(R.string.enter_word)) },
            singleLine = true,
            readOnly = true,
            isError = showError,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = if (showError) Color.Red else Color(0xFF2ECC71),
                unfocusedBorderColor = if (showError) Color.Red else Color.White,
                errorBorderColor = Color.Red,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = Color.White
            ),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
        )

        Text(
            text = "On-screen keyboard",
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
        )

        val keyboardRows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            keyboardRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { letter ->
                        KeyboardKey(
                            label = letter.toString(),
                            onClick = { clearError(); onInputChange(input + letter) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KeyboardKey(
                    label = "DELETE",
                    onClick = { clearError(); onDelete() },
                    modifier = Modifier.weight(1.2f)
                )
                KeyboardKey(
                    label = "ENTER",
                    onClick = onSubmit,
                    modifier = Modifier.weight(1.8f)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSubmit,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2ECC71))
            ) {
                Text(stringResource(R.string.submit), color = Color.White, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onHint,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White)
            ) {
                Text(stringResource(R.string.hint), color = Color(0xFF1F6FB8), fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onDelete,
                modifier = Modifier.weight(0.8f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7E57C2))
            ) {
                Text(stringResource(R.string.delete), color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Button(
            onClick = onReset,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF173A77))
        ) {
            Text("New Round", color = Color.White, fontWeight = FontWeight.Bold)
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xCC173A77)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(
                text = "High score: ${state.highScore}",
                color = Color.White,
                modifier = Modifier.padding(12.dp),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun KeyboardKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 42.dp)
            .fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7E57C2)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Color-coded pill showing the current difficulty (🟢 Easy / 🟡 Medium / 🔴 Hard). */
@Composable
internal fun LevelBadge(level: Level) {
    val badgeColor = when (level) {
        Level.EASY -> Color(0xFF2ECC71)
        Level.MEDIUM -> Color(0xFFF1C40F)
        Level.HARD -> Color(0xFFE74C3C)
    }
    Box(
        modifier = Modifier
            .background(badgeColor, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = "${level.emoji} ${level.displayName}",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
    }
}

/** Shows the three level hearts, filling them as levels are completed. */
@Composable
internal fun HeartsRow(hearts: Int, large: Boolean = false) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(3) { index ->
            Text(
                text = if (index < hearts) "❤️" else "🤍",
                fontSize = if (large) 40.sp else 18.sp
            )
        }
    }
}

@Composable
private fun SettingsScreen(
    darkThemeEnabled: Boolean,
    cardColor: Color,
    cardText: Color,
    onDarkThemeChanged: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Settings",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Enable dark theme for the full game experience.",
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
            textAlign = TextAlign.Center
        )

        Card(
            modifier = Modifier.fillMaxWidth(0.9f),
            colors = CardDefaults.cardColors(containerColor = Color(0xCCFFFFFF)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Dark theme", color = cardText, fontWeight = FontWeight.Bold)
                    Text("Turn on a darker look for the game screen.", color = if (darkThemeEnabled) Color(0xFFEAF4FF) else Color(0xFF335D8D), fontSize = 13.sp)
                }
                Switch(
                    checked = darkThemeEnabled,
                    onCheckedChange = onDarkThemeChanged
                )
            }
        }

        Button(
            onClick = onBack,
            modifier = Modifier.padding(top = 20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2ECC71))
        ) {
            Text("Back", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun GameOverScreen(
    score: Int,
    highScore: Int,
    hearts: Int,
    darkThemeEnabled: Boolean,
    cardColor: Color,
    cardText: Color,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.game_over), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.final_score, score), color = Color.White, fontSize = 18.sp, modifier = Modifier.padding(top = 10.dp))
        Text(stringResource(R.string.high_score, highScore), color = Color.White.copy(alpha = 0.9f), modifier = Modifier.padding(top = 4.dp))
        Box(modifier = Modifier.padding(top = 16.dp)) {
            HeartsRow(hearts = hearts)
        }
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .padding(top = 16.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(
                text = "Hearts earned: $hearts / 3",
                color = cardText,
                modifier = Modifier.padding(16.dp),
                fontWeight = FontWeight.SemiBold
            )
        }
        Button(
            onClick = onPlayAgain,
            modifier = Modifier.padding(top = 24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2ECC71))
        ) {
            Text(stringResource(R.string.play_again), color = Color.White, fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onMainMenu) {
            Text("Main Menu", color = Color.White)
        }
    }
}

@Composable
fun AdMobBanner(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { context ->
                AdView(context).apply {
                    setAdSize(AdSize.BANNER)
                    adUnitId = "ca-app-pub-5904874890723934/4675975707"
                    loadAd(AdRequest.Builder().build())
                }
            }
        )
    }
}
