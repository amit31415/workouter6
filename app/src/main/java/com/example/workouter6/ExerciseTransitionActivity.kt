package com.example.workouter6 // ודא שזה שם החבילה שלך

import android.app.Activity
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

// --- ↓ ↓ ↓ התיקון הקריטי כאן - הסרנו את ההערה ↓ ↓ ↓ ---
import com.example.workouter6.R
// --- ↑ ↑ ↑ סוף התיקון ↑ ↑ ↑ ---

class ExerciseTransitionActivity : AppCompatActivity() {

    private lateinit var tvNextExerciseName: TextView
    private lateinit var tvCountdown: TextView
    private var countdownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // עכשיו, כשה-XML תקין וה-Import תקין, זה יעבוד.
        try {
            setContentView(R.layout.activity_exercise_transition)
        } catch (e: Exception) {
            Toast.makeText(this, "שגיאה בטעינת עיצוב מסך המעבר: ${e.message}", Toast.LENGTH_LONG).show()
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }

        try {
            tvNextExerciseName = findViewById(R.id.tvNextExerciseName)
            tvCountdown = findViewById(R.id.tvCountdown)
        } catch (e: Exception) {
            Toast.makeText(this, "שגיאה בחיבור רכיבי מסך המעבר", Toast.LENGTH_LONG).show()
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }

        val nextExerciseName = intent.getStringExtra("NEXT_EXERCISE_NAME") ?: "התרגיל הבא"
        tvNextExerciseName.text = nextExerciseName

        startCountdown(3000) // 3 שניות
    }

    private fun startCountdown(durationMillis: Long) {
        countdownTimer?.cancel()
        countdownTimer = object : CountDownTimer(durationMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                if (::tvCountdown.isInitialized) {
                    tvCountdown.text = "${(millisUntilFinished / 1000) + 1}"
                }
            }
            override fun onFinish() {
                setResult(Activity.RESULT_OK)
                finish()
            }
        }.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        countdownTimer?.cancel() // מנקה את הטיימר
    }
}