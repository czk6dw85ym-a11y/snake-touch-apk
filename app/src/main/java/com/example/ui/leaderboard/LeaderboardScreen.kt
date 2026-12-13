package com.example.ui.leaderboard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ScoreEntity
import com.example.model.GameMode
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyanBright
import com.example.ui.theme.NeonGreenBright
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceVariantDark
import com.example.viewmodel.AppScreen
import com.example.viewmodel.SnakeGameViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(
    viewModel: SnakeGameViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val allScores by viewModel.topScoresFlow.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    var selectedTabMode by remember { mutableStateOf<GameMode?>(null) } // null means ALL

    val filteredScores = remember(allScores, selectedTabMode) {
        if (selectedTabMode == null) allScores
        else allScores.filter { it.gameMode == selectedTabMode!!.name }
    }

    val tabList = remember {
        listOf<Pair<String, GameMode?>>(
            "All Modes" to null,
            "Classic" to GameMode.CLASSIC,
            "Frenzy" to GameMode.FRENZY,
            "Maze" to GameMode.MAZE,
            "60s Blitz" to GameMode.TIME_ATTACK
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .testTag("leaderboard_screen")
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "HALL OF FAME",
                    color = NeonCyanBright,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("leaderboard_back_button")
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

        // Lifetime Stats Header Card
        uiState.lifetimeStats?.let { stats ->
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    LeaderboardHeaderStat("Games", stats.totalGames.toString())
                    LeaderboardHeaderStat("Apples", stats.totalApples.toString())
                    LeaderboardHeaderStat("Best", stats.highestScore.toString())
                    LeaderboardHeaderStat("Max Len", stats.longestSnake.toString())
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Tabs
        PrimaryScrollableTabRow(
            selectedTabIndex = tabList.indexOfFirst { it.second == selectedTabMode }.coerceAtLeast(0),
            containerColor = BackgroundDark,
            contentColor = NeonCyanBright,
            edgePadding = 16.dp
        ) {
            tabList.forEachIndexed { index, pair ->
                val isSelected = selectedTabMode == pair.second
                Tab(
                    selected = isSelected,
                    onClick = { selectedTabMode = pair.second },
                    text = {
                        Text(
                            text = pair.first,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) NeonCyanBright else Color(0xFF94A3B8)
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Scores List
        if (filteredScores.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🎮", fontSize = 42.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No records yet!",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Play a game to claim your spot on the leaderboard.",
                        color = Color(0xFF94A3B8),
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(filteredScores) { index, score ->
                    LeaderboardScoreItem(rank = index + 1, item = score)
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun LeaderboardHeaderStat(title: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, color = NeonGreenBright, fontWeight = FontWeight.Black, fontSize = 16.sp)
        Text(text = title, color = Color(0xFF94A3B8), fontSize = 11.sp)
    }
}

@Composable
private fun LeaderboardScoreItem(rank: Int, item: ScoreEntity) {
    val medal = when (rank) {
        1 -> "🥇"
        2 -> "🥈"
        3 -> "🥉"
        else -> "#$rank"
    }

    val dateStr = remember(item.timestamp) {
        val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        sdf.format(Date(item.timestamp))
    }

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (rank == 1) NeonAmber.copy(alpha = 0.7f) else Color(0xFF1E293B)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rank badge
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (rank <= 3) Color(0xFF1E293B) else Color(0xFF0F172A)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = medal,
                    fontSize = if (rank <= 3) 18.sp else 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Game details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.gameMode,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "🍎 ${item.applesEaten} apples • 📏 len ${item.snakeLength} • ${item.timeSurvivedSeconds}s",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp
                )
                Text(
                    text = dateStr,
                    color = Color(0xFF64748B),
                    fontSize = 10.sp
                )
            }

            // Score
            Text(
                text = item.score.toString(),
                color = if (rank == 1) NeonAmber else NeonGreenBright,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}
