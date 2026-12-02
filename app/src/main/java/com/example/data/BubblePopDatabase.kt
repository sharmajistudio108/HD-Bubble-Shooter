package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelId: Int,
    val unlocked: Boolean,
    val stars: Int,
    val bestScore: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "score_records")
data class ScoreRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String, // "LEVEL" or "ENDLESS"
    val levelId: Int,
    val score: Int,
    val maxCombo: Int,
    val bubblesPopped: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface LevelProgressDao {
    @Query("SELECT * FROM level_progress ORDER BY levelId ASC")
    fun observeAllLevels(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress WHERE levelId = :levelId LIMIT 1")
    suspend fun getLevel(levelId: Int): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevel(progress: LevelProgressEntity)

    @Query("SELECT COUNT(*) FROM level_progress")
    suspend fun countLevels(): Int
}

@Dao
interface ScoreRecordDao {
    @Query("SELECT * FROM score_records ORDER BY score DESC LIMIT 20")
    fun observeTopScores(): Flow<List<ScoreRecordEntity>>

    @Query("SELECT COALESCE(MAX(score), 0) FROM score_records WHERE mode = 'ENDLESS'")
    fun observeBestEndlessScore(): Flow<Int>

    @Query("SELECT COALESCE(MAX(score), 0) FROM score_records")
    fun observeOverallBestScore(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: ScoreRecordEntity)
}

@Database(
    entities = [LevelProgressEntity::class, ScoreRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BubblePopDatabase : RoomDatabase() {
    abstract fun levelProgressDao(): LevelProgressDao
    abstract fun scoreRecordDao(): ScoreRecordDao

    companion object {
        @Volatile
        private var INSTANCE: BubblePopDatabase? = null

        fun getInstance(context: Context): BubblePopDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BubblePopDatabase::class.java,
                    "bubble_pop_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
