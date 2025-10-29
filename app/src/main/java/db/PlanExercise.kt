package com.example.workouter6.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "plan_exercises_table",
    foreignKeys = [ForeignKey(entity = WorkoutPlan::class,
        parentColumns = ["planId"],
        childColumns = ["ownerPlanId"],
        onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["ownerPlanId"])]
)
data class PlanExercise(
    @PrimaryKey(autoGenerate = true)
    val exerciseId: Int = 0,
    val ownerPlanId: Int,
    val exerciseName: String,
    val sets: String?,
    val reps: String?,
    val weight: String?,
    val restTimeSeconds: Int? = null, // זמן מנוחה רצוי
    // --- ↓ ↓ ↓ השדה החדש שהוספנו ↓ ↓ ↓ ---
    val legitimateRestTimeSeconds: Int? = null, // זמן מנוחה לגיטימי (צהוב)
    // --- ↑ ↑ ↑ סוף השדה החדש ↑ ↑ ↑ ---
    val notes: String? = null
)