package com.example.workouter6

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.workouter6.db.AppDatabase
import com.example.workouter6.db.DailyLogDao
import com.example.workouter6.db.PlanExercise
import com.example.workouter6.db.WorkoutPlan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel עבור מסך סיכום/אישור האימון.
 * הוא מקבל planId וטוען את פרטי התוכנית ואת רשימת התרגילים שלה.
 */
class WorkoutConfirmationViewModel(
    private val dao: DailyLogDao,
    private val planId: Int
) : ViewModel() {

    // StateFlow להחזיק את פרטי התוכנית (שם וכו')
    private val _plan = MutableStateFlow<WorkoutPlan?>(null)
    val plan: StateFlow<WorkoutPlan?> = _plan.asStateFlow()

    // StateFlow להחזיק את רשימת התרגילים
    private val _exercises = MutableStateFlow<List<PlanExercise>>(emptyList())
    val exercises: StateFlow<List<PlanExercise>> = _exercises.asStateFlow()

    init {
        // בטעינת ה-ViewModel, הפעל קורוטינה כדי למשוך את הנתונים מה-DB
        loadWorkoutData()
    }

    private fun loadWorkoutData() {
        viewModelScope.launch {
            // טען את שני הנתונים במקביל (או אחד אחרי השני, זה מספיק מהיר)
            _plan.value = dao.getWorkoutPlanById(planId)
            _exercises.value = dao.getExercisesForPlan(planId)
        }
    }
}

/**
 * Factory שמאפשר לנו להעביר גם את ה-Application וגם את ה-PLAN_ID
 * אל תוך ה-ViewModel בזמן היצירה שלו.
 */
class WorkoutConfirmationViewModelFactory(
    private val application: Application,
    private val planId: Int
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkoutConfirmationViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            val dao = AppDatabase.getDatabase(application).dailyLogDao()
            return WorkoutConfirmationViewModel(dao, planId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}