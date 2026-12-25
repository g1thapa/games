package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class GameBestScore(
    val gameCode: String,
    val bestScore: Int,
)

@Dao
interface BrickDao {
    @Query("SELECT * FROM score_records ORDER BY score DESC, playedAtMs DESC LIMIT 40")
    fun observeTopScores(): Flow<List<ScoreRecord>>

    @Query("SELECT * FROM score_records ORDER BY playedAtMs DESC LIMIT 20")
    fun observeRecentScores(): Flow<List<ScoreRecord>>

    @Query("SELECT gameCode, MAX(score) as bestScore FROM score_records GROUP BY gameCode")
    fun observeBestScoresByGame(): Flow<List<GameBestScore>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(record: ScoreRecord)

    @Query("DELETE FROM score_records")
    suspend fun clearAllScores()

    @Query("SELECT * FROM console_prefs WHERE id = 1 LIMIT 1")
    fun observePrefs(): Flow<ConsolePrefs?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePrefs(prefs: ConsolePrefs)
}
