package com.example.workouter6 // ודא שזה שם החבילה שלך

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.workouter6.db.AppDatabase
import com.example.workouter6.db.PlanExercise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.Serializable

class WorkoutExecutionActivity : AppCompatActivity() {

    private val db by lazy { AppDatabase.getDatabase(this) }

    private var planId: Int = -1
    private lateinit var exercises: List<PlanExercise>
    private var currentExerciseIndex = 0

    private lateinit var exerciseLauncher: ActivityResultLauncher<Intent>
    private lateinit var transitionLauncher: ActivityResultLauncher<Intent>

    private val completedExerciseData = mutableListOf<Map<String, Serializable>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_workout_execution)

        planId = intent.getIntExtra("PLAN_ID", -1)
        registerLaunchers()

        if (planId == -1) {
            startLightWorkout()
        } else if (planId > 0) {
            loadExercisesAndStart()
        } else {
            Log.e("WorkoutExecution", "לא התקבל ID תוכנית תקין (קיבלנו $planId)")
            Toast.makeText(this, "שגיאה: לא נבחרה תוכנית אימון.", Toast.LENGTH_LONG).show()
            finish(); return
        }
    }

    private fun registerLaunchers() {
        transitionLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                // קריאה לפונקציה שמוגדרת למטה
                launchLiveWorkoutActivity(currentExerciseIndex)
            } else {
                // קריאה לפונקציה שמוגדרת למטה
                finishWorkoutFlowAbruptly()
            }
        }

        exerciseLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data: Intent? = result.data
                val timeMs = data?.getLongExtra("EXERCISE_TIME_MS", 0L) ?: 0L
                val repCount = data?.getIntExtra("EXERCISE_REP_COUNT", 0) ?: 0
                val lapTimesList = data?.getSerializableExtra("EXERCISE_LAP_TIMES") as? ArrayList<Long>

                Log.d("WorkoutExecution", "תרגיל ${currentExerciseIndex + 1} הסתיים. זמן: $timeMs, חזרות: $repCount")
                saveCompletedExerciseData(timeMs, repCount, lapTimesList)

                currentExerciseIndex++
                if (currentExerciseIndex < exercises.size) {
                    // קריאה לפונקציה שמוגדרת למטה
                    startTransitionOrExercise(currentExerciseIndex)
                } else {
                    // קריאה לפונקציה שמוגדרת למטה
                    finishWorkout()
                }
            } else {
                Log.d("WorkoutExecution", "המשתמש יצא מהתרגיל.")
                // קריאה לפונקציה שמוגדרת למטה
                finishWorkoutFlowAbruptly()
            }
        }
    }

    private fun saveCompletedExerciseData(timeMs: Long, repCount: Int, lapTimesList: ArrayList<Long>?) {
        val exerciseResultMap = mutableMapOf<String, Serializable>()
        exerciseResultMap["exerciseName"] = exercises[currentExerciseIndex].exerciseName
        exerciseResultMap["timeMs"] = timeMs
        exerciseResultMap["repCount"] = repCount
        if (lapTimesList != null) {
            exerciseResultMap["lapTimes"] = lapTimesList
        }
        completedExerciseData.add(exerciseResultMap)
    }

    private fun startLightWorkout() {
        val dummyExercise = PlanExercise(
            exerciseId = 0, ownerPlanId = -1, exerciseName = "אימון לייט",
            sets = null, reps = null, weight = null,
            restTimeSeconds = 60, legitimateRestTimeSeconds = 90, notes = null
        )
        this.exercises = listOf(dummyExercise)
        this.currentExerciseIndex = 0
        Log.d("WorkoutExecution", "מתחיל אימון לייט...")
        // קריאה לפונקציה שמוגדרת למטה
        startTransitionOrExercise(currentExerciseIndex)
    }

    private fun loadExercisesAndStart() {
        lifecycleScope.launch {
            try {
                exercises = withContext(Dispatchers.IO) { db.dailyLogDao().getExercisesForPlan(planId) }
                if (exercises.isEmpty()) {
                    Log.w("WorkoutExecution", "לא נמצאו תרגילים לתוכנית ID: $planId")
                    Toast.makeText(this@WorkoutExecutionActivity, "שגיאה: התוכנית ריקה מתרגילים.", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    // קריאה לפונקציה שמוגדרת למטה
                    startTransitionOrExercise(currentExerciseIndex)
                }
            } catch (e: Exception) {
                Log.e("WorkoutExecution", "שגיאה בטעינת תרגילים", e)
                Toast.makeText(this@WorkoutExecutionActivity, "שגיאה בטעינת התרגילים.", Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    // --- ↓ ↓ ↓ הגדרות הפונקציות שהקומפיילר "לא מוצא" ↓ ↓ ↓ ---

    private fun startTransitionOrExercise(index: Int) {
        if (index < 0 || index >= exercises.size) {
            finishWorkout(); return
        }
        currentExerciseIndex = index
        val currentExercise = exercises[index]

        if (index > 0) {
            val intent = Intent(this, ExerciseTransitionActivity::class.java)
            intent.putExtra("NEXT_EXERCISE_NAME", currentExercise.exerciseName)
            transitionLauncher.launch(intent)
        } else {
            launchLiveWorkoutActivity(index) // הפעל ישר את התרגיל הראשון
        }
    }

    private fun launchLiveWorkoutActivity(index: Int){
        if (index < 0 || index >= exercises.size) return
        val exercise = exercises[index]
        val intent = Intent(this, LiveWorkoutActivity::class.java)

        intent.putExtra("EXERCISE_NAME", exercise.exerciseName)
        intent.putExtra("EXERCISE_SETS", exercise.sets)
        intent.putExtra("EXERCISE_REPS", exercise.reps)
        intent.putExtra("EXERCISE_WEIGHT", exercise.weight)
        intent.putExtra("EXERCISE_REST_SECONDS", exercise.restTimeSeconds ?: 60)
        intent.putExtra("EXERCISE_LEGIT_REST_SECONDS", exercise.legitimateRestTimeSeconds ?: (exercise.restTimeSeconds ?: 60) + 30)
        intent.putExtra("IS_LAST_EXERCISE", index == exercises.size - 1)

        Log.d("WorkoutExecution", "מפעיל את התרגיל: ${exercise.exerciseName} עם מנוחה של ${exercise.restTimeSeconds} שניות")
        exerciseLauncher.launch(intent)
    }

    private fun finishWorkout() {
        Log.d("WorkoutExecution", "האימון הסתיים!")
        val summaryIntent = Intent(this, WorkoutSummaryActivity::class.java)
        summaryIntent.putExtra("COMPLETED_EXERCISES", ArrayList(completedExerciseData))
        startActivity(summaryIntent)
        finish()
    }

    private fun finishWorkoutFlowAbruptly() {
        Toast.makeText(this, "האימון בוטל.", Toast.LENGTH_SHORT).show()
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        startActivity(intent)
        finish()
    }
    // --- ↑ ↑ ↑ סוף הגדרות הפונקציות ↑ ↑ ↑ ---
}