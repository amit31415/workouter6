package com.example.workouter6

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.workouter6.db.PlanExercise
import kotlinx.coroutines.launch

class WorkoutConfirmationActivity : AppCompatActivity() {

    private lateinit var tvConfirmationTitle: TextView
    private lateinit var llConfirmationExercisesContainer: LinearLayout
    private lateinit var btnStartWorkout: Button
    private lateinit var btnCancelWorkout: Button

    private var currentPlanId: Int = -1

    // טוען את ה-ViewModel באמצעות ה-Factory שיצרנו
    private val viewModel: WorkoutConfirmationViewModel by viewModels {
        WorkoutConfirmationViewModelFactory(application, currentPlanId)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_workout_confirmation)

        // 1. קבל את ה-ID מה-Intent
        currentPlanId = intent.getIntExtra("PLAN_ID", -1)
        if (currentPlanId == -1) {
            Toast.makeText(this, "שגיאה: לא התקבל מזהה תוכנית.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // 2. חבר את הרכיבים
        tvConfirmationTitle = findViewById(R.id.tvConfirmationTitle)
        llConfirmationExercisesContainer = findViewById(R.id.llConfirmationExercisesContainer)
        btnStartWorkout = findViewById(R.id.btnStartWorkout)
        btnCancelWorkout = findViewById(R.id.btnCancelWorkout)

        // 3. הגדר מאזינים לכפתורים
        btnCancelWorkout.setOnClickListener {
            finish() // פשוט סגור את המסך
        }

        btnStartWorkout.setOnClickListener {
            startWorkout()
        }

        // 4. התחבר ל-ViewModel והאזן לשינויים
        observeViewModel()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // האזן לשינויים בשם התוכנית
                launch {
                    viewModel.plan.collect { plan ->
                        plan?.let {
                            tvConfirmationTitle.text = "אימון: ${it.name}"
                        }
                    }
                }

                // האזן לשינויים ברשימת התרגילים
                launch {
                    viewModel.exercises.collect { exercises ->
                        populateExerciseList(exercises)
                    }
                }
            }
        }
    }

    /**
     * ממלא את ה-ScrollView ברשימת התרגילים
     */
    private fun populateExerciseList(exercises: List<PlanExercise>) {
        // נקה את הרשימה הקיימת (אם יש)
        llConfirmationExercisesContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)

        if (exercises.isEmpty()) {
            tvConfirmationTitle.text = "תוכנית אימון ריקה"
            return
        }

        exercises.forEachIndexed { index, exercise ->
            // 1. נפח את ה-Layout של הפריט
            val itemView = inflater.inflate(R.layout.workout_confirmation_exercise_item, llConfirmationExercisesContainer, false)

            // 2. מצא את הרכיבים בתוך הפריט
            val tvName: TextView = itemView.findViewById(R.id.tvItemExerciseName)
            val tvDetails: TextView = itemView.findViewById(R.id.tvItemExerciseDetails)

            // 3. מלא את הנתונים
            tvName.text = "${index + 1}. ${exercise.exerciseName}"

            // 4. בנה את מחרוזת הפרטים (עם בדיקות null/empty)
            val details = mutableListOf<String>()
            exercise.sets?.takeIf { it.isNotBlank() }?.let { details.add("סטים: $it") }
            exercise.reps?.takeIf { it.isNotBlank() }?.let { details.add("חזרות: $it") }
            exercise.weight?.takeIf { it.isNotBlank() }?.let { details.add("משקל: $it") }
            exercise.restTimeSeconds?.let { details.add("מנוחה: ${it}שנ'") }

            tvDetails.text = details.joinToString(", ")

            // 5. הוסף את הפריט המלא ל-Container
            llConfirmationExercisesContainer.addView(itemView)
        }
    }

    /**
     * מפעיל את מסך ביצוע האימון ומעביר אליו את ה-ID
     */
    private fun startWorkout() {
        val intent = Intent(this, WorkoutExecutionActivity::class.java)
        intent.putExtra("PLAN_ID", currentPlanId)
        startActivity(intent)

        // סגור את המסך הנוכחי כדי שהמשתמש לא יחזור אליו בלחיצה על "אחורה"
        finish()
    }
}