package com.boxi.wordunscramble

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Difficulty picker. Three color-coded buttons start a fresh playthrough at the chosen level.
 */
@Composable
fun LevelSelectScreen(
    cardColor: Color,
    cardText: Color,
    onSelectLevel: (Level) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Choose a Level",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Each level has 10 words. Clear it to earn a heart!",
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.padding(top = 8.dp, bottom = 28.dp),
            textAlign = TextAlign.Center
        )

        Level.entries.forEach { level ->
            val color = when (level) {
                Level.EASY -> Color(0xFF2ECC71)
                Level.MEDIUM -> Color(0xFFF1C40F)
                Level.HARD -> Color(0xFFE74C3C)
            }
            Button(
                onClick = { onSelectLevel(level) },
                colors = ButtonDefaults.buttonColors(containerColor = color),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .heightIn(min = 60.dp)
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = "${level.emoji}  ${level.displayName}  (${level.minLen}-${level.maxLen} letters)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        TextButton(onClick = onBack, modifier = Modifier.padding(top = 16.dp)) {
            Text("Back", color = Color.White)
        }
    }
}

/**
 * Shown after clearing a level. Awards a single bouncing heart and offers to continue or quit.
 */
@Composable
fun LevelCompleteScreen(
    state: GameUiState,
    cardColor: Color,
    cardText: Color,
    onNextLevel: () -> Unit,
    onMainMenu: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${state.level.emoji} ${state.level.displayName} Complete!",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
        Text(
            text = "You earned a heart!",
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.padding(top = 8.dp)
        )

        BouncyHeart(modifier = Modifier.padding(vertical = 24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(0.9f),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Hearts earned", color = cardText, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                HeartsRow(hearts = state.hearts)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Score: ${state.score}", color = cardText, fontWeight = FontWeight.SemiBold)
            }
        }

        Button(
            onClick = onNextLevel,
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .padding(top = 24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2ECC71))
        ) {
            Text("Next Level", color = Color.White, fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onMainMenu) {
            Text("Main Menu", color = Color.White)
        }
    }
}

/**
 * Shown after all three levels are cleared. Celebrates with all three hearts and the final score.
 */
@Composable
fun GameCompleteScreen(
    state: GameUiState,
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
        Text(
            text = "🏆 You Did It!",
            color = Color.White,
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "All three levels complete!",
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )

        // Three hearts, each bouncing in with a staggered spring.
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) { index ->
                BouncyHeart(delayMillis = index * 180)
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .padding(top = 28.dp),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Final Score", color = cardText, fontWeight = FontWeight.Bold)
                Text("${state.score}", color = cardText, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                Text("High Score: ${state.highScore}", color = cardText, fontWeight = FontWeight.SemiBold)
            }
        }

        Button(
            onClick = onPlayAgain,
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .padding(top = 24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2ECC71))
        ) {
            Text("Play Again", color = Color.White, fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onMainMenu) {
            Text("Main Menu", color = Color.White)
        }
    }
}

/**
 * A ❤️ that springs into view with a bouncy overshoot using [Animatable] and
 * [Spring.DampingRatioMediumBouncy]. An optional [delayMillis] staggers multiple hearts.
 */
@Composable
private fun BouncyHeart(
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
) {
    val scale = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }
    Text(
        text = "❤️",
        fontSize = 64.sp,
        modifier = modifier.scale(scale.value)
    )
}
