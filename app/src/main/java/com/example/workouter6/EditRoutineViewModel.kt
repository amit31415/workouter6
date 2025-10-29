package com.example.workouter6 // ודא שזה שם החבילה שלך

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.workouter6.db.AppDatabase
import com.example.workouter6.db.DailyLogDao // שינינו ל-DAO הכללי
import com.example.workouter6.db.Routine
import com.example.workouter6.db.WorkoutPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ה-ViewModel של מסך עריכת השגרה.
 */
class EditRoutineViewModel(private val logDao: DailyLogDao) : ViewModel() {

    // מושך את רשימת כל תוכניות האימון הקיימות
    val allWorkoutPlans: Flow<List<WorkoutPlan>> = logDao.getAllWorkoutPlans()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // מושך את השגרה הנוכחית (אם קיימת)
    val currentRoutine: Flow<List<Routine>> = logDao.getRoutineForUser()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    // פונקציה לשמירת השגרה החדשה (מקבלת Map של יום -> ID תוכנית)
    fun saveRoutine(routineMap: Map<Int, Int?>) {
        viewModelScope.launch {
            routineMap.forEach { (dayOfWeek, planId) ->
                val routineDay = Routine(dayOfWeek = dayOfWeek, assignedPlanId = planId)
                logDao.upsertRoutineDay(routineDay) // משתמש בפונקציה שהוספנו ל-DAO
            }
        }
    }
}

/**
 * "בית חרושת" עבור ה-ViewModel הזה.
 */
class EditRoutineViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EditRoutineViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            val db = AppDatabase.getDatabase(application)
            return EditRoutineViewModel(db.dailyLogDao()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}