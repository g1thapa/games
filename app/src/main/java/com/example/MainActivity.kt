package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.BrickGameViewModel
import com.example.ui.console.BrickSplashScreen
import com.example.ui.console.HandheldConsoleScreen
import com.example.ui.theme.Brick9999Theme
import com.example.ui.theme.lcdPaletteById
import com.example.ui.theme.shellPaletteById

class MainActivity : ComponentActivity() {
    private val viewModel: BrickGameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            var showSplash by rememberSaveable { mutableStateOf(true) }

            Brick9999Theme(
                shellPalette = shellPaletteById(state.prefs.shellColorId),
                lcdPalette = lcdPaletteById(state.prefs.lcdThemeId),
            ) {
                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(durationMillis = 360),
                    label = "splash_to_console",
                ) { isSplash ->
                    if (isSplash) {
                        BrickSplashScreen(onFinished = { showSplash = false })
                    } else {
                        HandheldConsoleScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
