package com.example.workouter6 // ודא שזה שם החבילה שלך

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.AnimationDrawable // (הייבוא נשאר, למקרה שנחזיר בעתיד, לא מפריע)
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.example.workouter6.R
import java.util.ArrayList
import java.util.Locale
import java.util.concurrent.TimeUnit

class LiveWorkoutActivity : AppCompatActivity() {

    // (הצהרת רכיבים קיימים)
    private lateinit var tvWorkoutTitle: TextView; private lateinit var tvExerciseSets: TextView
    private lateinit var tvExerciseReps: TextView; private lateinit var tvExerciseWeight: TextView
    private lateinit var tvStopwatch: TextView; private lateinit var btnStartStop: Button
    private lateinit var btnRep: Button; private lateinit var btnNextOrFinish: Button
    private lateinit var llRepsContainer: LinearLayout; private lateinit var btnLessPrecision: Button
    private lateinit var btnMorePrecision: Button

    // --- רכיבים ומשתנים לטיימר מנוחה ---
    private lateinit var tvRestTimerLabel: TextView
    private lateinit var pbRestTimer: ProgressBar
    private var greenTimer: CountDownTimer? = null
    private var yellowTimer: CountDownTimer? = null
    private var idealRestTimeSeconds: Int = 60
    private var legitimateRestTimeSeconds: Int = 90
    private var isResting: Boolean = false
    private enum class RestPhase { GREEN, YELLOW, RED }
    private var currentRestPhase = RestPhase.GREEN
    // --- סוף רכיבי המנוחה ---

    // (משתנים קיימים לסטופר ראשי)
    private var stopwatchHandler = Handler(Looper.getMainLooper())
    private var isStopwatchRunning = false
    private var stopwatchStartTime = 0L
    private var timeWhenStopwatchStopped = 0L
    private var lastRepTime = 0L
    private var repCount = 1
    private var precisionLevel = 3
    private var isLastExercise = false
    private val lapTimes = mutableListOf<Long>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_live_workout)

        try {
            tvWorkoutTitle = findViewById(R.id.tvWorkoutTitle); tvExerciseSets = findViewById(R.id.tvExerciseSets)
            tvExerciseReps = findViewById(R.id.tvExerciseReps); tvExerciseWeight = findViewById(R.id.tvExerciseWeight)
            tvStopwatch = findViewById(R.id.tvStopwatch); btnStartStop = findViewById(R.id.btnStartStop)
            btnRep = findViewById(R.id.btnRep); btnNextOrFinish = findViewById(R.id.btnNextOrFinish)
            llRepsContainer = findViewById(R.id.llRepsContainer); btnLessPrecision = findViewById(R.id.btnLessPrecision)
            btnMorePrecision = findViewById(R.id.btnMorePrecision)
            tvRestTimerLabel = findViewById(R.id.tvRestTimerLabel)
            pbRestTimer = findViewById(R.id.pbRestTimer)
        } catch (e: Exception) {
            Toast.makeText(this, "שגיאה בחיבור רכיבי מסך האימון: ${e.message}", Toast.LENGTH_LONG).show()
            setResult(Activity.RESULT_CANCELED); finish(); return
        }

        val exerciseName = intent.getStringExtra("EXERCISE_NAME") ?: "תרגיל לא ידוע"
        idealRestTimeSeconds = intent.getIntExtra("EXERCISE_REST_SECONDS", 60)
        legitimateRestTimeSeconds = intent.getIntExtra("EXERCISE_LEGIT_REST_SECONDS", idealRestTimeSeconds + 30)
        if (legitimateRestTimeSeconds <= idealRestTimeSeconds) {
            legitimateRestTimeSeconds = idealRestTimeSeconds + 1
        }
        isLastExercise = intent.getBooleanExtra("IS_LAST_EXERCISE", false)
        tvWorkoutTitle.text = exerciseName
        tvExerciseSets.text = if (!intent.getStringExtra("EXERCISE_SETS").isNullOrBlank()) "סטים: ${intent.getStringExtra("EXERCISE_SETS")}" else ""
        tvExerciseReps.text = if (!intent.getStringExtra("EXERCISE_REPS").isNullOrBlank()) "חזרות: ${intent.getStringExtra("EXERCISE_REPS")}" else ""
        tvExerciseWeight.text = if (!intent.getStringExtra("EXERCISE_WEIGHT").isNullOrBlank()) "משקל: ${intent.getStringExtra("EXERCISE_WEIGHT")}" else ""

        timeWhenStopwatchStopped = 0L
        tvStopwatch.text = formatTime(timeWhenStopwatchStopped)

        btnNextOrFinish.text = if (isLastExercise) "סיים אימון" else "עבור לתרגיל הבא"
        btnNextOrFinish.setOnClickListener {
            stopAllTimers()
            val resultIntent = Intent()
            val finalTime = timeWhenStopwatchStopped + if (isStopwatchRunning) (SystemClock.elapsedRealtime() - stopwatchStartTime) else 0
            resultIntent.putExtra("EXERCISE_TIME_MS", finalTime)
            resultIntent.putExtra("EXERCISE_REP_COUNT", repCount -1)
            resultIntent.putExtra("EXERCISE_LAP_TIMES", ArrayList(lapTimes))
            setResult(Activity.RESULT_OK, resultIntent)
            finish()
        }

        btnStartStop.setOnClickListener {
            if (isResting) {
                // "דלג מנוחה"
                stopRestTimer()
            } else {
                // "Start/Stop" רגיל
                if (isStopwatchRunning) {
                    stopStopwatch()
                } else {
                    startStopwatch()
                }
            }
        }

        btnRep.setOnClickListener {
            if (!isStopwatchRunning) {
                Toast.makeText(this, "הפעל את הסטופר הראשי קודם", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            // 1. עצור כל טיימר מנוחה קיים (ירוק/צהוב/אדום)
            stopRestTimer()

            // 2. תעד הקפה (הסטופר הראשי ממשיך לרוץ)
            val now = SystemClock.elapsedRealtime()
            val totalTime = timeWhenStopwatchStopped + (now - stopwatchStartTime)
            val lapTime = if (lastRepTime == 0L) totalTime else (now - lastRepTime)
            lastRepTime = now
            lapTimes.add(lapTime)
            addRepTimeToList(repCount, lapTime, totalTime)
            repCount++

            // 3. הפעל טיימר מנוחה חדש
            startGreenTimer()
        }

        btnLessPrecision.setOnClickListener { changePrecision(decrease = true) }
        btnMorePrecision.setOnClickListener { changePrecision(decrease = false) }

    } // --- סוף onCreate ---

    // --- פונקציות טיימר מנוחה ---
    private fun startGreenTimer() {
        isResting = true
        tvRestTimerLabel.isVisible = true
        pbRestTimer.isVisible = true
        btnStartStop.text = "דלג מנוחה"
        btnStartStop.setBackgroundColor(ContextCompat.getColor(this, R.color.purple_500))
        pbRestTimer.progressDrawable = ContextCompat.getDrawable(this, R.drawable.rest_progress_bar_green)
        val idealTimeMs = (idealRestTimeSeconds * 1000).toLong()
        currentRestPhase = RestPhase.GREEN
        greenTimer?.cancel()
        greenTimer = object : CountDownTimer(idealTimeMs, 50) {
            override fun onTick(millisUntilFinished: Long) {
                pbRestTimer.progress = (millisUntilFinished * 1000 / idealTimeMs).toInt()
                tvRestTimerLabel.text = "מנוחה (רצויה): ${formatSecondsToMmSs(millisUntilFinished / 1000 + 1)}"
            }
            override fun onFinish() {
                startYellowTimer()
            }
        }.start()
    }

    private fun startYellowTimer() {
        val yellowDurationMs = (legitimateRestTimeSeconds - idealRestTimeSeconds) * 1000L
        if (yellowDurationMs <= 0) {
            startRedPhase()
            return
        }
        pbRestTimer.progressDrawable = ContextCompat.getDrawable(this, R.drawable.rest_progress_bar_yellow)
        currentRestPhase = RestPhase.YELLOW
        yellowTimer?.cancel()
        yellowTimer = object : CountDownTimer(yellowDurationMs, 50) {
            override fun onTick(millisUntilFinished: Long) {
                pbRestTimer.progress = (millisUntilFinished * 1000 / yellowDurationMs).toInt()
                tvRestTimerLabel.text = "מנוחה (לגיטימית): ${formatSecondsToMmSs(millisUntilFinished / 1000 + 1)}"
            }
            override fun onFinish() {
                startRedPhase()
            }
        }.start()
    }

    private fun startRedPhase() {
        pbRestTimer.progress = 1000 // הגדר למקסימום (ה-drawable מגדיר 1000)

        // --- ↓ ↓ ↓ השינוי כאן ↓ ↓ ↓ ---
        // החלפנו את האנימציה המהבהבת ב-drawable אדום רגיל וסטטי
        pbRestTimer.progressDrawable = ContextCompat.getDrawable(this, R.drawable.rest_progress_bar_red)
        // --- ↑ ↑ ↑ סוף השינוי ↑ ↑ ↑ ---

        currentRestPhase = RestPhase.RED
        tvRestTimerLabel.text = "מנוחה חריגה!"

        // (אין צורך להפעיל אנימציה)

        // --- הלוגיקה הקריטית נשארת זהה ---
        isResting = false // המנוחה "נגמרה", הכפתור חוזר לשלוט בסטופר

        // עדכן את הכפתור בהתאם למצב הסטופר הראשי
        if (isStopwatchRunning) {
            btnStartStop.text = "Stop"
            btnStartStop.setBackgroundColor(Color.parseColor("#FF9500")) // כתום
        } else {
            btnStartStop.text = if (timeWhenStopwatchStopped > 0) "Resume" else "Start"
            btnStartStop.setBackgroundColor(Color.parseColor("#34C759")) // ירוק
        }
    }


    private fun stopRestTimer() {
        greenTimer?.cancel(); yellowTimer?.cancel()

        // הקוד הזה ינסה לעצור אנימציה. אם היא לא רצה, הוא לא יעשה כלום
        // זה בטוח להשאיר אותו
        (pbRestTimer.progressDrawable as? AnimationDrawable)?.stop()

        greenTimer = null; yellowTimer = null
        isResting = false
        tvRestTimerLabel.isVisible = false
        pbRestTimer.isVisible = false

        // עדכן את כפתור הבקרה הראשי למצב "לא במנוחה"
        if (isStopwatchRunning) {
            btnStartStop.text = "Stop"; btnStartStop.setBackgroundColor(Color.parseColor("#FF9500"))
        } else {
            btnStartStop.text = if (timeWhenStopwatchStopped > 0) "Resume" else "Start"; btnStartStop.setBackgroundColor(Color.parseColor("#34C759"))
        }
    }
    // --- סוף פונקציות טיימר מנוחה ---

    // --- פונקציות סטופר ראשי ---
    private val stopwatchRunnable: Runnable = object : Runnable {
        override fun run() {
            if (isStopwatchRunning) {
                val millis = SystemClock.elapsedRealtime() - stopwatchStartTime + timeWhenStopwatchStopped
                tvStopwatch.text = formatTime(millis)
                stopwatchHandler.postDelayed(this, 50)
            }
        }
    }
    private fun startStopwatch() {
        stopwatchStartTime = SystemClock.elapsedRealtime()
        if (lastRepTime == 0L) {
            lastRepTime = stopwatchStartTime + timeWhenStopwatchStopped
        }
        isStopwatchRunning = true
        stopwatchHandler.post(stopwatchRunnable)

        if (!isResting) {
            btnStartStop.text = "Stop"
            btnStartStop.setBackgroundColor(Color.parseColor("#FF9500"))
        }
    }
    private fun stopStopwatch() {
        if (!isStopwatchRunning) return
        isStopwatchRunning = false
        stopwatchHandler.removeCallbacks(stopwatchRunnable)
        timeWhenStopwatchStopped += SystemClock.elapsedRealtime() - stopwatchStartTime
        tvStopwatch.text = formatTime(timeWhenStopwatchStopped)

        if (!isResting) {
            btnStartStop.text = if (timeWhenStopwatchStopped > 0) "Resume" else "Start"; btnStartStop.setBackgroundColor(Color.parseColor("#34C759"))
        }
    }
    private fun stopAllTimers() {
        stopRestTimer()
        stopStopwatch()
    }

    // --- פונקציות עזר (עם גוף מלא) ---
    private fun formatSecondsToMmSs(seconds: Long): String {
        val minutes = TimeUnit.SECONDS.toMinutes(seconds)
        val remainingSeconds = seconds - TimeUnit.MINUTES.toSeconds(minutes)
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, remainingSeconds)
    }
    private fun changePrecision(decrease: Boolean) {
        if (decrease) { if (precisionLevel > 0) precisionLevel-- }
        else { if (precisionLevel < 3) precisionLevel++ }
        val currentMillis = if (isStopwatchRunning) SystemClock.elapsedRealtime() - stopwatchStartTime + timeWhenStopwatchStopped else timeWhenStopwatchStopped
        tvStopwatch.text = formatTime(currentMillis)
    }
    private fun formatTime(millis: Long): String {
        val hours = TimeUnit.MILLISECONDS.toHours(millis); val minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60; val seconds = TimeUnit.MILLISECONDS.toSeconds(millis) % 60
        var formatString = "%02d:%02d"; val args = mutableListOf<Long>()
        if (hours > 0) { formatString = "%02d:$formatString"; args.add(hours) }; args.add(minutes); args.add(seconds)
        when (precisionLevel) { 0 -> {}; 1 -> { formatString += ".%d"; args.add((millis % 1000) / 100) }; 2 -> { formatString += ".%02d"; args.add((millis % 1000) / 10) }; else -> { formatString += ".%03d"; args.add(millis % 1000) } }
        return String.format(Locale.getDefault(), formatString, *args.toTypedArray())
    }
    private fun addRepTimeToList(count: Int, lapTime: Long, totalTime: Long) {
        val rowLayout = LinearLayout(this); rowLayout.orientation = LinearLayout.HORIZONTAL; rowLayout.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); rowLayout.setPadding(dpToPx(8), dpToPx(4), dpToPx(8), dpToPx(4))
        val repNumTextView = TextView(this); repNumTextView.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f); repNumTextView.text = "$count"; repNumTextView.setTextColor(Color.WHITE); repNumTextView.textSize = 20f; repNumTextView.setTypeface(null, Typeface.BOLD); repNumTextView.gravity = Gravity.CENTER
        val lapTimeTextView = TextView(this); lapTimeTextView.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.5f); lapTimeTextView.text = formatTime(lapTime); lapTimeTextView.setTextColor(Color.WHITE); lapTimeTextView.textSize = 20f; lapTimeTextView.setTypeface(null, Typeface.BOLD); lapTimeTextView.gravity = Gravity.CENTER
        val totalTimeTextView = TextView(this); totalTimeTextView.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.5f); totalTimeTextView.text = formatTime(totalTime); totalTimeTextView.setTextColor(Color.WHITE); totalTimeTextView.textSize = 20f; totalTimeTextView.setTypeface(null, Typeface.BOLD); totalTimeTextView.gravity = Gravity.CENTER
        rowLayout.addView(repNumTextView); rowLayout.addView(lapTimeTextView); rowLayout.addView(totalTimeTextView)
        llRepsContainer.addView(rowLayout, 0)
    }
    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    override fun onBackPressed() {
        AlertDialog.Builder(this)
            .setTitle("יציאה מאימון")
            .setMessage("האם אתה בטוח שברצונך לצאת? התרגיל הנוכחי לא יישמר.")
            .setPositiveButton("כן, צא") { _, _ ->
                stopAllTimers()
                setResult(Activity.RESULT_CANCELED)
                super.onBackPressed()
            }
            .setNegativeButton("לא, המשך בתרגיל", null)
            .show()
    }
} // --- סוף הקלאס ---