package com.itmsd.aistudysprint.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Local Room SQLite database for AI StudySprint.
 */
@Database(
    entities = [StudyPlanEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(StudyPlanConverters::class)
abstract class StudySprintDatabase : RoomDatabase() {

    abstract fun studyPlanDao(): StudyPlanDao

    companion object {
        private const val DATABASE_NAME = "ai_studysprint.db"

        @Volatile
        private var instance: StudySprintDatabase? = null

        fun getInstance(context: Context): StudySprintDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudySprintDatabase::class.java,
                    DATABASE_NAME
                ).build().also { instance = it }
            }
        }
    }
}
