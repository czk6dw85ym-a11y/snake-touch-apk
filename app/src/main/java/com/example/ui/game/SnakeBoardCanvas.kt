package com.example.ui.game

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import com.example.model.ActiveBuff
import com.example.model.ControlMode
import com.example.model.Direction
import com.example.model.Food
import com.example.model.FoodType
import com.example.model.Obstacle
import com.example.model.ObstacleType
import com.example.model.Particle
import com.example.model.Position
import com.example.model.SnakeSkin
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SnakeBoardCanvas(
    snake: List<Position>,
    currentDirection: Direction,
    foods: List<Food>,
    obstacles: List<Obstacle>,
    particles: List<Particle>,
    activeBuffs: List<ActiveBuff>,
    skin: SnakeSkin,
    controlMode: ControlMode,
    gridWidth: Int,
    gridHeight: Int,
    tongueTick: Int,
    isBoostActive: Boolean,
    screenShake: Float,
    onDirectionChange: (Direction) -> Unit,
    onWingTap: (Boolean) -> Unit,
    onTouchSteer: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    // Pulse animation for foods and neon glows
    val infiniteTransition = rememberInfiniteTransition(label = "boardPulse")
    val foodPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAnim"
    )

    val portalRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "portalRot"
    )

    val isGhost = activeBuffs.any { it.foodType == FoodType.GHOST_SHROOM }
    val isSpeedRush = isBoostActive || activeBuffs.any { it.foodType == FoodType.CHILLI_RUSH }

    // Swipe accumulation tracker
    var totalDragX by remember { mutableFloatStateOf(0f) }
    var totalDragY by remember { mutableFloatStateOf(0f) }
    val swipeThreshold = 36f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(gridWidth.toFloat() / gridHeight.toFloat())
            .testTag("game_board_canvas")
            .pointerInput(controlMode) {
                when (controlMode) {
                    ControlMode.SWIPE -> {
                        detectDragGestures(
                            onDragStart = {
                                totalDragX = 0f
                                totalDragY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                totalDragX += dragAmount.x
                                totalDragY += dragAmount.y

                                if (abs(totalDragX) > swipeThreshold || abs(totalDragY) > swipeThreshold) {
                                    if (abs(totalDragX) > abs(totalDragY)) {
                                        if (totalDragX > 0) onDirectionChange(Direction.RIGHT)
                                        else onDirectionChange(Direction.LEFT)
                                    } else {
                                        if (totalDragY > 0) onDirectionChange(Direction.DOWN)
                                        else onDirectionChange(Direction.UP)
                                    }
                                    totalDragX = 0f
                                    totalDragY = 0f
                                }
                            }
                        )
                    }
                    ControlMode.TOUCH_STEER -> {
                        detectTapGestures(
                            onTap = { offset ->
                                val cellW = size.width / gridWidth
                                val cellH = size.height / gridHeight
                                val gridX = offset.x / cellW
                                val gridY = offset.y / cellH
                                onTouchSteer(gridX, gridY)
                            }
                        )
                    }
                    ControlMode.WING_TAP -> {
                        detectTapGestures(
                            onTap = { offset ->
                                val halfWidth = size.width / 2f
                                if (offset.x < halfWidth) {
                                    onWingTap(true) // Turn CCW
                                } else {
                                    onWingTap(false) // Turn CW
                                }
                            }
                        )
                    }
                    ControlMode.DPAD -> {
                        // Handled via on-screen D-Pad overlay, but allow swipe as bonus
                        detectDragGestures(
                            onDragStart = {
                                totalDragX = 0f
                                totalDragY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                totalDragX += dragAmount.x
                                totalDragY += dragAmount.y
                                if (abs(totalDragX) > swipeThreshold || abs(totalDragY) > swipeThreshold) {
                                    if (abs(totalDragX) > abs(totalDragY)) {
                                        if (totalDragX > 0) onDirectionChange(Direction.RIGHT)
                                        else onDirectionChange(Direction.LEFT)
                                    } else {
                                        if (totalDragY > 0) onDirectionChange(Direction.DOWN)
                                        else onDirectionChange(Direction.UP)
                                    }
                                    totalDragX = 0f
                                    totalDragY = 0f
                                }
                            }
                        )
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellW = size.width / gridWidth
            val cellH = size.height / gridHeight

            // Screen shake offset on bomb or collision
            val shakeOffsetX = if (screenShake > 0) (Math.random().toFloat() - 0.5f) * 16f * screenShake else 0f
            val shakeOffsetY = if (screenShake > 0) (Math.random().toFloat() - 0.5f) * 16f * screenShake else 0f

            // 1. Draw Board Arena Background
            drawRect(
                color = Color(0xFF0A0F1D),
                topLeft = Offset(shakeOffsetX, shakeOffsetY),
                size = size
            )

            // Cyber grid lines
            val gridColor = Color(0xFF1E293B).copy(alpha = 0.45f)
            for (col in 0..gridWidth) {
                val x = col * cellW + shakeOffsetX
                drawLine(
                    color = gridColor,
                    start = Offset(x, shakeOffsetY),
                    end = Offset(x, size.height + shakeOffsetY),
                    strokeWidth = 1f
                )
            }
            for (row in 0..gridHeight) {
                val y = row * cellH + shakeOffsetY
                drawLine(
                    color = gridColor,
                    start = Offset(shakeOffsetX, y),
                    end = Offset(size.width + shakeOffsetX, y),
                    strokeWidth = 1f
                )
            }

            // Neon Arena Border
            drawRoundRect(
                color = if (isGhost) Color(0xFF14B8A6).copy(alpha = 0.8f) else Color(0xFF00FF87).copy(alpha = 0.85f),
                topLeft = Offset(shakeOffsetX + 1f, shakeOffsetY + 1f),
                size = Size(size.width - 2f, size.height - 2f),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 3f)
            )

            // 2. Draw Obstacles & Portals
            obstacles.forEach { obs ->
                val px = obs.position.x * cellW + shakeOffsetX
                val py = obs.position.y * cellH + shakeOffsetY

                when (obs.type) {
                    ObstacleType.WALL -> {
                        // Stone barrier with metallic neon trim
                        drawRoundRect(
                            color = Color(0xFF334155),
                            topLeft = Offset(px + 2f, py + 2f),
                            size = Size(cellW - 4f, cellH - 4f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRoundRect(
                            color = Color(0xFF64748B),
                            topLeft = Offset(px + 4f, py + 4f),
                            size = Size(cellW - 8f, cellH - 8f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                    ObstacleType.PORTAL_BLUE, ObstacleType.PORTAL_ORANGE -> {
                        val portalColor = if (obs.type == ObstacleType.PORTAL_BLUE) Color(0xFF00E5FF) else Color(0xFFFF9100)
                        val center = Offset(px + cellW / 2f, py + cellH / 2f)
                        val radius = (cellW / 2f) * 0.9f

                        // Outer spinning ring
                        drawCircle(
                            color = portalColor.copy(alpha = 0.35f),
                            radius = radius * foodPulse,
                            center = center
                        )
                        drawCircle(
                            color = portalColor,
                            radius = radius * 0.75f,
                            center = center,
                            style = Stroke(width = 3.5f)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = radius * 0.35f,
                            center = center
                        )
                    }
                }
            }

            // 3. Draw Foods
            foods.forEach { food ->
                val fx = food.position.x * cellW + shakeOffsetX
                val fy = food.position.y * cellH + shakeOffsetY
                val center = Offset(fx + cellW / 2f, fy + cellH / 2f)
                val baseRadius = (cellW / 2f) * 0.78f

                drawFoodItem(
                    food = food,
                    center = center,
                    radius = baseRadius * foodPulse,
                    pulse = foodPulse
                )
            }

            // 4. Draw Snake
            val snakeAlpha = if (isGhost) 0.55f else 1.0f

            if (snake.isNotEmpty()) {
                // If speed rush, draw fiery tail thruster particles
                if (isSpeedRush && snake.size > 1) {
                    val tail = snake.last()
                    val tailBefore = snake[snake.size - 2]
                    val tdx = tail.x - tailBefore.x
                    val tdy = tail.y - tailBefore.y
                    val tailCenter = Offset(
                        tail.x * cellW + cellW / 2f + shakeOffsetX + tdx * cellW * 0.4f,
                        tail.y * cellH + cellH / 2f + shakeOffsetY + tdy * cellH * 0.4f
                    )
                    drawCircle(
                        color = Color(0xFFFF5722).copy(alpha = 0.8f),
                        radius = cellW * 0.65f * foodPulse,
                        center = tailCenter
                    )
                    drawCircle(
                        color = Color(0xFFFFEB3B).copy(alpha = 0.9f),
                        radius = cellW * 0.35f,
                        center = tailCenter
                    )
                }

                // Draw Snake Body Segments (from tail to neck)
                for (i in snake.size - 1 downTo 1) {
                    val pos = snake[i]
                    val fraction = i.toFloat() / snake.size.toFloat() // 0 near head, 1 at tail
                    val segCenter = Offset(
                        pos.x * cellW + cellW / 2f + shakeOffsetX,
                        pos.y * cellH + cellH / 2f + shakeOffsetY
                    )

                    // Color interpolate based on skin
                    val segColor = when (skin) {
                        SnakeSkin.RAINBOW_BLAZE -> {
                            val hue = (fraction * 360f + tongueTick * 20f) % 360f
                            Color.hsl(hue, 0.9f, 0.55f).copy(alpha = snakeAlpha)
                        }
                        else -> {
                            Color(
                                red = skin.headColor.red * (1f - fraction) + skin.tailColor.red * fraction,
                                green = skin.headColor.green * (1f - fraction) + skin.tailColor.green * fraction,
                                blue = skin.headColor.blue * (1f - fraction) + skin.tailColor.blue * fraction,
                                alpha = snakeAlpha
                            )
                        }
                    }

                    // Taper tail slightly
                    val segmentRadius = (cellW / 2f) * (0.88f - fraction * 0.22f)

                    // Outer neon glow
                    drawCircle(
                        color = skin.glowColor.copy(alpha = 0.25f * snakeAlpha),
                        radius = segmentRadius + 3f,
                        center = segCenter
                    )
                    // Inner filled segment
                    drawCircle(
                        color = segColor,
                        radius = segmentRadius,
                        center = segCenter
                    )
                    // Core highlight
                    drawCircle(
                        color = Color.White.copy(alpha = 0.35f * snakeAlpha),
                        radius = segmentRadius * 0.4f,
                        center = Offset(segCenter.x - segmentRadius * 0.2f, segCenter.y - segmentRadius * 0.2f)
                    )
                }

                // Draw Snake Head (index 0)
                val head = snake.first()
                val headCenter = Offset(
                    head.x * cellW + cellW / 2f + shakeOffsetX,
                    head.y * cellH + cellH / 2f + shakeOffsetY
                )
                val headRadius = (cellW / 2f) * 0.95f

                // Outer head glow
                drawCircle(
                    color = skin.glowColor.copy(alpha = 0.45f * snakeAlpha),
                    radius = headRadius + 4f,
                    center = headCenter
                )

                // Head main body
                drawCircle(
                    color = skin.headColor.copy(alpha = snakeAlpha),
                    radius = headRadius,
                    center = headCenter
                )

                // Animated Tongue flicking in direction of movement
                if (tongueTick in 1..3) {
                    val tongueLen = cellW * 0.65f * (tongueTick / 3f)
                    val tEndX = headCenter.x + currentDirection.dx * (headRadius + tongueLen)
                    val tEndY = headCenter.y + currentDirection.dy * (headRadius + tongueLen)
                    drawLine(
                        color = Color(0xFFFF1744),
                        start = Offset(
                            headCenter.x + currentDirection.dx * headRadius * 0.8f,
                            headCenter.y + currentDirection.dy * headRadius * 0.8f
                        ),
                        end = Offset(tEndX, tEndY),
                        strokeWidth = 3f
                    )
                }

                // Googly / Fierce Eyes
                val eyeOffsetPerp = cellW * 0.28f
                val eyeOffsetFwd = cellW * 0.22f

                // Normal to current direction vector
                val perpX = -currentDirection.dy
                val perpY = currentDirection.dx

                val eye1Center = Offset(
                    headCenter.x + currentDirection.dx * eyeOffsetFwd + perpX * eyeOffsetPerp,
                    headCenter.y + currentDirection.dy * eyeOffsetFwd + perpY * eyeOffsetPerp
                )
                val eye2Center = Offset(
                    headCenter.x + currentDirection.dx * eyeOffsetFwd - perpX * eyeOffsetPerp,
                    headCenter.y + currentDirection.dy * eyeOffsetFwd - perpY * eyeOffsetPerp
                )

                val eyeRadius = cellW * 0.22f
                val pupilRadius = cellW * 0.11f

                // Eye whites / glow
                drawCircle(color = Color.White, radius = eyeRadius, center = eye1Center)
                drawCircle(color = Color.White, radius = eyeRadius, center = eye2Center)

                // Eye iris / pupil looking in direction
                val pupilOffset = cellW * 0.08f
                drawCircle(
                    color = skin.eyeColor,
                    radius = pupilRadius,
                    center = Offset(eye1Center.x + currentDirection.dx * pupilOffset, eye1Center.y + currentDirection.dy * pupilOffset)
                )
                drawCircle(
                    color = skin.eyeColor,
                    radius = pupilRadius,
                    center = Offset(eye2Center.x + currentDirection.dx * pupilOffset, eye2Center.y + currentDirection.dy * pupilOffset)
                )
            }

            // 5. Draw Particles
            particles.forEach { p ->
                val px = p.x * cellW + cellW / 2f + shakeOffsetX
                val py = p.y * cellH + cellH / 2f + shakeOffsetY
                drawCircle(
                    color = p.color.copy(alpha = p.alpha),
                    radius = p.radius * p.life,
                    center = Offset(px, py)
                )
            }
        }
    }
}

private fun DrawScope.drawFoodItem(
    food: Food,
    center: Offset,
    radius: Float,
    pulse: Float
) {
    // Outer breathing aura
    drawCircle(
        color = food.type.glowColor.copy(alpha = 0.35f),
        radius = radius * 1.35f,
        center = center
    )

    when (food.type) {
        FoodType.NORMAL_APPLE -> {
            // Apple body
            drawCircle(
                color = food.type.color,
                radius = radius,
                center = center
            )
            // Little leaf on top
            val leafPath = Path().apply {
                moveTo(center.x, center.y - radius * 0.8f)
                quadraticTo(center.x + radius * 0.5f, center.y - radius * 1.4f, center.x + radius * 0.8f, center.y - radius * 1.1f)
                quadraticTo(center.x + radius * 0.3f, center.y - radius * 0.7f, center.x, center.y - radius * 0.8f)
                close()
            }
            drawPath(leafPath, color = Color(0xFF22C55E))
            // Glossy spot
            drawCircle(
                color = Color.White.copy(alpha = 0.5f),
                radius = radius * 0.28f,
                center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f)
            )
        }
        FoodType.GOLDEN_APPLE -> {
            // Golden star core with cross sparkles
            drawCircle(
                color = Color(0xFFFBBF24),
                radius = radius * 1.05f,
                center = center
            )
            drawCircle(
                color = Color(0xFFFFFBEB),
                radius = radius * 0.55f,
                center = center
            )
            // Star rays
            val rayLen = radius * 1.3f
            drawLine(Color.White, Offset(center.x - rayLen, center.y), Offset(center.x + rayLen, center.y), strokeWidth = 2.5f)
            drawLine(Color.White, Offset(center.x, center.y - rayLen), Offset(center.x, center.y + rayLen), strokeWidth = 2.5f)
        }
        FoodType.ICE_BERRY -> {
            // Crystalline diamond / snowflake
            drawCircle(
                color = Color(0xFF0284C7),
                radius = radius,
                center = center
            )
            drawCircle(
                color = Color(0xFFE0F2FE),
                radius = radius * 0.5f,
                center = center
            )
            // Ice crystal cross
            val cLen = radius * 0.75f
            drawLine(Color.White, Offset(center.x - cLen, center.y), Offset(center.x + cLen, center.y), strokeWidth = 3f)
            drawLine(Color.White, Offset(center.x, center.y - cLen), Offset(center.x, center.y + cLen), strokeWidth = 3f)
        }
        FoodType.CHILLI_RUSH -> {
            // Fiery chilli
            drawCircle(
                color = Color(0xFFFF5722),
                radius = radius,
                center = center
            )
            drawCircle(
                color = Color(0xFFFFD54F),
                radius = radius * 0.5f,
                center = Offset(center.x, center.y + radius * 0.15f)
            )
        }
        FoodType.MAGNET_STAR -> {
            // 5-pointed purple star
            val starPath = Path()
            val points = 5
            val rOuter = radius * 1.1f
            val rInner = radius * 0.5f
            for (i in 0 until points * 2) {
                val r = if (i % 2 == 0) rOuter else rInner
                val angle = (i * Math.PI / points) - Math.PI / 2.0
                val px = center.x + (cos(angle) * r).toFloat()
                val py = center.y + (sin(angle) * r).toFloat()
                if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
            }
            starPath.close()
            drawPath(starPath, color = Color(0xFFA855F7))
            drawCircle(Color.White, radius * 0.3f, center)
        }
        FoodType.GHOST_SHROOM -> {
            // Translucent glowing ghost shape
            drawCircle(
                color = Color(0xFF14B8A6).copy(alpha = 0.85f),
                radius = radius,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = radius * 0.4f,
                center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f)
            )
        }
        FoodType.BOMB -> {
            // Black hazard sphere with red blinking fuse
            drawCircle(
                color = Color(0xFF1E293B),
                radius = radius,
                center = center
            )
            drawCircle(
                color = Color(0xFFEF4444),
                radius = radius * 0.45f * pulse,
                center = center
            )
            // Fuse wire
            drawLine(
                color = Color(0xFFF59E0B),
                start = Offset(center.x, center.y - radius),
                end = Offset(center.x + radius * 0.5f, center.y - radius * 1.3f),
                strokeWidth = 3f
            )
        }
    }
}
