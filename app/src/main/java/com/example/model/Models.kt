package com.example.model

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

data class Position(val x: Int, val y: Int)

enum class Direction(val dx: Int, val dy: Int) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    fun isOpposite(other: Direction): Boolean {
        return (this.dx + other.dx == 0) && (this.dy + other.dy == 0)
    }

    fun turnLeft(): Direction = when (this) {
        UP -> LEFT
        LEFT -> DOWN
        DOWN -> RIGHT
        RIGHT -> UP
    }

    fun turnRight(): Direction = when (this) {
        UP -> RIGHT
        RIGHT -> DOWN
        DOWN -> LEFT
        LEFT -> UP
    }
}

enum class FoodType(
    val displayName: String,
    val points: Int,
    val growth: Int,
    val durationSeconds: Int,
    val color: Color,
    val glowColor: Color,
    val iconEmoji: String,
    val description: String
) {
    NORMAL_APPLE("Apple", 10, 1, 0, Color(0xFFEF4444), Color(0xFFFF6B6B), "🍎", "+10 pts, grows snake"),
    GOLDEN_APPLE("Golden Apple", 40, 2, 8, Color(0xFFFBBF24), Color(0xFFFDE68A), "⭐", "+40 pts, bonus score"),
    ICE_BERRY("Frost Berry", 15, 0, 7, Color(0xFF38BDF8), Color(0xFFBAE6FD), "❄️", "Slows down snake for easy control"),
    CHILLI_RUSH("Speed Chilli", 25, 1, 6, Color(0xFFFF5722), Color(0xFFFF8A65), "🌶️", "2x Speed rush with flame trail"),
    MAGNET_STAR("Magnet Star", 30, 1, 8, Color(0xFFA855F7), Color(0xFFE9D5FF), "🧲", "Draws nearby foods towards snake head"),
    GHOST_SHROOM("Ghost Shroom", 20, 0, 6, Color(0xFF14B8A6), Color(0xFF99F6E4), "👻", "Phase through walls & snake tail!"),
    BOMB("Hazard Bomb", -25, 0, 10, Color(0xFF64748B), Color(0xFFEF4444), "💣", "Danger! Avoid or lose score")
}

data class Food(
    val id: String = java.util.UUID.randomUUID().toString(),
    val position: Position,
    val type: FoodType,
    val spawnTimeMillis: Long = System.currentTimeMillis(),
    val durationMillis: Long = 0L // 0 means permanent until eaten
) {
    fun isExpired(now: Long): Boolean {
        return durationMillis > 0 && (now - spawnTimeMillis >= durationMillis)
    }
}

enum class ObstacleType {
    WALL,
    PORTAL_BLUE,
    PORTAL_ORANGE
}

data class Obstacle(
    val position: Position,
    val type: ObstacleType,
    val portalTarget: Position? = null
)

enum class GameMode(
    val title: String,
    val subtitle: String,
    val iconEmoji: String
) {
    CLASSIC("Classic Arcade", "Pure retro snake, avoid walls and your own tail", "🐍"),
    FRENZY("Power Frenzy", "Dynamic power-ups, ghost mode, magnets & bombs", "⚡"),
    MAZE("Portal Maze", "Navigate stone barriers and portal wormholes", "🌀"),
    TIME_ATTACK("60s Blitz", "Eat as many orbs as possible before timer expires", "⏱️")
}

enum class ControlMode(
    val title: String,
    val description: String,
    val iconName: String
) {
    SWIPE("Swipe Gestures", "Swipe anywhere on the screen in any direction", "swipe"),
    DPAD("Virtual D-Pad", "Tactile on-screen directional buttons at bottom", "dpad"),
    TOUCH_STEER("Follow Touch", "Tap or drag finger to guide snake head towards it", "touch"),
    WING_TAP("Left/Right Wing Tap", "Tap left side to turn left, right side to turn right", "wings")
}

enum class SnakeSkin(
    val id: String,
    val displayName: String,
    val headColor: Color,
    val bodyColor: Color,
    val tailColor: Color,
    val glowColor: Color,
    val eyeColor: Color,
    val unlockApples: Int
) {
    NEON_VIPER(
        id = "neon_viper",
        displayName = "Neon Viper",
        headColor = Color(0xFF10B981),
        bodyColor = Color(0xFF34D399),
        tailColor = Color(0xFF059669),
        glowColor = Color(0xFF6EE7B7),
        eyeColor = Color(0xFF00E5FF),
        unlockApples = 0
    ),
    CYBER_PULSE(
        id = "cyber_pulse",
        displayName = "Cyber Pulse",
        headColor = Color(0xFF00E5FF),
        bodyColor = Color(0xFF0284C7),
        tailColor = Color(0xFF0369A1),
        glowColor = Color(0xFF7DD3FC),
        eyeColor = Color(0xFFFFD700),
        unlockApples = 30
    ),
    FIRE_DRAGON(
        id = "fire_dragon",
        displayName = "Solar Drake",
        headColor = Color(0xFFFF3D00),
        bodyColor = Color(0xFFFF9100),
        tailColor = Color(0xFFFFAB00),
        glowColor = Color(0xFFFF6D00),
        eyeColor = Color(0xFFFFFFFF),
        unlockApples = 75
    ),
    RAINBOW_BLAZE(
        id = "rainbow_blaze",
        displayName = "Prism Serpent",
        headColor = Color(0xFFEC4899),
        bodyColor = Color(0xFF8B5CF6),
        tailColor = Color(0xFF3B82F6),
        glowColor = Color(0xFFF472B6),
        eyeColor = Color(0xFFFBBF24),
        unlockApples = 150
    ),
    VOID_COSMOS(
        id = "void_cosmos",
        displayName = "Void Phantom",
        headColor = Color(0xFFA855F7),
        bodyColor = Color(0xFF6366F1),
        tailColor = Color(0xFF4338CA),
        glowColor = Color(0xFFC084FC),
        eyeColor = Color(0xFF38BDF8),
        unlockApples = 250
    )
}

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val alpha: Float = 1f,
    val radius: Float = 4f,
    val life: Float = 1f
)

data class ActiveBuff(
    val foodType: FoodType,
    val startMillis: Long,
    val durationMillis: Long
) {
    fun remainingFraction(now: Long): Float {
        val elapsed = (now - startMillis).toFloat()
        return (1f - (elapsed / durationMillis)).coerceIn(0f, 1f)
    }

    fun isExpired(now: Long): Boolean = (now - startMillis >= durationMillis)
}
