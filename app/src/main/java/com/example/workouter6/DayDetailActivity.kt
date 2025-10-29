package com.example.workouter6 // ודא שזה שם החבילה שלך

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.workouter6.db.DailyLog
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class DayDetailActivity : AppCompatActivity() {

    private lateinit var tvDateTitle: TextView
    private lateinit var llWorkoutListContainer: LinearLayout

    private val dayDetailViewModel: DayDetailViewModel by viewModels {
        val dateMillis = intent.getLongExtra("SELECTED_DATE_MILLIS", -1L)
        if (dateMillis == -1L) {
            Log.e("DayDetailActivity", "לא התקבל SELECTED_DATE_MILLIS מה-Intent!")
            Toast.makeText(this, "שגיאה בקבלת התאריך", Toast.LENGTH_SHORT).show()
        }
        DayDetailViewModelFactory(application, dateMillis)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_day_detail)

        tvDateTitle = findViewById(R.id.tvDateTitle)
        llWorkoutListContainer = findViewById(R.id.llWorkoutListContainer)

        val selectedDateMillis = intent.getLongExtra("SELECTED_DATE_MILLIS", -1L)
        if (selectedDateMillis != -1L) {
            val date = Date(selectedDateMillis)
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            tvDateTitle.text = "אימונים בתאריך: ${dateFormat.format(date)}"
        } else {
            tvDateTitle.text = "שגיאה בקריאת התאריך"
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dayDetailViewModel.logsForDay.collect { logs ->
                    populateWorkoutList(logs)
                }
            }
        }
    }

    private fun populateWorkoutList(logs: List<DailyLog>) {
        llWorkoutListContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)

        if (logs.isEmpty()) {
            val noWorkoutText = TextView(this)
            noWorkoutText.text = "לא בוצעו אימונים ביום זה."
            noWorkoutText.textSize = 16f
            llWorkoutListContainer.addView(noWorkoutText)
            return
        }

        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

        logs.forEach { log ->
            val cardView = inflater.inflate(R.layout.workout_card_item, llWorkoutListContainer, false)

            val viewFeelingColor: View = cardView.findViewById(R.id.viewFeelingColor)
            val tvWorkoutTimeOfDay: TextView = cardView.findViewById(R.id.tvWorkoutTimeOfDay)
            val tvWorkoutDuration: TextView = cardView.findViewById(R.id.tvWorkoutDuration)
            // הסרנו את החיבור ל-tvWorkoutPlanName
            val tvWorkoutNotes: TextView = cardView.findViewById(R.id.tvWorkoutNotes)

            // צבע עיגול
            val feelingColorInt = getColorForFeeling(log.feelingColor)
            val background = viewFeelingColor.background
            if (background is GradientDrawable) {
                background.setColor(feelingColorInt)
            } else {
                viewFeelingColor.setBackgroundColor(feelingColorInt)
            }

            // זמן ומשך
            val workoutTimeStr = timeFormat.format(Date(log.date))
            tvWorkoutTimeOfDay.text = "אימון בשעה $workoutTimeStr"

            log.workoutTimeMinutes?.let { minutes ->
                if (minutes > 0) {
                    tvWorkoutDuration.text = "($minutes דק')"
                    tvWorkoutDuration.visibility = View.VISIBLE
                } else { tvWorkoutDuration.visibility = View.GONE }
            } ?: run { tvWorkoutDuration.visibility = View.GONE }

            // הסרנו את הצגת שם התוכנית

            // הערות
            log.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                tvWorkoutNotes.text = "הערות: $notes"
                tvWorkoutNotes.visibility = View.VISIBLE
            } ?: run { tvWorkoutNotes.visibility = View.GONE }

            // מאזין לחיצה (בלי ה-TODO)
            cardView.setOnClickListener {
                Toast.makeText(this, "אימון בשעה $workoutTimeStr", Toast.LENGTH_SHORT).show()
                // אין כאן פתיחה של מסך סטטיסטיקות
            }

            llWorkoutListContainer.addView(cardView)
        }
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

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}