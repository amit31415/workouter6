package com.example.workouter6 // ודא שזה שם החבילה שלך

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.workouter6.db.AppDatabase
import com.example.workouter6.db.DailyLogDao
import com.example.workouter6.db.WorkoutPlan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WorkoutPlansListViewModel(private val logDao: DailyLogDao) : ViewModel() {

    val allWorkoutPlans: Flow<List<WorkoutPlan>> = logDao.getAllWorkoutPlans()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // פונקציה למחיקת תוכנית *בודדת* (נשאיר למקרה שנצטרך)
    fun deletePlan(plan: WorkoutPlan) {
        viewModelScope.launch(Dispatchers.IO) {
            logDao.deleteWorkoutPlanById(plan.planId)
        }
    }

    // --- ↓ ↓ ↓ פונקציה חדשה למחיקה מרובה ↓ ↓ ↓ ---
    /**
     * מוחקת רשימה של תוכניות אימון לפי ה-ID שלהן.
     * @param planIds רשימה של IDs למחיקה.
     */
    fun deleteSelectedPlans(planIds: List<Int>) {
        if (planIds.isEmpty()) return // אין מה למחוק
        viewModelScope.launch(Dispatchers.IO) {
            logDao.deleteWorkoutPlansByIds(planIds)
        }
    }
    // --- ↑ ↑ ↑ סוף הפונקציה החדשה ↑ ↑ ↑ ---
}

// Factory נשאר זהה
class WorkoutPlansListViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkoutPlansListViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            val db = AppDatabase.getDatabase(application)
            return WorkoutPlansListViewModel(db.dailyLogDao()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}