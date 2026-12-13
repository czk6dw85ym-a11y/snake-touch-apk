package com.example.ui.game

import android.view.MotionEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ControlMode
import com.example.model.Direction
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyanBright
import com.example.ui.theme.NeonGreenBright
import com.example.ui.theme.SurfaceDark

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TouchControlsOverlay(
    controlMode: ControlMode,
    isBoostActive: Boolean,
    onDirectionChange: (Direction) -> Unit,
    onBoostToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        when (controlMode) {
            ControlMode.DPAD -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tactile 4-Way D-Pad
                    DpadCluster(
                        onDirectionChange = onDirectionChange,
                        modifier = Modifier.testTag("dpad_cluster")
                    )

                    // Speed Boost Button
                    BoostButton(
                        isBoostActive = isBoostActive,
                        onBoostToggle = onBoostToggle,
                        modifier = Modifier.testTag("boost_button_dpad")
                    )
                }
            }
            ControlMode.SWIPE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = SurfaceDark.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyanBright.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "👆 Swipe anywhere on screen to steer",
                                color = Color(0xFFCBD5E1),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    BoostButton(
                        isBoostActive = isBoostActive,
                        onBoostToggle = onBoostToggle,
                        modifier = Modifier.testTag("boost_button_swipe")
                    )
                }
            }
            ControlMode.WING_TAP -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = SurfaceDark.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonGreenBright.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("👈 Tap Left = Turn CCW", color = NeonCyanBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("👉 Tap Right = Turn CW", color = NeonGreenBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    BoostButton(
                        isBoostActive = isBoostActive,
                        onBoostToggle = onBoostToggle,
                        modifier = Modifier.testTag("boost_button_wing")
                    )
                }
            }
            ControlMode.TOUCH_STEER -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = SurfaceDark.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyanBright.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🎯 Tap or drag to guide the snake",
                                color = Color(0xFFCBD5E1),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    BoostButton(
                        isBoostActive = isBoostActive,
                        onBoostToggle = onBoostToggle,
                        modifier = Modifier.testTag("boost_button_steer")
                    )
                }
            }
        }
    }
}

@Composable
private fun DpadCluster(
    onDirectionChange: (Direction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // UP
        DpadKey(
            icon = Icons.Default.KeyboardArrowUp,
            contentDescription = "Up",
            onClick = { onDirectionChange(Direction.UP) },
            testTag = "dpad_up"
        )

        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT
            DpadKey(
                icon = Icons.Default.KeyboardArrowLeft,
                contentDescription = "Left",
                onClick = { onDirectionChange(Direction.LEFT) },
                testTag = "dpad_left"
            )

            // Center Spacer / Core Dot
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .padding(8.dp)
                    .background(Color(0xFF1E293B), CircleShape)
                    .border(1.dp, Color(0xFF334155), CircleShape)
            )

            // RIGHT
            DpadKey(
                icon = Icons.Default.KeyboardArrowRight,
                contentDescription = "Right",
                onClick = { onDirectionChange(Direction.RIGHT) },
                testTag = "dpad_right"
            )
        }

        // DOWN
        DpadKey(
            icon = Icons.Default.KeyboardArrowDown,
            contentDescription = "Down",
            onClick = { onDirectionChange(Direction.DOWN) },
            testTag = "dpad_down"
        )
    }
}

@Composable
private fun DpadKey(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF1E293B),
                        Color(0xFF0F172A)
                    )
                )
            )
            .border(1.5.dp, NeonCyanBright.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = NeonCyanBright)
            ) { onClick() }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = NeonCyanBright,
            modifier = Modifier.size(34.dp)
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun BoostButton(
    isBoostActive: Boolean,
    onBoostToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isBoostActive) {
        Brush.linearGradient(listOf(Color(0xFFFF5722), Color(0xFFFF9100)))
    } else {
        Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
    }

    val borderColor = if (isBoostActive) Color(0xFFFFEB3B) else NeonAmber.copy(alpha = 0.6f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(bgColor)
                .border(2.dp, borderColor, CircleShape)
                .pointerInteropFilter { motionEvent ->
                    when (motionEvent.action) {
                        MotionEvent.ACTION_DOWN -> {
                            onBoostToggle(true)
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            onBoostToggle(false)
                            true
                        }
                        else -> false
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.LocalFireDepartment,
                contentDescription = "Boost Speed",
                tint = if (isBoostActive) Color.White else NeonAmber,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = "HOLD BOOST",
            color = if (isBoostActive) Color(0xFFFF9100) else Color(0xFF94A3B8),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
    }
}
