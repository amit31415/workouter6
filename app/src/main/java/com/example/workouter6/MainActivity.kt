package com.example.workouter6

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.workouter6.db.DailyLog
import com.example.workouter6.db.WorkoutPlan
import com.prolificinteractive.materialcalendarview.MaterialCalendarView
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.DayViewDecorator
import com.prolificinteractive.materialcalendarview.DayViewFacade
import com.prolificinteractive.materialcalendarview.spans.DotSpan
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.HashSet

class MainActivity : AppCompatActivity() {

    private val mainViewModel: MainViewModel by viewModels {
        MainViewModelFactory(application)
    }

    private lateinit var calendarView: MaterialCalendarView
    private lateinit var routineTextView: TextView
    private lateinit var btnStartDefaultWorkout: Button
    private lateinit var btnGoToRoutine: LinearLayout
    private lateinit var btnGoToPlans: LinearLayout
    private lateinit var btnStartLightMode: Button
    private lateinit var tvWeekWorkoutsCount: TextView
    private lateinit var tvStreakCount: TextView

    private var routinePlanIdForToday: Int? = null
    private var routinePlanNameForToday: String? = null
    private var allWorkoutPlans: List<WorkoutPlan> = emptyList()
    private var isStartupDialogShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            setContentView(R.layout.activity_main)
        } catch (e: Exception) {
            Log.e("MainActivity", "Error setting content view", e)
            Toast.makeText(this, "שגיאה בטעינת המסך הראשי", Toast.LENGTH_LONG).show()
            return
        }

        try {
            calendarView = findViewById(R.id.calendarViewMaterial)
            routineTextView = findViewById(R.id.textViewRoutine)
            btnStartDefaultWorkout = findViewById(R.id.btnStartDefaultWorkout)
            btnGoToRoutine = findViewById(R.id.btnGoToRoutine)
            btnGoToPlans = findViewById(R.id.btnGoToPlans)
            btnStartLightMode = findViewById(R.id.btnStartLightMode)
            tvWeekWorkoutsCount = findViewById(R.id.tvWeekWorkoutsCount)
            tvStreakCount = findViewById(R.id.tvStreakCount)
        } catch (e: Exception) {
            Log.e("MainActivity", "Error finding views", e)
            Toast.makeText(this, "שגיאה בחיבור רכיבי המסך", Toast.LENGTH_LONG).show()
            return
        }

        enableEdgeToEdge()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        calendarView.setOnDateChangedListener { widget, date, selected ->
            val calendar = Calendar.getInstance()
            calendar.set(date.year, date.month - 1, date.day, 0, 0, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            val selectedDateMillis = calendar.timeInMillis

            val intent = Intent(this, DayDetailActivity::class.java)
            intent.putExtra("SELECTED_DATE_MILLIS", selectedDateMillis)
            startActivity(intent)
        }

        btnStartDefaultWorkout.setOnClickListener {
            showStartWorkoutDialog()
        }

        btnGoToRoutine.setOnClickListener {
            startActivity(Intent(this, EditRoutineActivity::class.java))
        }

        btnGoToPlans.setOnClickListener {
            startActivity(Intent(this, WorkoutPlansListActivity::class.java))
        }

        btnStartLightMode.setOnClickListener {
            val intent = Intent(this, WorkoutExecutionActivity::class.java)
            intent.putExtra("PLAN_ID", -1)
            startActivity(intent)
            Toast.makeText(this, "מתחיל אימון לייט...", Toast.LENGTH_SHORT).show()
        }

        listenToRoutineAndPlans()
    }

    private fun listenToRoutineAndPlans() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                mainViewModel.allLogs.collect { logs ->
                    updateCalendarDecorators(logs)
                    updateStatistics(logs)
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                mainViewModel.currentRoutine.collect { routine ->
                    val calendar = Calendar.getInstance()
                    val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)

                    val routineForToday = routine.find { it.dayOfWeek == dayOfWeek }
                    routinePlanIdForToday = routineForToday?.assignedPlanId
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                mainViewModel.allWorkoutPlans.collect { plans ->
                    allWorkoutPlans = plans
                    updateRoutineText()
                }
            }
        }
    }

    private fun updateRoutineText() {
        routinePlanNameForToday = if (routinePlanIdForToday != null) {
            allWorkoutPlans.find { it.planId == routinePlanIdForToday }?.name
        } else {
            null
        }

        if (routinePlanNameForToday != null) {
            routineTextView.text = routinePlanNameForToday
            btnStartDefaultWorkout.isEnabled = true
        } else {
            routineTextView.text = "יום מנוחה 😌"
            btnStartDefaultWorkout.isEnabled = false
        }
    }

    private fun updateCalendarDecorators(logs: List<DailyLog>) {
        val eventsByColor = mutableMapOf<String, HashSet<CalendarDay>>()

        for (log in logs) {
            if (!log.didWorkout) continue

            val calendar = Calendar.getInstance()
            calendar.timeInMillis = log.date
            val calendarDay = CalendarDay.from(
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH)
            )

            val color = log.feelingColor.lowercase()

            if (!eventsByColor.containsKey(color)) {
                eventsByColor[color] = HashSet()
            }
            eventsByColor[color]?.add(calendarDay)
        }

        calendarView.removeDecorators()

        eventsByColor.forEach { (colorName, dates) ->
            val colorInt = getColorForFeeling(colorName)
            calendarView.addDecorator(EventDecorator(colorInt, dates))
        }

        Log.d("MainActivity", "עודכנו נקודות בלוח השנה בצבעים הנכונים!")
    }

    private fun getColorForFeeling(feeling: String): Int {
        return when (feeling.lowercase()) {
            "red" -> Color.parseColor("#DC3545")
            "green" -> Color.parseColor("#28A745")
            "blue" -> Color.parseColor("#007AFF")
            "dark_purple" -> Color.parseColor("#343A40")
            "light_purple" -> Color.parseColor("#6F42C1")
            "orange" -> Color.parseColor("#FD7E14")
            else -> Color.LTGRAY
        }
    }

    private fun updateStatistics(logs: List<DailyLog>) {
        val calendar = Calendar.getInstance()

        // אימונים השבוע
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val weekStart = calendar.timeInMillis

        calendar.add(Calendar.DAY_OF_YEAR, 7)
        val weekEnd = calendar.timeInMillis

        val weekWorkouts = logs.count { it.didWorkout && it.date in weekStart..weekEnd }
        tvWeekWorkoutsCount.text = weekWorkouts.toString()

        // חישוב Streak
        val sortedLogs = logs.filter { it.didWorkout }.sortedByDescending { it.date }
        var streak = 0
        val today = Calendar.getInstance()
        today.set(Calendar.HOUR_OF_DAY, 0)
        today.set(Calendar.MINUTE, 0)
        today.set(Calendar.SECOND, 0)
        today.set(Calendar.MILLISECOND, 0)

        var currentDate = today.timeInMillis

        for (log in sortedLogs) {
            val logCalendar = Calendar.getInstance()
            logCalendar.timeInMillis = log.date
            logCalendar.set(Calendar.HOUR_OF_DAY, 0)
            logCalendar.set(Calendar.MINUTE, 0)
            logCalendar.set(Calendar.SECOND, 0)
            logCalendar.set(Calendar.MILLISECOND, 0)

            if (logCalendar.timeInMillis == currentDate) {
                streak++
                currentDate -= 24 * 60 * 60 * 1000
            } else if (logCalendar.timeInMillis < currentDate) {
                break
            }
        }

        tvStreakCount.text = streak.toString()
    }

    private fun showStartWorkoutDialog() {
        val options = mutableListOf<String>()
        var dailyPlanAvailable = false

        if (routinePlanIdForToday != null) {
            options.add("בצע את האימון היומי ($routinePlanNameForToday)")
            dailyPlanAvailable = true
        } else {
            options.add("היום יום מנוחה (אין אימון יומי)")
            dailyPlanAvailable = false
        }

        options.add("בחר אימון אחר מהרשימה...")
        options.add("ביטול")

        AlertDialog.Builder(this)
            .setTitle("התחל אימון")
            .setItems(options.toTypedArray()) { dialog, which ->
                when (which) {
                    0 -> {
                        if (dailyPlanAvailable) {
                            val intent = Intent(this, WorkoutConfirmationActivity::class.java)
                            intent.putExtra("PLAN_ID", routinePlanIdForToday)
                            startActivity(intent)
                        } else {
                            dialog.dismiss()
                        }
                    }
                    1 -> {
                        showWorkoutPlanSelectionDialog()
                    }
                    2 -> {
                        dialog.dismiss()
                    }
                }
            }
            .show()
    }

    private fun showWorkoutPlanSelectionDialog() {
        if (allWorkoutPlans.isEmpty()) {
            Toast.makeText(this, "אין תוכניות אימון שמורות!", Toast.LENGTH_SHORT).show()
            return
        }

        val planNames = allWorkoutPlans.map { it.name }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("בחר תוכנית אימון")
            .setItems(planNames) { dialog, which ->
                val selectedPlan = allWorkoutPlans[which]
                val intent = Intent(this, WorkoutConfirmationActivity::class.java)
                intent.putExtra("PLAN_ID", selectedPlan.planId)
                startActivity(intent)
                dialog.dismiss()
            }
            .setNegativeButton("ביטול") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private class EventDecorator(
        private val color: Int,
        dates: Collection<CalendarDay>
    ) : DayViewDecorator {
        private val dates: HashSet<CalendarDay> = HashSet(dates)

        override fun shouldDecorate(day: CalendarDay): Boolean {
            return dates.contains(day)
        }

        override fun decorate(view: DayViewFacade) {
            view.addSpan(DotSpan(8f, color))
        }
    }
}