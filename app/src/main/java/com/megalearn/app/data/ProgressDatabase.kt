package com.megalearn.app.data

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

@Entity(tableName = "learner_progress")
data class LearnerProgress(
    @PrimaryKey val id: Int = 1,
    val selectedCourseId: String = "",
    val xp: Int = 0,
    val hearts: Int = 5,
    val streak: Int = 0,
    val completedLessons: Int = 0,
    val totalCorrect: Int = 0,
    val lastStudyDate: String = ""
)

@Dao
interface ProgressDao {
    @Query("SELECT * FROM learner_progress WHERE id = 1")
    fun observe(): Flow<LearnerProgress?>

    @Query("SELECT * FROM learner_progress WHERE id = 1")
    suspend fun get(): LearnerProgress?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(progress: LearnerProgress)
}

@Database(entities = [LearnerProgress::class], version = 1, exportSchema = false)
abstract class ProgressDatabase : RoomDatabase() {
    abstract fun progressDao(): ProgressDao

    companion object {
        fun create(context: Context): ProgressDatabase =
            Room.databaseBuilder(context, ProgressDatabase::class.java, "megalean-progress.db")
                .build()
    }
}
