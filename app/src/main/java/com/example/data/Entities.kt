package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "score_records")
data class ScoreRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val gameCode: String,
    val gameTitle: String,
    val score: Int,
    val level: Int,
    val speed: Int,
    val metricValue: Int,
    val metricLabel: String,
    val playedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "console_prefs")
data class ConsolePrefs(
    @PrimaryKey val id: Int = 1,
    val shellColorId: String = "yellow",
    val lcdThemeId: String = "olive",
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val ghostGridEnabled: Boolean = true,
    val backlightEnabled: Boolean = false,
    val selectedGameCode: String = "A",
    val selectedLevel: Int = 1,
    val selectedSpeed: Int = 1,
    val selectedVariant: Int = 1,
)
