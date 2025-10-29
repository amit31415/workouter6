package com.example.workouter6.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [DailyLog::class, WorkoutPlan::class, PlanExercise::class, Routine::class],
    // --- ↓ ↓ ↓ **חשוב!** חזרנו לגרסה 5 ↓ ↓ ↓ ---
    version = 5,
    // --- ↑ ↑ ↑ סוף חזרה לגרסה ↑ ↑ ↑ ---
    exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dailyLogDao(): DailyLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "workouter_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}