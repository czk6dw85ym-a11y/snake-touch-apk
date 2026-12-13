package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.game.GameScreen
import com.example.ui.help.HowToPlayDialog
import com.example.ui.home.HomeScreen
import com.example.ui.leaderboard.LeaderboardScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.skins.SkinsScreen
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.SnakeGameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                SnakeApp()
            }
        }
    }
}

@Composable
fun SnakeApp(
    viewModel: SnakeGameViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showHowToPlay by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BackgroundDark,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        val screenModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (uiState.currentScreen) {
            AppScreen.HOME -> {
                HomeScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onShowHowToPlay = { showHowToPlay = true },
                    modifier = screenModifier
                )
            }
            AppScreen.GAME -> {
                GameScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    modifier = screenModifier
                )
            }
            AppScreen.LEADERBOARD -> {
                LeaderboardScreen(
                    viewModel = viewModel,
                    onBack = { viewModel.navigateTo(AppScreen.HOME) },
                    modifier = screenModifier
                )
            }
            AppScreen.SKINS -> {
                SkinsScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onBack = { viewModel.navigateTo(AppScreen.HOME) },
                    modifier = screenModifier
                )
            }
            AppScreen.SETTINGS -> {
                SettingsScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onBack = { viewModel.navigateTo(AppScreen.HOME) },
                    modifier = screenModifier
                )
            }
            AppScreen.HOW_TO_PLAY -> {
                HomeScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onShowHowToPlay = { showHowToPlay = true },
                    modifier = screenModifier
                )
            }
        }

        if (showHowToPlay) {
            HowToPlayDialog(onDismiss = { showHowToPlay = false })
        }
    }
}
