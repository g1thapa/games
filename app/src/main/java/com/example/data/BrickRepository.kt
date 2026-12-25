package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BrickRepository(private val dao: BrickDao) {
    val prefs: Flow<ConsolePrefs> = dao.observePrefs().map { it ?: ConsolePrefs() }

    val topScores: Flow<List<ScoreRecord>> = dao.observeTopScores()

    val recentScores: Flow<List<ScoreRecord>> = dao.observeRecentScores()

    val bestScoresByGame: Flow<Map<String, Int>> = dao.observeBestScoresByGame().map { rows ->
        rows.associate { it.gameCode to it.bestScore }
    }

    suspend fun savePrefs(prefs: ConsolePrefs) {
        dao.savePrefs(prefs.copy(id = 1))
    }

    suspend fun recordScore(record: ScoreRecord) {
        if (record.score > 0) {
            dao.insertScore(record)
        }
    }

    suspend fun clearAllScores() {
        dao.clearAllScores()
    }
}
