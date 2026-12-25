package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.BrickGameViewModel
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
            Brick9999Theme(
                shellPalette = shellPaletteById(state.prefs.shellColorId),
                lcdPalette = lcdPaletteById(state.prefs.lcdThemeId),
            ) {
                HandheldConsoleScreen(viewModel = viewModel)
            }
        }
    }
}
