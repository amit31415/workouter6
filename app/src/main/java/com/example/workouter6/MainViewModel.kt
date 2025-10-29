package com.example.workouter6 // ודא שזה שם החבילה שלך

// --- ↓ ↓ ↓ הוספנו ייבואים ↓ ↓ ↓ ---
import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.workouter6.db.AppDatabase
import com.example.workouter6.db.DailyLog
import com.example.workouter6.db.DailyLogDao // שינינו ל-DAO הכללי
import com.example.workouter6.db.Routine // <-- הוספנו
import com.example.workouter6.db.WorkoutPlan // <-- הוספנו
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine // <-- הוספנו
import kotlinx.coroutines.flow.stateIn
// --- ↑ ↑ ↑ סוף הייבואים ↑ ↑ ↑ ---

/**
 * ה-ViewModel של המסך הראשי.
 * עכשיו הוא מחזיק גם את הלוגים וגם את השגרה.
 */
class MainViewModel(private val logDao: DailyLogDao) : ViewModel() {

    // רשימת כל הלוגים (כמו קודם)
    val allLogs: Flow<List<DailyLog>> = logDao.getAllLogs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // --- ↓ ↓ ↓ הוספנו את זה ↓ ↓ ↓ ---
    // רשימת השגרה השבועית
    val currentRoutine: Flow<List<Routine>> = logDao.getRoutineForUser()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // רשימת כל תוכניות האימון (נצטרך אותה כדי למצוא את השם של התוכנית להיום)
    val allWorkoutPlans: Flow<List<WorkoutPlan>> = logDao.getAllWorkoutPlans()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )
    // --- ↑ ↑ ↑ סוף התוספת ↑ ↑ ↑ ---
}

/**
 * בית החרושת נשאר זהה לקודם.
 */
class MainViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            val db = AppDatabase.getDatabase(application)
            return MainViewModel(db.dailyLogDao()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}