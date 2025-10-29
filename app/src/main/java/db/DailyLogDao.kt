package com.example.workouter6.db // ודא שזה שם החבילה שלך

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyLogDao {

    // --- Daily Logs ---
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertLog(log: DailyLog)
    @Query("SELECT * FROM daily_logs_table ORDER BY date DESC") fun getAllLogs(): Flow<List<DailyLog>>
    @Query("SELECT * FROM daily_logs_table WHERE date BETWEEN :startTime AND :endTime ORDER BY date ASC") fun getLogsForDateRange(startTime: Long, endTime: Long): Flow<List<DailyLog>>

    // --- Workout Plans ---
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertWorkoutPlan(plan: WorkoutPlan): Long
    @Query("SELECT * FROM workout_plans_table ORDER BY name ASC") fun getAllWorkoutPlans(): Flow<List<WorkoutPlan>>
    @Query("SELECT * FROM workout_plans_table WHERE planId = :planId LIMIT 1") suspend fun getWorkoutPlanById(planId: Int): WorkoutPlan?
    @Query("DELETE FROM workout_plans_table WHERE planId = :planId") suspend fun deleteWorkoutPlanById(planId: Int)
    // --- ↓ ↓ ↓ פונקציה חדשה למחיקה מרובה ↓ ↓ ↓ ---
    @Query("DELETE FROM workout_plans_table WHERE planId IN (:planIds)") suspend fun deleteWorkoutPlansByIds(planIds: List<Int>)
    // --- ↑ ↑ ↑ סוף הפונקציה החדשה ↑ ↑ ↑ ---

    // --- Plan Exercises ---
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllExercises(exercises: List<PlanExercise>)
    @Query("SELECT * FROM plan_exercises_table WHERE ownerPlanId = :planId ORDER BY exerciseId ASC") suspend fun getExercisesForPlan(planId: Int): List<PlanExercise>
    @Query("DELETE FROM plan_exercises_table WHERE ownerPlanId = :planId") suspend fun deleteExercisesForPlan(planId: Int)

    // --- Routines ---
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertRoutineDay(routineDay: Routine)
    @Query("SELECT * FROM routines_table WHERE userId = :userId ORDER BY dayOfWeek ASC") fun getRoutineForUser(userId: Int = 0): Flow<List<Routine>>
    @Query("SELECT * FROM routines_table WHERE dayOfWeek = :dayOfWeek AND userId = :userId LIMIT 1") suspend fun getRoutineForDay(dayOfWeek: Int, userId: Int = 0): Routine?
}