package com.example.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BackgroundDark
import com.example.viewmodel.AppScreen
import com.example.viewmodel.SnakeGameViewModel
import com.example.viewmodel.SnakeUiState

@Composable
fun GameScreen(
    uiState: SnakeUiState,
    viewModel: SnakeGameViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (uiState.isPlaying && !uiState.isPaused && !uiState.isGameOver) {
            viewModel.pauseGame()
        } else {
            viewModel.navigateTo(AppScreen.HOME)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .testTag("game_screen")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top HUD
            GameHud(
                score = uiState.score,
                highScore = uiState.highScore,
                comboMultiplier = uiState.comboMultiplier,
                comboFraction = uiState.comboFraction,
                snakeLength = uiState.snake.size,
                gameMode = uiState.gameMode,
                timeRemainingSeconds = uiState.timeRemainingSeconds,
                activeBuffs = uiState.activeBuffs,
                onPauseClick = { viewModel.pauseGame() }
            )

            Spacer(modifier = Modifier.height(4.dp))

            // 2. Interactive Game Board
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                SnakeBoardCanvas(
                    snake = uiState.snake,
                    currentDirection = uiState.currentDirection,
                    foods = uiState.foods,
                    obstacles = uiState.obstacles,
                    particles = uiState.particles,
                    activeBuffs = uiState.activeBuffs,
                    skin = uiState.selectedSkin,
                    controlMode = uiState.controlMode,
                    gridWidth = uiState.gridWidth,
                    gridHeight = uiState.gridHeight,
                    tongueTick = uiState.tongueTick,
                    isBoostActive = uiState.isBoostActive,
                    screenShake = uiState.screenShake,
                    onDirectionChange = { dir -> viewModel.onDirectionInput(dir) },
                    onWingTap = { turnLeft -> viewModel.onWingTap(turnLeft) },
                    onTouchSteer = { x, y -> viewModel.onTouchSteer(x, y) }
                )
            }

            // 3. Touchscreen Controls Overlay (D-Pad, Boost button, or gesture indicators)
            TouchControlsOverlay(
                controlMode = uiState.controlMode,
                isBoostActive = uiState.isBoostActive,
                onDirectionChange = { dir -> viewModel.onDirectionInput(dir) },
                onBoostToggle = { boost -> viewModel.setBoostActive(boost) }
            )

            Spacer(modifier = Modifier.height(8.dp))
        }

        // Pause Modal
        if (uiState.isPaused && !uiState.isGameOver) {
            PauseDialog(
                onResume = { viewModel.resumeGame() },
                onRestart = { viewModel.restartCurrentGame() },
                onSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
                onHome = { viewModel.navigateTo(AppScreen.HOME) }
            )
        }

        // Game Over Modal
        if (uiState.isGameOver) {
            GameOverDialog(
                score = uiState.score,
                highScore = uiState.highScore,
                applesEaten = uiState.applesEaten,
                snakeLength = uiState.snake.size,
                survivalSeconds = uiState.survivalSeconds,
                gameMode = uiState.gameMode,
                onRestart = { viewModel.restartCurrentGame() },
                onLeaderboard = { viewModel.navigateTo(AppScreen.LEADERBOARD) },
                onHome = { viewModel.navigateTo(AppScreen.HOME) }
            )
        }
    }
}
