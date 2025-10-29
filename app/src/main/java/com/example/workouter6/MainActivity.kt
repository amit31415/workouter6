package com.example.workouter6 // ודא שזה שם החבילה שלך

import android.content.Intent
import android.graphics.Color // <-- ייבוא חזר
import android.os.Bundle
import android.util.Log
import android.widget.Button
// import android.widget.CalendarView // <-- הסרנו
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
// import androidx.core.content.ContextCompat // <-- הסרנו (עדיין לא משתמשים)
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.workouter6.db.DailyLog
import com.example.workouter6.db.WorkoutPlan

// ייבואים חזרו
import com.prolificinteractive.materialcalendarview.MaterialCalendarView
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.DayViewDecorator
import com.prolificinteractive.materialcalendarview.DayViewFacade
import com.prolificinteractive.materialcalendarview.spans.DotSpan
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.threeten.bp.Instant
import org.threeten.bp.LocalDate
import org.threeten.bp.ZoneId
import java.util.HashSet

import java.util.Calendar // עדיין נחוץ
import java.util.Date // עדיין נחוץ

class MainActivity : AppCompatActivity() {

    private val mainViewModel: MainViewModel by viewModels {
        MainViewModelFactory(application)
    }

    private lateinit var calendarView: MaterialCalendarView // חזרנו לזה
    private lateinit var routineTextView: TextView
    private lateinit var btnStartDefaultWorkout: Button
    private lateinit var btnGoToRoutine: Button
    private lateinit var btnGoToPlans: Button
    private lateinit var btnStartLightMode: Button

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
            calendarView = findViewById(R.id.calendarViewMaterial) // חזרנו ל-ID החדש
            routineTextView = findViewById(R.id.textViewRoutine)
            btnStartDefaultWorkout = findViewById(R.id.btnStartDefaultWorkout)
            btnGoToRoutine = findViewById(R.id.btnGoToRoutine)
            btnGoToPlans = findViewById(R.id.btnGoToPlans)
            btnStartLightMode = findViewById(R.id.btnStartLightMode)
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

        // מאזין ל-MaterialCalendarView
        calendarView.setOnDateChangedListener { widget, date, selected ->
            val localDate = date.date
            val selectedDateMillis = localDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

            val intent = Intent(this, DayDetailActivity::class.java).apply {
                putExtra("SELECTED_DATE_MILLIS", selectedDateMillis)
            }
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

                combine(
                    mainViewModel.currentRoutine,
                    mainViewModel.allWorkoutPlans,
                    mainViewModel.allLogs
                ) { routine, plans, logs ->
                    Triple(routine, plans, logs)
                }.collect { (routine, plans, logs) ->

                    allWorkoutPlans = plans

                    // שימוש ב-ThreeTen
                    val today = LocalDate.now()
                    val dayOfWeekEnum = today.dayOfWeek.value
                    val todayCalendarConst = (dayOfWeekEnum % 7) + 1

                    val routineForToday = routine.find { it.dayOfWeek == todayCalendarConst }
                    routinePlanIdForToday = routineForToday?.assignedPlanId
                    routinePlanNameForToday = if (routinePlanIdForToday != null) {
                        plans.find { it.planId == routinePlanIdForToday }?.name
                    } else {
                        null
                    }

                    updateRoutineText(routinePlanNameForToday)
                    checkAndUpdateWorkoutIndicator(logs) // הפעלנו מחדש

                    val calendar = Calendar.getInstance()
                    val todayStart = calendar.apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
                    val todayEnd = calendar.apply { set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999) }.timeInMillis
                    val hasWorkedOutToday = logs.any { it.date in todayStart..todayEnd }

                    if (routinePlanIdForToday != null && !isStartupDialogShown && !hasWorkedOutToday) {
                        isStartupDialogShown = true
                        showReadyForWorkoutDialog(routinePlanNameForToday ?: "שם לא ידוע")
                    }
                }
            }
        }
    }

    // פונקציית הנקודות חזרה (אבל עדיין לא יודעת את הצבעים הנכונים)
    private fun checkAndUpdateWorkoutIndicator(logs: List<DailyLog>) {
        val eventDates = HashSet<CalendarDay>()
        val defaultZone = ZoneId.systemDefault()

        for (log in logs) {
            val localDate = Instant.ofEpochMilli(log.date).atZone(defaultZone).toLocalDate()
            eventDates.add(CalendarDay.from(localDate))
        }

        calendarView.removeDecorators() // נקה קודמים
        if (eventDates.isNotEmpty()) {
            // כרגע, כל הנקודות יהיו אדומות כברירת מחדל
            calendarView.addDecorator(EventDecorator(Color.RED, eventDates))
        }
        Log.d("MainActivity", "עודכנו ${eventDates.size} נקודות בלוח השנה (כרגע כולן אדומות)")
    }


    private fun updateRoutineText(planName: String?) {
        if (planName != null) {
            routineTextView.text = "האימון של היום (לפי השגרה): $planName"
            btnStartDefaultWorkout.isEnabled = true
        } else {
            routineTextView.text = "היום יום מנוחה לפי השגרה"
            btnStartDefaultWorkout.isEnabled = true
        }
    }

    // הדיאלוגים נשארים זהים (פותחים את מסך האישור)
    private fun showReadyForWorkoutDialog(planName: String) {
        AlertDialog.Builder(this)
            .setTitle("מוכן לאימון?")
            .setMessage("האם אתה מוכן לאימון של היום?\n($planName)")
            .setPositiveButton("ברורררררר") { dialog, _ ->
                if (routinePlanIdForToday == null) {
                    Toast.makeText(this, "שגיאה: לא נמצא ID לאימון היומי", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val intent = Intent(this, WorkoutConfirmationActivity::class.java)
                intent.putExtra("PLAN_ID", routinePlanIdForToday)
                startActivity(intent)
                dialog.dismiss()
            }
            .setNegativeButton("עדיין לא אח שלי היקר") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(false)
            .show()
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
                // הקוד עם המספרים אמור לעבוד עכשיו כשהבנייה תקינה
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

    // קלאס הנקודות חזר
    private class EventDecorator(
        private val color: Int,
        dates: Collection<CalendarDay>
    ) : DayViewDecorator {

        private val dates: HashSet<CalendarDay> = HashSet(dates)

        override fun shouldDecorate(day: CalendarDay): Boolean {
            return dates.contains(day)
        }

        override fun decorate(view: DayViewFacade) {
            view.addSpan(DotSpan(5f, color))
        }
    }
}