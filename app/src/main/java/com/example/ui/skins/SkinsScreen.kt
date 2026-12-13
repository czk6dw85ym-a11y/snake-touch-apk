package com.example.ui.skins

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SnakeSkin
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyanBright
import com.example.ui.theme.NeonGreenBright
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceVariantDark
import com.example.viewmodel.SnakeGameViewModel
import com.example.viewmodel.SnakeUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkinsScreen(
    uiState: SnakeUiState,
    viewModel: SnakeGameViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .testTag("skins_screen")
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "SNAKE WARDROBE",
                    color = NeonPurple,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("skins_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundDark)
        )

        // Selected Skin Spotlight Canvas
        Surface(
            color = SurfaceDark,
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, uiState.selectedSkin.glowColor.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = uiState.selectedSkin.displayName,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Snake preview canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .background(Color(0xFF0A0F1D), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    SkinPreviewCanvas(skin = uiState.selectedSkin)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Total Lifetime Apples: 🍎 ${uiState.totalApplesLifetime}",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Skin Catalog
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(SnakeSkin.entries) { skin ->
                val isSelected = uiState.selectedSkin == skin
                val isUnlocked = uiState.totalApplesLifetime >= skin.unlockApples

                SkinItemCard(
                    skin = skin,
                    isSelected = isSelected,
                    isUnlocked = isUnlocked,
                    lifetimeApples = uiState.totalApplesLifetime,
                    onSelect = {
                        if (isUnlocked) {
                            viewModel.selectSkin(skin)
                        }
                    }
                )
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SkinPreviewCanvas(skin: SnakeSkin) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val centerY = size.height / 2f
        val startX = size.width * 0.25f
        val segmentCount = 8
        val spacing = (size.width * 0.5f) / segmentCount

        for (i in segmentCount downTo 1) {
            val fraction = i.toFloat() / segmentCount
            val x = startX + (segmentCount - i) * spacing
            val y = centerY + kotlin.math.sin(i * 0.8f) * 12f
            val radius = 14f * (1f - fraction * 0.3f)

            val color = when (skin) {
                SnakeSkin.RAINBOW_BLAZE -> Color.hsl((fraction * 360f) % 360f, 0.9f, 0.6f)
                else -> Color(
                    red = skin.headColor.red * (1f - fraction) + skin.tailColor.red * fraction,
                    green = skin.headColor.green * (1f - fraction) + skin.tailColor.green * fraction,
                    blue = skin.headColor.blue * (1f - fraction) + skin.tailColor.blue * fraction
                )
            }

            drawCircle(skin.glowColor.copy(alpha = 0.35f), radius = radius + 3f, center = Offset(x, y.toFloat()))
            drawCircle(color, radius = radius, center = Offset(x, y.toFloat()))
        }

        // Head
        val headX = startX + segmentCount * spacing
        val headY = centerY + kotlin.math.sin(0f) * 12f
        drawCircle(skin.glowColor.copy(alpha = 0.5f), radius = 18f, center = Offset(headX, headY.toFloat()))
        drawCircle(skin.headColor, radius = 15f, center = Offset(headX, headY.toFloat()))
        // Eyes
        drawCircle(Color.White, radius = 4f, center = Offset(headX + 4f, headY.toFloat() - 5f))
        drawCircle(Color.White, radius = 4f, center = Offset(headX + 4f, headY.toFloat() + 5f))
        drawCircle(skin.eyeColor, radius = 2.5f, center = Offset(headX + 6f, headY.toFloat() - 5f))
        drawCircle(skin.eyeColor, radius = 2.5f, center = Offset(headX + 6f, headY.toFloat() + 5f))
    }
}

@Composable
private fun SkinItemCard(
    skin: SnakeSkin,
    isSelected: Boolean,
    isUnlocked: Boolean,
    lifetimeApples: Int,
    onSelect: () -> Unit
) {
    val borderColor = if (isSelected) skin.glowColor else Color(0xFF1E293B)
    val bgColor = if (isSelected) SurfaceVariantDark else SurfaceDark

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isUnlocked) { onSelect() }
            .testTag("skin_item_${skin.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Palette circle badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(skin.headColor)
                    .border(2.dp, skin.glowColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!isUnlocked) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                } else if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color.Black,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = skin.displayName,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                if (isUnlocked) {
                    Text(
                        text = if (isSelected) "Currently Equipped" else "Unlocked",
                        color = if (isSelected) NeonGreenBright else Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                } else {
                    val remaining = skin.unlockApples - lifetimeApples
                    Text(
                        text = "🔒 Eat $remaining more apples to unlock",
                        color = NeonAmber,
                        fontSize = 12.sp
                    )
                }
            }

            if (isUnlocked && !isSelected) {
                Button(
                    onClick = onSelect,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B), contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Text("EQUIP", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}
