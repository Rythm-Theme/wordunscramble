package com.boxi.wordunscramble

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.boxi.wordunscramble.ui.theme.WordunscrambleTheme
import com.google.android.gms.ads.MobileAds

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize the Mobile Ads SDK
        MobileAds.initialize(this) {}

        // Edge-to-edge: let Compose handle insets so content renders safely around system bars.
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val prefs = getSharedPreferences("word_unscramble", MODE_PRIVATE)

        setContent {
            var darkThemeEnabled by remember { mutableStateOf(prefs.getBoolean("dark_theme", false)) }

            WordunscrambleTheme(darkTheme = darkThemeEnabled) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    WordUnscrambleApp(
                        darkThemeEnabled = darkThemeEnabled,
                        onDarkThemeChanged = { enabled ->
                            darkThemeEnabled = enabled
                            prefs.edit().putBoolean("dark_theme", enabled).apply()
                        },
                        onExitApp = { finish() }
                    )
                }
            }
        }
    }
}