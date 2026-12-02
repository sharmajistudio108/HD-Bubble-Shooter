package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.max

class GameRepository(
    private val levelDao: LevelProgressDao,
    private val scoreDao: ScoreRecordDao,
    private val preferences: GamePreferences
) {
    val levelProgressMap: Flow<Map<Int, LevelProgressEntity>> =
        levelDao.observeAllLevels().map { list ->
            list.associateBy { it.levelId }
        }

    val topScores: Flow<List<ScoreRecordEntity>> = scoreDao.observeTopScores()
    val bestEndlessScore: Flow<Int> = scoreDao.observeBestEndlessScore()
    val overallBestScore: Flow<Int> = scoreDao.observeOverallBestScore()
    val settings: Flow<UserSettings> = preferences.settingsFlow

    suspend fun ensureInitialLevelUnlocked() {
        if (levelDao.countLevels() == 0) {
            levelDao.upsertLevel(
                LevelProgressEntity(
                    levelId = 1,
                    unlocked = true,
                    stars = 0,
                    bestScore = 0
                )
            )
        }
    }

    suspend fun saveLevelWin(
        levelId: Int,
        score: Int,
        stars: Int,
        maxCombo: Int,
        bubblesPopped: Int
    ) {
        val existing = levelDao.getLevel(levelId)
        levelDao.upsertLevel(
            LevelProgressEntity(
                levelId = levelId,
                unlocked = true,
                stars = max(existing?.stars ?: 0, stars),
                bestScore = max(existing?.bestScore ?: 0, score)
            )
        )

        val nextLevelId = levelId + 1
        val nextExisting = levelDao.getLevel(nextLevelId)
        if (nextExisting == null || !nextExisting.unlocked) {
            levelDao.upsertLevel(
                LevelProgressEntity(
                    levelId = nextLevelId,
                    unlocked = true,
                    stars = nextExisting?.stars ?: 0,
                    bestScore = nextExisting?.bestScore ?: 0
                )
            )
        }

        scoreDao.insertRecord(
            ScoreRecordEntity(
                mode = "LEVEL",
                levelId = levelId,
                score = score,
                maxCombo = maxCombo,
                bubblesPopped = bubblesPopped
            )
        )
    }

    suspend fun saveEndlessRun(
        score: Int,
        maxCombo: Int,
        bubblesPopped: Int
    ) {
        if (score <= 0) return
        scoreDao.insertRecord(
            ScoreRecordEntity(
                mode = "ENDLESS",
                levelId = 0,
                score = score,
                maxCombo = maxCombo,
                bubblesPopped = bubblesPopped
            )
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) = preferences.setSoundEnabled(enabled)
    suspend fun setHapticsEnabled(enabled: Boolean) = preferences.setHapticsEnabled(enabled)
    suspend fun setColorblindSymbols(enabled: Boolean) = preferences.setColorblindSymbols(enabled)
}
