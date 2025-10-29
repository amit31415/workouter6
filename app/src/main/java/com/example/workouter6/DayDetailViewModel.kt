package com.example.workouter6 // ודא שזה שם החבילה שלך

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.workouter6.db.AppDatabase
import com.example.workouter6.db.DailyLog
import com.example.workouter6.db.DailyLogDao // ודא שה-DAO מיובא
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

/**
 * ה-ViewModel של מסך פרטי היום.
 * מקבל DAO ותאריך (באלפיות שנייה).
 */
class DayDetailViewModel(
    private val logDao: DailyLogDao, // שימוש ב-DAO הראשי
    selectedDateMillis: Long // התאריך שהמשתמש בחר
) : ViewModel() {

    // מחשב את תחילת וסוף היום הנבחר
    private val calendar = Calendar.getInstance().apply {
        timeInMillis = selectedDateMillis
        // איפוס לשעת חצות (תחילת היום)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    private val startTime = calendar.timeInMillis
    // הוספת יום אחד וחיסור אלפית שנייה כדי לקבל את סוף היום
    private val endTime = calendar.apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis - 1

    // מושך את הלוגים רק עבור טווח הזמן הזה
    val logsForDay: Flow<List<DailyLog>> = logDao.getLogsForDateRange(startTime, endTime)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )
}

/**
 * Factory עבור ה-ViewModel, מקבל Application ו-selectedDateMillis.
 */
class DayDetailViewModelFactory(
    private val application: Application,
    private val selectedDateMillis: Long
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DayDetailViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            val dao = AppDatabase.getDatabase(application).dailyLogDao() // מקבל את ה-DAO מה-DB
            return DayDetailViewModel(dao, selectedDateMillis) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}