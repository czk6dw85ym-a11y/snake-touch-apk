package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class LifetimeStats(
    val totalGames: Int,
    val totalScore: Int,
    val totalApples: Int,
    val highestScore: Int,
    val longestSnake: Int
)

@Dao
interface ScoreDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(score: ScoreEntity): Long

    @Query("SELECT * FROM scores WHERE gameMode = :mode ORDER BY score DESC LIMIT :limit")
    fun getTopScoresByMode(mode: String, limit: Int = 10): Flow<List<ScoreEntity>>

    @Query("SELECT * FROM scores ORDER BY score DESC LIMIT :limit")
    fun getAllTopScores(limit: Int = 15): Flow<List<ScoreEntity>>

    @Query("SELECT MAX(score) FROM scores WHERE gameMode = :mode")
    suspend fun getHighScoreForMode(mode: String): Int?

    @Query("SELECT COUNT(*) FROM scores")
    suspend fun getTotalGames(): Int

    @Query("SELECT COALESCE(SUM(applesEaten), 0) FROM scores")
    suspend fun getTotalApplesEaten(): Int

    @Query("SELECT COALESCE(MAX(score), 0) FROM scores")
    suspend fun getGlobalHighScore(): Int

    @Query("SELECT COALESCE(MAX(snakeLength), 0) FROM scores")
    suspend fun getLongestSnake(): Int

    @Query("DELETE FROM scores")
    suspend fun clearAllScores()
}
