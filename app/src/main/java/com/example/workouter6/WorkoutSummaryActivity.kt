package com.example.workouter6 // ודא שזה שם החבילה שלך

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.children
import com.example.workouter6.db.AppDatabase
import com.example.workouter6.db.DailyLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class WorkoutSummaryActivity : AppCompatActivity() {

    private lateinit var btnSaveWorkout: Button
    private lateinit var etNotes: EditText
    private lateinit var feelingButtonsGrid: GridLayout
    private lateinit var llCompletedExercisesContainer: LinearLayout

    private var selectedFeelingColor: String? = null
    private val db by lazy { AppDatabase.getDatabase(this) }
    private var completedExercises: ArrayList<Map<String, Serializable>>? = null
    // הסרנו את המשתנה planName

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_workout_summary)

        btnSaveWorkout = findViewById(R.id.btnSaveWorkout)
        etNotes = findViewById(R.id.etNotes)
        feelingButtonsGrid = findViewById(R.id.gridFeelingButtons)
        llCompletedExercisesContainer = findViewById(R.id.llCompletedExercisesContainer)

        try {
            completedExercises = intent.getSerializableExtra("COMPLETED_EXERCISES") as? ArrayList<Map<String, Serializable>>

            if (completedExercises == null) {
                Log.e("WorkoutSummary", "לא התקבלו נתוני תרגילים!")
                Toast.makeText(this, "שגיאה בקבלת נתוני האימון.", Toast.LENGTH_SHORT).show()
            } else {
                populateCompletedExercises()
            }
        } catch (e: Exception) {
            Log.e("WorkoutSummary", "שגיאה בקריאת נתונים מה-Intent", e)
        }

        btnSaveWorkout.setOnClickListener {
            saveWorkoutToDatabase()
        }

        setupFeelingButtons()
    }

    private fun setupFeelingButtons() {
        feelingButtonsGrid.children.forEach { view ->
            if (view is Button) {
                view.setOnClickListener {
                    selectedFeelingColor = it.tag as? String
                    updateFeelingButtonsSelection()
                }
            }
        }
    }

    private fun updateFeelingButtonsSelection() {
        feelingButtonsGrid.children.forEach { view ->
            if (view is Button) {
                view.alpha = if (view.tag == selectedFeelingColor) 1.0f else 0.5f
            }
        }
    }

    // --- ↓ ↓ ↓ התיקון כאן ↓ ↓ ↓ ---
    private fun populateCompletedExercises() {
        llCompletedExercisesContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)
        // פורמט מקוצר יותר לסיכום
        val timeFormat = SimpleDateFormat("mm:ss", Locale.getDefault())

        completedExercises?.forEachIndexed { index, exerciseData ->
            // 1. נפח את ה-layout החדש שיצרנו
            val exerciseView = inflater.inflate(R.layout.summary_exercise_item, llCompletedExercisesContainer, false)
            // 2. מצא את ה-TextView בתוך ה-layout החדש
            val tvExerciseInfo: TextView = exerciseView.findViewById(R.id.tvSummaryExerciseInfo)

            // 3. אסוף את הנתונים (כמו קודם)
            val name = exerciseData["exerciseName"] as? String ?: "תרגיל ${index + 1}"
            val timeMs = exerciseData["timeMs"] as? Long ?: 0L
            val reps = exerciseData["repCount"] as? Int ?: 0
            // val lapTimes = exerciseData["lapTimes"] as? ArrayList<Long> // כרגע לא מציגים הקפות

            // 4. בנה את הטקסט
            val timeFormatted = timeFormat.format(Date(timeMs))
            val infoText = "$name: $reps חזרות ($timeFormatted)"

            // 5. הצג את הטקסט
            tvExerciseInfo.text = infoText
            llCompletedExercisesContainer.addView(exerciseView)
        }
    }
    // --- ↑ ↑ ↑ סוף התיקון ↑ ↑ ↑ ---

    private fun saveWorkoutToDatabase() {
        if (selectedFeelingColor == null) {
            Toast.makeText(this, "אנא בחר הרגשה לפני השמירה.", Toast.LENGTH_SHORT).show()
            return
        }

        val notes = etNotes.text.toString()
        val today = Date().time
        val totalWorkoutTimeMs = completedExercises?.sumOf { it["timeMs"] as? Long ?: 0L } ?: 0L

        val logEntry = DailyLog(
            date = today,
            feelingColor = selectedFeelingColor!!,
            didWorkout = true,
            workoutTimeMinutes = TimeUnit.MILLISECONDS.toMinutes(totalWorkoutTimeMs).toInt(),
            persistencePercent = null,
            quitPercent = null,
            notes = notes
        )

        CoroutineScope(Dispatchers.Main).launch {
            withContext(Dispatchers.IO) {
                db.dailyLogDao().insertLog(logEntry)
            }
            Toast.makeText(this@WorkoutSummaryActivity, "אימון נשמר!", Toast.LENGTH_LONG).show()
            val intent = Intent(this@WorkoutSummaryActivity, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}