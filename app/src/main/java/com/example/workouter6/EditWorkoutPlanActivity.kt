package com.example.workouter6 // ודא שזה שם החבילה שלך

import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.ContextMenu
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.example.workouter6.db.AppDatabase
import com.example.workouter6.db.PlanExercise
import com.example.workouter6.db.WorkoutPlan
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EditWorkoutPlanActivity : AppCompatActivity() {

    private lateinit var etGlobalSets: EditText; private lateinit var etGlobalReps: EditText
    private lateinit var etGlobalWeight: EditText; private lateinit var etGlobalRestTime: EditText
    private lateinit var etGlobalLegitRestTime: EditText
    private lateinit var etPlanName: TextInputEditText
    private lateinit var llExercisesContainer: LinearLayout
    private lateinit var btnAddExercise: Button; private lateinit var btnSavePlan: Button
    private lateinit var btnGlobalMoveUp: ImageButton; private lateinit var btnGlobalMoveDown: ImageButton
    private val db by lazy { AppDatabase.getDatabase(this) }
    private var longClickedRowView: View? = null
    private var currentlyEditingRowView: View? = null
    private var planIdToEdit: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_workout_plan)

        val toolbar: Toolbar = findViewById(R.id.toolbarEditPlan)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        try {
            etGlobalSets = findViewById(R.id.etGlobalSets)
            etGlobalReps = findViewById(R.id.etGlobalReps)
            etGlobalWeight = findViewById(R.id.etGlobalWeight)
            etGlobalRestTime = findViewById(R.id.etGlobalRestTime)
            etGlobalLegitRestTime = findViewById(R.id.etGlobalLegitRestTime)
            etPlanName = findViewById(R.id.etPlanName); llExercisesContainer = findViewById(R.id.llExercisesContainer)
            btnAddExercise = findViewById(R.id.btnAddExercise); btnSavePlan = findViewById(R.id.btnSavePlan)
            btnGlobalMoveUp = findViewById(R.id.btnGlobalMoveUp); btnGlobalMoveDown = findViewById(R.id.btnGlobalMoveDown)
        } catch (e: Exception) {
            Log.e("EditWorkoutPlan", "Error finding views in onCreate", e)
            Toast.makeText(this, "שגיאה בטעינת העיצוב (XML)", Toast.LENGTH_LONG).show()
            finish(); return
        }

        planIdToEdit = intent.getIntExtra("PLAN_ID_TO_EDIT", -1)
        if (planIdToEdit != -1) {
            supportActionBar?.title = "עריכת תוכנית"; loadPlanData(planIdToEdit)
        } else {
            supportActionBar?.title = "יצירת תוכנית חדשה"
        }

        btnAddExercise.setOnClickListener { addExerciseRow(makeEditable = true) }
        btnSavePlan.setOnClickListener { savePlanToDatabase() }
        btnGlobalMoveUp.setOnClickListener { currentlyEditingRowView?.let { moveExerciseRow(it, true) } }
        btnGlobalMoveDown.setOnClickListener { currentlyEditingRowView?.let { moveExerciseRow(it, false) } }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { finish(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun loadPlanData(planId: Int) {
        lifecycleScope.launch {
            try {
                val plan = withContext(Dispatchers.IO) { db.dailyLogDao().getWorkoutPlanById(planId) }
                val exercises = withContext(Dispatchers.IO) { db.dailyLogDao().getExercisesForPlan(planId) }
                if (plan != null) {
                    etPlanName.setText(plan.name)
                    llExercisesContainer.removeAllViews()
                    if (exercises.isNotEmpty()) {
                        exercises.forEach { exercise -> addExerciseRow(makeEditable = false, exerciseData = exercise) }
                    } else {
                        addExerciseRow(makeEditable = true)
                    }
                } else {
                    Toast.makeText(this@EditWorkoutPlanActivity, "שגיאה: לא נמצאה תוכנית עם ID $planId", Toast.LENGTH_LONG).show()
                    finish()
                }
            } catch (e: Exception) {
                Log.e("EditWorkoutPlan", "Error loading plan data", e)
                Toast.makeText(this@EditWorkoutPlanActivity, "שגיאה בטעינת נתוני התוכנית", Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    private fun addExerciseRow(makeEditable: Boolean = false, exerciseData: PlanExercise? = null) {
        try {
            val inflater = getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
            val exerciseRowView = inflater.inflate(R.layout.exercise_row_item, llExercisesContainer, false)

            val etExerciseName = exerciseRowView.findViewById<EditText>(R.id.etExerciseName)
            val etSets = exerciseRowView.findViewById<EditText>(R.id.etSets)
            val etReps = exerciseRowView.findViewById<EditText>(R.id.etReps)
            val etWeight = exerciseRowView.findViewById<EditText>(R.id.etWeight)
            val etRestTime = exerciseRowView.findViewById<EditText>(R.id.etRestTime)
            val etLegitRestTime = exerciseRowView.findViewById<EditText>(R.id.etLegitRestTime)

            if (exerciseData != null) {
                etExerciseName.setText(exerciseData.exerciseName)
                etSets.setText(exerciseData.sets ?: "")
                etReps.setText(exerciseData.reps ?: "")
                etWeight.setText(exerciseData.weight ?: "")
                etRestTime.setText(exerciseData.restTimeSeconds?.toString() ?: "")
                etLegitRestTime.setText(exerciseData.legitimateRestTimeSeconds?.toString() ?: "")
            } else {
                val globalSets = etGlobalSets.text.toString(); val globalReps = etGlobalReps.text.toString()
                val globalWeight = etGlobalWeight.text.toString(); val globalRest = etGlobalRestTime.text.toString()
                val globalLegitRest = etGlobalLegitRestTime.text.toString()
                if (globalSets.isNotEmpty()) etSets.setText(globalSets)
                if (globalReps.isNotEmpty()) etReps.setText(globalReps)
                if (globalWeight.isNotEmpty()) etWeight.setText(globalWeight)
                if (globalRest.isNotEmpty()) etRestTime.setText(globalRest)
                if (globalLegitRest.isNotEmpty()) etLegitRestTime.setText(globalLegitRest)
            }

            val allEditTextsInRow = listOfNotNull(etExerciseName, etSets, etReps, etWeight, etRestTime, etLegitRestTime)
            allEditTextsInRow.forEach { editText -> setEditTextEditable(editText, makeEditable) }

            registerForContextMenu(exerciseRowView)
            exerciseRowView.setOnLongClickListener { view -> longClickedRowView = view; openContextMenu(view); true }

            llExercisesContainer.addView(exerciseRowView)
            if (makeEditable) { enterEditMode(exerciseRowView) }

        } catch (e: Exception) {
            Log.e("EditWorkoutPlan", "Error inflating or setting listeners for exercise row", e)
            Toast.makeText(this, "שגיאה ביצירת שורת תרגיל חדשה", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateContextMenu(menu: ContextMenu, v: View, menuInfo: ContextMenu.ContextMenuInfo?) {
        super.onCreateContextMenu(menu, v, menuInfo)
        menuInflater.inflate(R.menu.exercise_row_context_menu, menu)
        longClickedRowView = v
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        val targetRow = longClickedRowView ?: return super.onContextItemSelected(item)
        return when (item.itemId) {
            R.id.context_edit_exercise -> {
                enterEditMode(targetRow)
                true
            }
            R.id.context_delete_exercise -> {
                if (targetRow == currentlyEditingRowView) {
                    exitEditMode(targetRow)
                }
                AlertDialog.Builder(this).setTitle("מחיקת תרגיל").setMessage("האם אתה בטוח?")
                    .setPositiveButton("כן, מחק") { _, _ ->
                        (targetRow.parent as? LinearLayout)?.removeView(targetRow)
                        Toast.makeText(this, "התרגיל נמחק", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("לא, בטל", null).show()
                true
            }
            else -> super.onContextItemSelected(item)
        }
    }

    private fun enterEditMode(rowView: View) {
        currentlyEditingRowView?.let { oldRow ->
            if (oldRow != rowView) {
                exitEditMode(oldRow, hideKeyboard = false)
            }
        }
        currentlyEditingRowView = rowView
        val editTexts = findEditTextsInRow(rowView)
        editTexts.forEach { setEditTextEditable(it, true) }
        btnGlobalMoveUp.isVisible = true
        btnGlobalMoveDown.isVisible = true
        val firstEt = editTexts.firstOrNull { it.id == R.id.etExerciseName } ?: editTexts.firstOrNull()
        firstEt?.requestFocus()
        showKeyboard(firstEt)
    }

    private fun exitEditMode(rowView: View, hideKeyboard: Boolean = true) {
        findEditTextsInRow(rowView).forEach { setEditTextEditable(it, false) }
        btnGlobalMoveUp.isVisible = false
        btnGlobalMoveDown.isVisible = false
        if (currentlyEditingRowView == rowView) {
            currentlyEditingRowView = null
        }
        if (hideKeyboard) {
            hideKeyboard()
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        var view = currentFocus
        if (view == null) {
            view = View(this)
        }
        imm.hideSoftInputFromWindow(view.windowToken, 0)
    }

    private fun findEditTextsInRow(rowView: View): List<EditText> {
        val editTexts = mutableListOf<EditText>()
        if (rowView is ViewGroup) {
            rowView.children.forEach { child ->
                if (child is EditText) {
                    editTexts.add(child)
                }
            }
        }
        return editTexts
    }

    private fun setEditTextEditable(editText: EditText, editable: Boolean) {
        editText.isFocusable = editable
        editText.isFocusableInTouchMode = editable
        editText.isCursorVisible = editable
        editText.alpha = if (editable) 1.0f else 0.7f
    }

    private fun showKeyboard(view: View?) {
        view?.let {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(it, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    private fun moveExerciseRow(rowView: View, moveUp: Boolean) {
        val currentIndex = llExercisesContainer.indexOfChild(rowView)
        if (currentIndex < 0) return
        val targetIndex = if (moveUp) currentIndex - 1 else currentIndex + 1
        if (targetIndex >= 0 && targetIndex < llExercisesContainer.childCount) {
            llExercisesContainer.removeViewAt(currentIndex)
            llExercisesContainer.addView(rowView, targetIndex)
        }
    }

    private fun savePlanToDatabase() {
        currentlyEditingRowView?.let { exitEditMode(it) }
        val planName = etPlanName.text.toString().trim()
        if (planName.isEmpty()) { Toast.makeText(this, "אנא הזן שם לתוכנית האימון", Toast.LENGTH_SHORT).show(); return }

        val planToSave = WorkoutPlan(planId = if (planIdToEdit != -1) planIdToEdit else 0, name = planName)

        var isMissingRequiredFields = false
        var isLegitTimeInvalid = false
        val exercisesToSave = mutableListOf<PlanExercise>()

        try {
            for (i in 0 until llExercisesContainer.childCount) {
                val rowView = llExercisesContainer.getChildAt(i)
                val etExerciseName = rowView.findViewById<EditText>(R.id.etExerciseName)
                val etRestTime = rowView.findViewById<EditText>(R.id.etRestTime)
                val etLegitRestTime = rowView.findViewById<EditText>(R.id.etLegitRestTime)

                val exerciseName = etExerciseName?.text?.toString()?.trim() ?: ""
                val restTimeStr = etRestTime?.text?.toString()?.trim()
                val legitRestTimeStr = etLegitRestTime?.text?.toString()?.trim()

                if (exerciseName.isNotEmpty()) {
                    val restTime = restTimeStr?.toIntOrNull()
                    val legitRestTime = legitRestTimeStr?.toIntOrNull()

                    if (restTime == null || restTime <= 0) {
                        etRestTime.error = "חובה"
                        isMissingRequiredFields = true
                    }
                    if (legitRestTime != null && restTime != null && legitRestTime < restTime) {
                        etLegitRestTime.error = "גדול/שווה למנוחה"
                        isLegitTimeInvalid = true
                    }

                    val etSets = rowView.findViewById<EditText>(R.id.etSets); val etReps = rowView.findViewById<EditText>(R.id.etReps); val etWeight = rowView.findViewById<EditText>(R.id.etWeight)
                    val sets = etSets?.text?.toString()?.trim(); val reps = etReps?.text?.toString()?.trim(); val weight = etWeight?.text?.toString()?.trim()

                    val exercise = PlanExercise(
                        ownerPlanId = 0, exerciseName = exerciseName,
                        sets = sets?.ifEmpty { null }, reps = reps?.ifEmpty { null }, weight = weight?.ifEmpty { null },
                        restTimeSeconds = restTime,
                        legitimateRestTimeSeconds = legitRestTime
                    )
                    exercisesToSave.add(exercise)
                }
            }
        } catch (e: Exception) { Log.e("EditWorkoutPlan", "Error reading exercise rows during validation", e); return }

        if (isMissingRequiredFields) {
            Toast.makeText(this, "חובה להזין זמן מנוחה (רצוי) לכל תרגיל", Toast.LENGTH_LONG).show()
            return
        }
        if (isLegitTimeInvalid) {
            Toast.makeText(this, "זמן מנוחה לגיטימי חייב להיות גדול או שווה לזמן המנוחה הרצוי", Toast.LENGTH_LONG).show()
            return
        }
        if (exercisesToSave.isEmpty()) {
            Toast.makeText(this, "חובה להוסיף לפחות תרגיל אחד", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.Main).launch {
            var savedPlanId: Int = -1; var planInsertSuccess = false
            try { withContext(Dispatchers.IO) { savedPlanId = db.dailyLogDao().insertWorkoutPlan(planToSave).toInt(); if (planIdToEdit == -1 && savedPlanId != -1) { planIdToEdit = savedPlanId }; planInsertSuccess = savedPlanId != -1 || planIdToEdit != -1 } }
            catch (e: Exception) { Log.e("EditWorkoutPlan", "Error saving plan name", e); Toast.makeText(this@EditWorkoutPlanActivity, "שגיאה בשמירת שם התוכנית", Toast.LENGTH_SHORT).show(); return@launch }
            val currentPlanId = if (planIdToEdit != -1) planIdToEdit else savedPlanId
            if (currentPlanId == -1) { Toast.makeText(this@EditWorkoutPlanActivity, "שגיאה בקבלת ID התוכנית", Toast.LENGTH_SHORT).show(); return@launch }

            val finalExercisesToSave = exercisesToSave.map { it.copy(ownerPlanId = currentPlanId) }

            if (planIdToEdit != -1) { try { withContext(Dispatchers.IO) { db.dailyLogDao().deleteExercisesForPlan(planIdToEdit) } } catch (e: Exception) { Log.e("EditWorkoutPlan", "Error deleting old exercises", e); Toast.makeText(this@EditWorkoutPlanActivity, "שגיאה במחיקת תרגילים ישנים", Toast.LENGTH_SHORT).show(); return@launch } }

            try { withContext(Dispatchers.IO) { db.dailyLogDao().insertAllExercises(finalExercisesToSave) } }
            catch (e: Exception) { Log.e("EditWorkoutPlan", "Error saving exercises", e); Toast.makeText(this@EditWorkoutPlanActivity, "שגיאה בשמירת התרגילים", Toast.LENGTH_SHORT).show(); return@launch }

            Toast.makeText(this@EditWorkoutPlanActivity, "תוכנית '$planName' נשמרה!", Toast.LENGTH_LONG).show()
            finish()
        }
    }
}