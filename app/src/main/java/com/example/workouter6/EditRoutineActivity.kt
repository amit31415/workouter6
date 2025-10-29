package com.example.workouter6 // Make sure this matches your package name

// --- Imports ---
import android.os.Bundle
import android.util.Log
import android.view.MenuItem // <-- Added import
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar // <-- Added import
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.workouter6.db.Routine // <-- Added import
import com.example.workouter6.db.WorkoutPlan
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
// --- End Imports ---

class EditRoutineActivity : AppCompatActivity() {

    private val viewModel: EditRoutineViewModel by viewModels {
        EditRoutineViewModelFactory(application)
    }

    private var workoutPlanList: List<WorkoutPlan> = emptyList()
    private val currentRoutineSelections = mutableMapOf<Int, Int?>()
    private lateinit var spinnerToDayMap: Map<Int, Int>
    private lateinit var planNamesForSpinner: List<String> // <-- Moved this higher

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_routine)

        // --- Toolbar Setup ---
        val toolbar: Toolbar = findViewById(R.id.toolbarEditRoutine) // <-- Find toolbar
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true) // Show back arrow
        supportActionBar?.title = "עריכת שגרה" // Set title
        // --- End Toolbar Setup ---


        val btnSaveRoutine: Button = findViewById(R.id.btnSaveRoutine)

        initializeSpinnerMap()
        observeViewModelData()

        btnSaveRoutine.setOnClickListener {
            Log.d("EditRoutineActivity", "Saving routine: $currentRoutineSelections")
            viewModel.saveRoutine(currentRoutineSelections)
            Toast.makeText(this, "השגרה נשמרה!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    // Handle back arrow press in toolbar
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish() // Close the activity
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }


    private fun initializeSpinnerMap() {
        spinnerToDayMap = mapOf(
            R.id.spinnerSunday to Calendar.SUNDAY,
            R.id.spinnerMonday to Calendar.MONDAY,
            R.id.spinnerTuesday to Calendar.TUESDAY,
            R.id.spinnerWednesday to Calendar.WEDNESDAY,
            R.id.spinnerThursday to Calendar.THURSDAY,
            R.id.spinnerFriday to Calendar.FRIDAY,
            R.id.spinnerSaturday to Calendar.SATURDAY
        )
    }

    private fun observeViewModelData() {
        lifecycleScope.launch {
            // Collect plans first and set up spinners
            viewModel.allWorkoutPlans.collect { plans ->
                workoutPlanList = plans
                Log.d("EditRoutineActivity", "Loaded ${workoutPlanList.size} workout plans.")
                // Prepare the list *including* "Rest Day"
                val names = mutableListOf("--- יום מנוחה ---")
                names.addAll(workoutPlanList.map { it.name })
                planNamesForSpinner = names // Store it for use in setupSpinners

                // Setup or update spinners now that we have the plan list
                setupSpinners()

                // Now collect the current routine to set initial selections
                // Using .first() here might be problematic if routine loads slower than plans
                // Let's collect it properly
                lifecycleScope.launch { // Launch a nested coroutine for the routine
                    repeatOnLifecycle(Lifecycle.State.STARTED){
                        viewModel.currentRoutine.collect { savedRoutineList ->
                            Log.d( "EditRoutineActivity", "Current routine updated with ${savedRoutineList.size} entries.")
                            updateSpinnersFromSavedRoutine(savedRoutineList)
                        }
                    }
                }
            }
        }
    }


    private fun setupSpinners() {
        // Use the prepared list 'planNamesForSpinner'
        if (!::planNamesForSpinner.isInitialized || planNamesForSpinner.isEmpty()) {
            Log.e("EditRoutineActivity", "Plan names list is not ready for spinners.")
            // Add "Rest Day" even if empty, so adapter doesn't crash
            planNamesForSpinner = listOf("--- יום מנוחה ---")
        }

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, planNamesForSpinner)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        spinnerToDayMap.keys.forEach { spinnerId ->
            try {
                val spinner = findViewById<Spinner>(spinnerId)
                spinner.adapter = adapter // Set the adapter

                // Set listener *after* setting adapter
                spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                        val dayOfWeek = spinnerToDayMap[spinnerId] ?: return
                        // Position 0 is "Rest Day" -> null planId
                        val selectedPlanId: Int? = if (position == 0) null else workoutPlanList.getOrNull(position - 1)?.planId

                        // Only update if the selection actually changed from what's stored
                        if (currentRoutineSelections[dayOfWeek] != selectedPlanId) {
                            currentRoutineSelections[dayOfWeek] = selectedPlanId
                            Log.d("EditRoutineActivity", "User selected Day $dayOfWeek -> Plan ID: $selectedPlanId")
                        }
                    }
                    override fun onNothingSelected(parent: AdapterView<*>?) {}
                }
            } catch (e: Exception) {
                Log.e("EditRoutineActivity", "Error setting up spinner with ID $spinnerId", e)
            }
        }
        Log.d("EditRoutineActivity", "Spinners setup complete.")
    }

    private fun updateSpinnersFromSavedRoutine(savedRoutineList: List<Routine>) {
        if (workoutPlanList.isEmpty() && savedRoutineList.any { it.assignedPlanId != null }) {
            Log.w("EditRoutineActivity", "Trying to update spinners from routine, but workout plan list is empty!")
            // Maybe wait or trigger reloading plans? For now, just set to Rest Day.
        }

        spinnerToDayMap.forEach { (spinnerId, dayOfWeek) ->
            try {
                val spinner = findViewById<Spinner>(spinnerId)
                val savedRoutineForDay = savedRoutineList.find { it.dayOfWeek == dayOfWeek }
                val savedPlanId = savedRoutineForDay?.assignedPlanId

                // Find the position in the *spinner's adapter list* (planNamesForSpinner)
                val position = if (savedPlanId == null) {
                    0 // Position 0 is "Rest Day"
                } else {
                    // Find index in workoutPlanList, then add 1 because "Rest Day" is at index 0
                    val planIndex = workoutPlanList.indexOfFirst { it.planId == savedPlanId }
                    if (planIndex != -1) planIndex + 1 else 0 // If plan not found (deleted?), default to Rest Day
                }

                // Check if spinner adapter is ready and position is valid
                if (spinner.adapter != null && position >= 0 && position < spinner.adapter.count) {
                    // Avoid triggering onItemSelected if the selection hasn't changed
                    if (spinner.selectedItemPosition != position) {
                        spinner.setSelection(position, false) // false = don't animate or trigger listener
                        Log.d("EditRoutineActivity", "Set Day $dayOfWeek spinner to position $position (Plan ID: $savedPlanId)")
                    }
                    // Update the temporary selections map regardless
                    currentRoutineSelections[dayOfWeek] = savedPlanId
                } else {
                    Log.w("EditRoutineActivity", "Could not set spinner selection for Day $dayOfWeek. Position: $position, Adapter count: ${spinner.adapter?.count}")
                    if (spinner.adapter != null && spinner.adapter.count > 0) {
                        spinner.setSelection(0, false) // Default to Rest Day if something went wrong
                    }
                    currentRoutineSelections[dayOfWeek] = null // Ensure map reflects Rest Day
                }

            } catch (e: Exception) {
                Log.e("EditRoutineActivity", "Error updating spinner with ID $spinnerId from saved routine", e)
            }
        }
    }
}