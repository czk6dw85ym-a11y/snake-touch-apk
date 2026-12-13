package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scores")
data class ScoreEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val score: Int,
    val applesEaten: Int,
    val gameMode: String,
    val snakeLength: Int,
    val timeSurvivedSeconds: Int,
    val skinId: String,
    val timestamp: Long = System.currentTimeMillis()
)
