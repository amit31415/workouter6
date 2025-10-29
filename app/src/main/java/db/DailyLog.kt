package com.example.workouter6.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_logs_table")
data class DailyLog(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val date: Long,
    val feelingColor: String,
    val didWorkout: Boolean,
    val workoutTimeMinutes: Int?,
    val persistencePercent: Int?, // נשאר מהגרסה הישנה, כרגע לא בשימוש
    val quitPercent: Int?, // נשאר מהגרסה הישנה, כרגע לא בשימוש
    // השדה workoutPlanName הוסר מכאן
    val notes: String?
)