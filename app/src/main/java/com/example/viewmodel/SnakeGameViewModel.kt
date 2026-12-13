package com.example.viewmodel

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundFxManager
import com.example.data.LifetimeStats
import com.example.data.ScoreEntity
import com.example.data.SnakeDatabase
import com.example.data.SnakePreferences
import com.example.model.ActiveBuff
import com.example.model.ControlMode
import com.example.model.Direction
import com.example.model.Food
import com.example.model.FoodType
import com.example.model.GameMode
import com.example.model.Obstacle
import com.example.model.ObstacleType
import com.example.model.Particle
import com.example.model.Position
import com.example.model.SnakeSkin
import com.example.util.HapticHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class AppScreen {
    HOME,
    GAME,
    LEADERBOARD,
    SKINS,
    SETTINGS,
    HOW_TO_PLAY
}

data class SnakeUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false,
    val score: Int = 0,
    val highScore: Int = 0,
    val applesEaten: Int = 0,
    val comboMultiplier: Int = 1,
    val comboFraction: Float = 0f,
    val gameMode: GameMode = GameMode.CLASSIC,
    val controlMode: ControlMode = ControlMode.SWIPE,
    val selectedSkin: SnakeSkin = SnakeSkin.NEON_VIPER,
    val timeRemainingSeconds: Int = 60,
    val survivalSeconds: Int = 0,
    val snake: List<Position> = emptyList(),
    val currentDirection: Direction = Direction.RIGHT,
    val foods: List<Food> = emptyList(),
    val obstacles: List<Obstacle> = emptyList(),
    val activeBuffs: List<ActiveBuff> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val screenShake: Float = 0f,
    val isBoostActive: Boolean = false,
    val tongueTick: Int = 0,
    val gridWidth: Int = 20,
    val gridHeight: Int = 24,
    val wallWrap: Boolean = false,
    val totalApplesLifetime: Int = 0,
    val lifetimeStats: LifetimeStats? = null
)

class SnakeGameViewModel(application: Application) : AndroidViewModel(application) {

    private val db = SnakeDatabase.getInstance(application)
    private val scoreDao = db.scoreDao()
    private val prefs = SnakePreferences(application)
    val soundFx = SoundFxManager()
    val haptics = HapticHelper(application)

    private val _uiState = MutableStateFlow(
        SnakeUiState(
            controlMode = prefs.controlMode,
            selectedSkin = prefs.selectedSkin,
            gameMode = prefs.lastGameMode,
            wallWrap = prefs.isWallWrapEnabled,
            gridWidth = prefs.gridColumns,
            gridHeight = prefs.gridRows
        )
    )
    val uiState: StateFlow<SnakeUiState> = _uiState.asStateFlow()

    val topScoresFlow = scoreDao.getAllTopScores(10).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private var gameLoopJob: Job? = null
    private var comboJob: Job? = null
    private var timeAttackJob: Job? = null
    private var particleJob: Job? = null

    private val inputQueue = ArrayDeque<Direction>(3)
    private var lastFoodSpawnMillis = 0L
    private var lastEatTimeMillis = 0L
    private var lastStepTime = 0L

    init {
        soundFx.isSoundEnabled = prefs.isSoundEnabled
        haptics.isHapticsEnabled = prefs.isHapticsEnabled
        loadLifetimeStats()
        loadHighScore(prefs.lastGameMode)
    }

    private fun loadHighScore(mode: GameMode) {
        viewModelScope.launch {
            val high = scoreDao.getHighScoreForMode(mode.name) ?: 0
            _uiState.value = _uiState.value.copy(highScore = high)
        }
    }

    fun loadLifetimeStats() {
        viewModelScope.launch {
            val games = scoreDao.getTotalGames()
            val apples = scoreDao.getTotalApplesEaten()
            val high = scoreDao.getGlobalHighScore()
            val maxLen = scoreDao.getLongestSnake()
            _uiState.value = _uiState.value.copy(
                totalApplesLifetime = apples,
                lifetimeStats = LifetimeStats(
                    totalGames = games,
                    totalScore = 0,
                    totalApples = apples,
                    highestScore = high,
                    longestSnake = maxLen
                )
            )
        }
    }

    fun navigateTo(screen: AppScreen) {
        if (screen != AppScreen.GAME && _uiState.value.isPlaying) {
            pauseGame()
        }
        if (screen == AppScreen.LEADERBOARD) {
            loadLifetimeStats()
        }
        _uiState.value = _uiState.value.copy(currentScreen = screen)
    }

    fun selectGameMode(mode: GameMode) {
        prefs.lastGameMode = mode
        _uiState.value = _uiState.value.copy(gameMode = mode)
        loadHighScore(mode)
    }

    fun selectControlMode(mode: ControlMode) {
        prefs.controlMode = mode
        _uiState.value = _uiState.value.copy(controlMode = mode)
    }

    fun selectSkin(skin: SnakeSkin) {
        prefs.selectedSkin = skin
        _uiState.value = _uiState.value.copy(selectedSkin = skin)
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.isSoundEnabled = enabled
        soundFx.isSoundEnabled = enabled
    }

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.isHapticsEnabled = enabled
        haptics.isHapticsEnabled = enabled
    }

    fun setWallWrapEnabled(enabled: Boolean) {
        prefs.isWallWrapEnabled = enabled
        _uiState.value = _uiState.value.copy(wallWrap = enabled)
    }

    fun setGridDimensions(columns: Int, rows: Int) {
        prefs.gridColumns = columns
        prefs.gridRows = rows
        _uiState.value = _uiState.value.copy(gridWidth = columns, gridHeight = rows)
    }

    fun startNewGame(mode: GameMode = _uiState.value.gameMode) {
        selectGameMode(mode)
        inputQueue.clear()

        val width = _uiState.value.gridWidth
        val height = _uiState.value.gridHeight
        val startX = width / 2
        val startY = height / 2

        val initialSnake = listOf(
            Position(startX, startY),
            Position(startX - 1, startY),
            Position(startX - 2, startY)
        )

        val obstacles = if (mode == GameMode.MAZE) generateMazeObstacles(width, height) else emptyList()

        _uiState.value = _uiState.value.copy(
            currentScreen = AppScreen.GAME,
            isPlaying = true,
            isPaused = false,
            isGameOver = false,
            score = 0,
            applesEaten = 0,
            comboMultiplier = 1,
            comboFraction = 0f,
            survivalSeconds = 0,
            timeRemainingSeconds = 60,
            snake = initialSnake,
            currentDirection = Direction.RIGHT,
            obstacles = obstacles,
            activeBuffs = emptyList(),
            particles = emptyList(),
            screenShake = 0f,
            isBoostActive = false,
            foods = emptyList()
        )

        // Spawn initial food
        spawnFood(isInitial = true)

        startGameLoop()
        startParticleLoop()

        if (mode == GameMode.TIME_ATTACK) {
            startTimeAttackTimer()
        }
    }

    fun pauseGame() {
        if (!_uiState.value.isPlaying || _uiState.value.isGameOver) return
        _uiState.value = _uiState.value.copy(isPaused = true)
        gameLoopJob?.cancel()
        timeAttackJob?.cancel()
    }

    fun resumeGame() {
        if (!_uiState.value.isPlaying || _uiState.value.isGameOver) return
        _uiState.value = _uiState.value.copy(isPaused = false)
        startGameLoop()
        if (_uiState.value.gameMode == GameMode.TIME_ATTACK) {
            startTimeAttackTimer()
        }
    }

    fun setBoostActive(active: Boolean) {
        if (_uiState.value.isBoostActive != active) {
            _uiState.value = _uiState.value.copy(isBoostActive = active)
            if (active) {
                soundFx.playBoost()
                haptics.tick()
            }
        }
    }

    // Touch controls input
    fun onDirectionInput(newDirection: Direction) {
        val state = _uiState.value
        if (!state.isPlaying || state.isPaused || state.isGameOver) return

        val referenceDirection = if (inputQueue.isNotEmpty()) inputQueue.last else state.currentDirection

        if (!newDirection.isOpposite(referenceDirection) && newDirection != referenceDirection) {
            if (inputQueue.size < 2) {
                inputQueue.add(newDirection)
                soundFx.playTurn()
                haptics.tick()
            }
        }
    }

    // Wing Tap control (tap left to turn CCW, tap right to turn CW)
    fun onWingTap(turnLeft: Boolean) {
        val state = _uiState.value
        if (!state.isPlaying || state.isPaused || state.isGameOver) return
        val current = if (inputQueue.isNotEmpty()) inputQueue.last else state.currentDirection
        val target = if (turnLeft) current.turnLeft() else current.turnRight()
        onDirectionInput(target)
    }

    // Steer towards touchscreen touch coordinate
    fun onTouchSteer(touchGridX: Float, touchGridY: Float) {
        val state = _uiState.value
        if (!state.isPlaying || state.isPaused || state.isGameOver || state.snake.isEmpty()) return

        val head = state.snake.first()
        val dx = touchGridX - head.x
        val dy = touchGridY - head.y

        val targetDir = if (abs(dx) > abs(dy)) {
            if (dx > 0) Direction.RIGHT else Direction.LEFT
        } else {
            if (dy > 0) Direction.DOWN else Direction.UP
        }
        onDirectionInput(targetDir)
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var tickCount = 0
            while (isActive && _uiState.value.isPlaying && !_uiState.value.isPaused && !_uiState.value.isGameOver) {
                // Determine step delay based on buffs and boost
                val baseSpeed = when (_uiState.value.gameMode) {
                    GameMode.TIME_ATTACK -> 120L
                    GameMode.MAZE -> 145L
                    else -> (150L - (_uiState.value.snake.size * 0.8f).toLong()).coerceAtLeast(80L)
                }

                val hasSlowBuff = _uiState.value.activeBuffs.any { it.foodType == FoodType.ICE_BERRY }
                val hasSpeedBuff = _uiState.value.activeBuffs.any { it.foodType == FoodType.CHILLI_RUSH }
                val isBoost = _uiState.value.isBoostActive

                var effectiveSpeed = baseSpeed
                if (hasSlowBuff) effectiveSpeed = (effectiveSpeed * 1.45f).toLong()
                if (hasSpeedBuff) effectiveSpeed = (effectiveSpeed * 0.65f).toLong()
                if (isBoost) effectiveSpeed = (effectiveSpeed * 0.60f).toLong()

                delay(effectiveSpeed.coerceAtLeast(45L))

                stepGame()

                tickCount++
                if (tickCount % 7 == 0) {
                    // increment survival time
                    _uiState.value = _uiState.value.copy(
                        survivalSeconds = _uiState.value.survivalSeconds + 1,
                        tongueTick = (tickCount / 7) % 6
                    )
                    cleanExpiredBuffsAndFoods()
                }

                // Periodically spawn frenzy items
                if (_uiState.value.gameMode == GameMode.FRENZY && tickCount % 22 == 0) {
                    spawnFood(isSpecial = true)
                }

                // Magnet effect pull
                if (_uiState.value.activeBuffs.any { it.foodType == FoodType.MAGNET_STAR } && tickCount % 3 == 0) {
                    pullFoodsTowardsHead()
                }
            }
        }
    }

    private fun stepGame() {
        val state = _uiState.value
        if (state.snake.isEmpty()) return

        // Pop next buffered direction if available
        val dir = if (inputQueue.isNotEmpty()) {
            val next = inputQueue.poll()
            if (!next.isOpposite(state.currentDirection)) next else state.currentDirection
        } else {
            state.currentDirection
        }

        val head = state.snake.first()
        var nextX = head.x + dir.dx
        var nextY = head.y + dir.dy

        val isGhostActive = state.activeBuffs.any { it.foodType == FoodType.GHOST_SHROOM }

        // Wall wrapping or wall collision
        if (state.wallWrap || isGhostActive) {
            nextX = (nextX + state.gridWidth) % state.gridWidth
            nextY = (nextY + state.gridHeight) % state.gridHeight
        } else {
            // Check wall collision
            if (nextX < 0 || nextX >= state.gridWidth || nextY < 0 || nextY >= state.gridHeight) {
                triggerGameOver("Crashed into boundary wall!")
                return
            }
        }

        var nextPos = Position(nextX, nextY)

        // Portal Teleportation
        val portal = state.obstacles.find { it.position == nextPos && it.portalTarget != null }
        if (portal != null) {
            nextPos = portal.portalTarget!!
            soundFx.playTurn()
            createTeleportParticles(portal.position.x.toFloat(), portal.position.y.toFloat())
        } else {
            // Obstacle wall collision
            val hitObstacle = state.obstacles.any { it.position == nextPos && it.type == ObstacleType.WALL }
            if (hitObstacle && !isGhostActive) {
                triggerGameOver("Crashed into stone barrier!")
                return
            }
        }

        // Self collision check
        val hitSelf = state.snake.dropLast(1).contains(nextPos)
        if (hitSelf && !isGhostActive) {
            triggerGameOver("Collided with your own tail!")
            return
        }

        // Check food collection
        val eatenFood = state.foods.find { it.position == nextPos }
        val newSnake = ArrayList<Position>()
        newSnake.add(nextPos)

        if (eatenFood != null) {
            handleFoodEaten(eatenFood)
            newSnake.addAll(state.snake)
            for (g in 1 until eatenFood.type.growth) {
                newSnake.add(state.snake.last())
            }
            val remainingFoods = state.foods.filter { it.id != eatenFood.id }
            _uiState.value = _uiState.value.copy(foods = remainingFoods)
            // Ensure at least one normal apple remains on board
            if (remainingFoods.none { it.type == FoodType.NORMAL_APPLE }) {
                spawnFood(isInitial = false)
            }
        } else {
            newSnake.addAll(state.snake.dropLast(1))
        }

        _uiState.value = _uiState.value.copy(
            snake = newSnake,
            currentDirection = dir
        )
    }

    private fun handleFoodEaten(food: Food) {
        val now = System.currentTimeMillis()
        val foodType = food.type

        // Combo Multiplier logic
        val combo = if (now - lastEatTimeMillis < 3500L) {
            (_uiState.value.comboMultiplier + 1).coerceAtMost(4)
        } else {
            1
        }
        lastEatTimeMillis = now
        resetComboTimer()

        val pointsToAdd = foodType.points * combo
        val newScore = (_uiState.value.score + pointsToAdd).coerceAtLeast(0)
        val newApples = _uiState.value.applesEaten + 1

        val newHigh = maxOf(_uiState.value.highScore, newScore)

        // Haptics & Audio
        when (foodType) {
            FoodType.NORMAL_APPLE -> {
                soundFx.playEat()
                haptics.eat()
            }
            FoodType.GOLDEN_APPLE -> {
                soundFx.playGoldenApple()
                haptics.powerup()
                if (_uiState.value.gameMode == GameMode.TIME_ATTACK) {
                    _uiState.value = _uiState.value.copy(
                        timeRemainingSeconds = _uiState.value.timeRemainingSeconds + 6
                    )
                }
            }
            FoodType.BOMB -> {
                soundFx.playBomb()
                haptics.crash()
                triggerScreenShake()
            }
            else -> {
                soundFx.playPowerup()
                haptics.powerup()
            }
        }

        // Apply active buffs
        val updatedBuffs = _uiState.value.activeBuffs.toMutableList()
        if (foodType.durationSeconds > 0 && foodType != FoodType.GOLDEN_APPLE) {
            updatedBuffs.removeAll { it.foodType == foodType }
            updatedBuffs.add(
                ActiveBuff(
                    foodType = foodType,
                    startMillis = now,
                    durationMillis = foodType.durationSeconds * 1000L
                )
            )
        }

        createEatParticles(food.position.x.toFloat(), food.position.y.toFloat(), foodType.color)

        _uiState.value = _uiState.value.copy(
            score = newScore,
            highScore = newHigh,
            applesEaten = newApples,
            comboMultiplier = combo,
            activeBuffs = updatedBuffs
        )
    }

    private fun resetComboTimer() {
        comboJob?.cancel()
        comboJob = viewModelScope.launch {
            val totalSteps = 35
            for (i in totalSteps downTo 0) {
                delay(100L)
                _uiState.value = _uiState.value.copy(comboFraction = i.toFloat() / totalSteps)
            }
            _uiState.value = _uiState.value.copy(comboMultiplier = 1, comboFraction = 0f)
        }
    }

    private fun startTimeAttackTimer() {
        timeAttackJob?.cancel()
        timeAttackJob = viewModelScope.launch {
            while (isActive && _uiState.value.timeRemainingSeconds > 0) {
                delay(1000L)
                val remaining = _uiState.value.timeRemainingSeconds - 1
                _uiState.value = _uiState.value.copy(timeRemainingSeconds = remaining)
                if (remaining <= 0) {
                    triggerGameOver("Time is up!")
                    break
                }
            }
        }
    }

    private fun pullFoodsTowardsHead() {
        val state = _uiState.value
        if (state.snake.isEmpty()) return
        val head = state.snake.first()

        val updatedFoods = state.foods.map { food ->
            if (food.type == FoodType.BOMB) return@map food
            val dx = head.x - food.position.x
            val dy = head.y - food.position.y
            val dist = abs(dx) + abs(dy)
            if (dist in 1..5) {
                val stepX = if (dx > 0) 1 else if (dx < 0) -1 else 0
                val stepY = if (dy > 0) 1 else if (dy < 0) -1 else 0
                val candidatePos = if (abs(dx) > abs(dy)) {
                    Position(food.position.x + stepX, food.position.y)
                } else {
                    Position(food.position.x, food.position.y + stepY)
                }
                if (!state.obstacles.any { it.position == candidatePos }) {
                    food.copy(position = candidatePos)
                } else food
            } else food
        }
        _uiState.value = _uiState.value.copy(foods = updatedFoods)
    }

    private fun cleanExpiredBuffsAndFoods() {
        val now = System.currentTimeMillis()
        val currentBuffs = _uiState.value.activeBuffs.filter { !it.isExpired(now) }
        val currentFoods = _uiState.value.foods.filter { !it.isExpired(now) }
        _uiState.value = _uiState.value.copy(
            activeBuffs = currentBuffs,
            foods = currentFoods
        )
    }

    private fun spawnFood(isInitial: Boolean = false, isSpecial: Boolean = false) {
        val state = _uiState.value
        val occupied = HashSet<Position>()
        occupied.addAll(state.snake)
        occupied.addAll(state.obstacles.map { it.position })
        occupied.addAll(state.foods.map { it.position })

        val availablePositions = ArrayList<Position>()
        for (x in 1 until state.gridWidth - 1) {
            for (y in 1 until state.gridHeight - 1) {
                val pos = Position(x, y)
                if (!occupied.contains(pos)) {
                    availablePositions.add(pos)
                }
            }
        }

        if (availablePositions.isEmpty()) return
        val pos = availablePositions[Random.nextInt(availablePositions.size)]

        val type = if (isInitial) {
            FoodType.NORMAL_APPLE
        } else if (isSpecial || state.gameMode == GameMode.FRENZY) {
            val roll = Random.nextFloat()
            when {
                roll < 0.35f -> FoodType.GOLDEN_APPLE
                roll < 0.50f -> FoodType.ICE_BERRY
                roll < 0.65f -> FoodType.CHILLI_RUSH
                roll < 0.80f -> FoodType.MAGNET_STAR
                roll < 0.90f -> FoodType.GHOST_SHROOM
                else -> FoodType.BOMB
            }
        } else {
            if (Random.nextFloat() < 0.22f) FoodType.GOLDEN_APPLE else FoodType.NORMAL_APPLE
        }

        val duration = if (type == FoodType.NORMAL_APPLE) 0L else (type.durationSeconds * 1000L)
        val newFood = Food(
            position = pos,
            type = type,
            spawnTimeMillis = System.currentTimeMillis(),
            durationMillis = duration
        )

        _uiState.value = _uiState.value.copy(
            foods = _uiState.value.foods + newFood
        )
    }

    private fun generateMazeObstacles(width: Int, height: Int): List<Obstacle> {
        val obstacles = ArrayList<Obstacle>()
        // Symmetrical decorative stone blocks
        val cx = width / 2
        val cy = height / 2

        // Obstacle cross blocks
        for (i in -3..3) {
            if (i != 0) {
                obstacles.add(Obstacle(Position(cx + i, cy - 4), ObstacleType.WALL))
                obstacles.add(Obstacle(Position(cx + i, cy + 4), ObstacleType.WALL))
            }
        }
        for (i in -2..2) {
            obstacles.add(Obstacle(Position(4, cy + i), ObstacleType.WALL))
            obstacles.add(Obstacle(Position(width - 5, cy + i), ObstacleType.WALL))
        }

        // Add 2 linked portals: Blue (entrance/exit) and Orange (entrance/exit)
        val portal1 = Position(3, 3)
        val portal2 = Position(width - 4, height - 4)
        obstacles.add(Obstacle(portal1, ObstacleType.PORTAL_BLUE, portal2))
        obstacles.add(Obstacle(portal2, ObstacleType.PORTAL_ORANGE, portal1))

        return obstacles
    }

    private fun triggerScreenShake() {
        _uiState.value = _uiState.value.copy(screenShake = 1f)
        viewModelScope.launch {
            delay(180)
            _uiState.value = _uiState.value.copy(screenShake = 0f)
        }
    }

    private fun createEatParticles(gridX: Float, gridY: Float, color: Color) {
        val newParticles = ArrayList<Particle>()
        for (i in 0 until 12) {
            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
            val speed = Random.nextFloat() * 4f + 2f
            newParticles.add(
                Particle(
                    x = gridX,
                    y = gridY,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    color = color,
                    radius = Random.nextFloat() * 3f + 2f,
                    life = 1f
                )
            )
        }
        _uiState.value = _uiState.value.copy(particles = _uiState.value.particles + newParticles)
    }

    private fun createTeleportParticles(gridX: Float, gridY: Float) {
        val newParticles = ArrayList<Particle>()
        for (i in 0 until 14) {
            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
            val speed = Random.nextFloat() * 5f + 1f
            newParticles.add(
                Particle(
                    x = gridX,
                    y = gridY,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    color = Color(0xFF00E5FF),
                    radius = 3.5f,
                    life = 1f
                )
            )
        }
        _uiState.value = _uiState.value.copy(particles = _uiState.value.particles + newParticles)
    }

    private fun startParticleLoop() {
        particleJob?.cancel()
        particleJob = viewModelScope.launch {
            while (isActive) {
                delay(33) // ~30 FPS particle physics update
                val current = _uiState.value.particles
                if (current.isNotEmpty()) {
                    val updated = current.mapNotNull { p ->
                        val newLife = p.life - 0.06f
                        if (newLife <= 0f) null
                        else p.copy(
                            x = p.x + p.vx * 0.05f,
                            y = p.y + p.vy * 0.05f,
                            alpha = newLife,
                            life = newLife
                        )
                    }
                    _uiState.value = _uiState.value.copy(particles = updated)
                }
            }
        }
    }

    private fun triggerGameOver(reason: String) {
        gameLoopJob?.cancel()
        timeAttackJob?.cancel()
        soundFx.playGameOver()
        haptics.crash()
        triggerScreenShake()

        val state = _uiState.value
        _uiState.value = state.copy(
            isGameOver = true,
            isPlaying = false
        )

        // Save score to database
        viewModelScope.launch {
            scoreDao.insertScore(
                ScoreEntity(
                    score = state.score,
                    applesEaten = state.applesEaten,
                    gameMode = state.gameMode.name,
                    snakeLength = state.snake.size,
                    timeSurvivedSeconds = state.survivalSeconds,
                    skinId = state.selectedSkin.id
                )
            )
            loadLifetimeStats()
            loadHighScore(state.gameMode)
        }
    }

    fun restartCurrentGame() {
        startNewGame(_uiState.value.gameMode)
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
        comboJob?.cancel()
        timeAttackJob?.cancel()
        particleJob?.cancel()
    }
}
