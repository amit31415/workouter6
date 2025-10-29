package com.example.workouter6.db // ודא שזה שם החבילה שלך

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_plans_table")
data class WorkoutPlan(
    @PrimaryKey(autoGenerate = true)
    val planId: Int = 0,
    val name: String // שם התוכנית (למשל "אימון A")
    // אפשר להוסיף כאן עוד שדות כמו 'description', 'default_rest' וכו'
)