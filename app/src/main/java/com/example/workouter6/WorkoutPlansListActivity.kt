package com.example.workouter6 // ודא שזה שם החבילה שלך

// --- ↓ ↓ ↓ הוספנו/עדכנו ייבואים ↓ ↓ ↓ ---
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox // <-- חדש
import android.widget.LinearLayout // <-- חדש
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.isVisible // <-- חדש
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
// import com.example.workouter6.R
import com.example.workouter6.db.WorkoutPlan
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch
// --- ↑ ↑ ↑ סוף ה-IMPORT-ים ↑ ↑ ↑ ---

class WorkoutPlansListActivity : AppCompatActivity() {

    // (הצהרת משתנים + ViewModel - ללא שינוי מהותי)
    private lateinit var recyclerView: RecyclerView
    private lateinit var fabAddPlan: FloatingActionButton
    private lateinit var adapter: WorkoutPlanAdapter
    private val viewModel: WorkoutPlansListViewModel by viewModels {
        WorkoutPlansListViewModelFactory(application)
    }

    // --- ↓ ↓ ↓ משתנים חדשים לניהול מצב בחירה ↓ ↓ ↓ ---
    private var isSelectionModeActive = false
    private val selectedPlanIds = mutableSetOf<Int>() // סט לשמירת ה-ID שנבחרו
    private lateinit var selectionActionsLayout: LinearLayout // סרגל הפעולות התחתון
    private lateinit var toolbar: Toolbar // הפכנו לגלובלי כדי לשנות כותרת
    // --- ↑ ↑ ↑ סוף המשתנים החדשים ↑ ↑ ↑ ---


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_workout_plans_list)

        toolbar = findViewById(R.id.toolbarWorkoutPlansList) // חיבור ה-Toolbar
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        recyclerView = findViewById(R.id.rvWorkoutPlans)
        fabAddPlan = findViewById(R.id.fabAddPlan)
        selectionActionsLayout = findViewById(R.id.llSelectionActions) // חיבור סרגל הפעולות

        // --- הגדרת המתאם עם הלוגיקה החדשה ---
        adapter = WorkoutPlanAdapter(
            onItemClicked = { plan, position ->
                if (isSelectionModeActive) {
                    // במצב בחירה: לחיצה רגילה מסמנת/מבטלת סימון
                    toggleSelection(position)
                } else {
                    // במצב רגיל: לחיצה רגילה פותחת לעריכה
                    openEditPlanScreen(plan)
                }
            },
            onItemLongClicked = { plan, position ->
                // לחיצה ארוכה תמיד מתחילה מצב בחירה ומסמנת את הפריט
                if (!isSelectionModeActive) {
                    enterSelectionMode()
                }
                toggleSelection(position)
                true // טיפלנו בלחיצה
            }
        )
        recyclerView.adapter = adapter
        recyclerView.layoutManager = LinearLayoutManager(this)
        // ------------------------------------

        fabAddPlan.setOnClickListener {
            // (ללא שינוי - פתיחת מסך יצירה)
            val intent = Intent(this, EditWorkoutPlanActivity::class.java); startActivity(intent)
        }

        // האזנה לרשימת התוכניות (ללא שינוי מהותי)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.allWorkoutPlans.collect { plans ->
                    Log.d("WorkoutPlansList", "נמצאו ${plans.size} תוכניות אימון.")
                    adapter.submitList(plans)
                    // אם הרשימה התרוקנה, צא ממצב בחירה
                    if (plans.isEmpty() && isSelectionModeActive) {
                        exitSelectionMode()
                    }
                }
            }
        }

        // --- חיבור הכפתורים בסרגל הפעולות התחתון ---
        setupSelectionActionButtons()

    } // --- סוף onCreate ---

    // --- ↓ ↓ ↓ פונקציות חדשות לניהול מצב בחירה ↓ ↓ ↓ ---

    private fun enterSelectionMode() {
        isSelectionModeActive = true
        selectionActionsLayout.isVisible = true // הצג סרגל תחתון
        fabAddPlan.isVisible = false // הסתר כפתור "+"
        adapter.setSelectionMode(true) // עדכן את המתאם
        updateToolbarTitle() // עדכן כותרת Toolbar
    }

    private fun exitSelectionMode() {
        isSelectionModeActive = false
        selectedPlanIds.clear() // נקה בחירות
        selectionActionsLayout.isVisible = false // הסתר סרגל תחתון
        fabAddPlan.isVisible = true // הצג כפתור "+"
        adapter.setSelectionMode(false) // עדכן את המתאם
        updateToolbarTitle() // עדכן כותרת Toolbar
    }

    private fun toggleSelection(position: Int) {
        val planId = adapter.getPlanIdAt(position) ?: return // קבל ID מהמתאם
        if (selectedPlanIds.contains(planId)) {
            selectedPlanIds.remove(planId) // בטל סימון
        } else {
            selectedPlanIds.add(planId) // סמן
        }
        adapter.setSelectedIds(selectedPlanIds) // עדכן את המתאם
        updateToolbarTitle() // עדכן כותרת Toolbar
    }

    private fun updateToolbarTitle() {
        if (isSelectionModeActive) {
            supportActionBar?.title = "${selectedPlanIds.size} נבחרו" // הצג כמה נבחרו
            supportActionBar?.setDisplayHomeAsUpEnabled(false) // הסתר חץ אחורה זמנית
        } else {
            supportActionBar?.title = "תוכניות האימון שלי" // חזור לכותרת רגילה
            supportActionBar?.setDisplayHomeAsUpEnabled(true) // החזר חץ אחורה
        }
    }

    private fun setupSelectionActionButtons() {
        findViewById<Button>(R.id.btnCancelSelection).setOnClickListener { exitSelectionMode() }
        findViewById<Button>(R.id.btnSelectAll).setOnClickListener { selectAll() }
        findViewById<Button>(R.id.btnDeselectAll).setOnClickListener { deselectAll() }
        findViewById<Button>(R.id.btnDeleteSelected).setOnClickListener { deleteSelected() }
    }

    private fun selectAll() {
        val allIds = adapter.getAllPlanIds()
        selectedPlanIds.clear()
        selectedPlanIds.addAll(allIds)
        adapter.setSelectedIds(selectedPlanIds)
        updateToolbarTitle()
    }

    private fun deselectAll() {
        selectedPlanIds.clear()
        adapter.setSelectedIds(selectedPlanIds)
        updateToolbarTitle()
    }

    private fun deleteSelected() {
        if (selectedPlanIds.isEmpty()) {
            Toast.makeText(this, "לא נבחרו תוכניות למחיקה", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("מחיקת תוכניות (${selectedPlanIds.size})")
            .setMessage("האם אתה בטוח שברצונך למחוק את התוכניות שנבחרו?")
            .setPositiveButton("כן, מחק") { _, _ ->
                viewModel.deleteSelectedPlans(selectedPlanIds.toList()) // קורא ל-ViewModel
                Toast.makeText(this, "${selectedPlanIds.size} תוכניות נמחקו", Toast.LENGTH_SHORT).show()
                exitSelectionMode() // יוצא ממצב בחירה
            }
            .setNegativeButton("לא, בטל", null)
            .show()
    }
    // --- ↑ ↑ ↑ סוף פונקציות מצב בחירה ↑ ↑ ↑ ---


    // טיפול בחץ אחורה (במצב בחירה, הוא יבטל את הבחירה)
    override fun onBackPressed() {
        if (isSelectionModeActive) {
            exitSelectionMode()
        } else {
            super.onBackPressed()
        }
    }

    // טיפול בחץ אחורה בסרגל העליון
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                if (isSelectionModeActive) { // אם במצב בחירה, בטל
                    exitSelectionMode()
                } else { // אם במצב רגיל, חזור אחורה
                    finish()
                }
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // (פונקציית openEditPlanScreen נשארת זהה)
    private fun openEditPlanScreen(plan: WorkoutPlan) { /* ... */
        val intent = Intent(this, EditWorkoutPlanActivity::class.java)
        intent.putExtra("PLAN_ID_TO_EDIT", plan.planId)
        // Toast.makeText(this, "בקרוב: עריכת ${plan.name}", Toast.LENGTH_SHORT).show()
        startActivity(intent) // אפשר להפעיל עכשיו
    }

} // --- סוף הקלאס WorkoutPlansListActivity ---


// --- ↓ ↓ ↓ המתאם (Adapter) המשודרג ↓ ↓ ↓ ---
class WorkoutPlanAdapter(
    private val onItemClicked: (plan: WorkoutPlan, position: Int) -> Unit, // מקבל גם מיקום
    private val onItemLongClicked: (plan: WorkoutPlan, position: Int) -> Boolean // מקבל גם מיקום
) : RecyclerView.Adapter<WorkoutPlanAdapter.WorkoutPlanViewHolder>() {

    private var plans: List<WorkoutPlan> = emptyList()
    // --- ↓ ↓ ↓ משתנים חדשים למצב בחירה ↓ ↓ ↓ ---
    private var isSelectionMode = false
    private var selectedIds = mutableSetOf<Int>()
    // --- ↑ ↑ ↑ סוף המשתנים החדשים ↑ ↑ ↑ ---

    // פונקציות חדשות לעדכון מצב הבחירה וה-ID שנבחרו מה-Activity
    fun setSelectionMode(enabled: Boolean) {
        isSelectionMode = enabled
        if (!enabled) selectedIds.clear() // נקה בחירות ביציאה מהמצב
        notifyDataSetChanged() // רענן את כל הרשימה כדי להציג/להסתיר CheckBox
    }
    fun setSelectedIds(ids: Set<Int>) {
        selectedIds = ids.toMutableSet()
        notifyDataSetChanged() // רענן כדי לעדכן סימונים
    }
    // פונקציות עזר לקבלת נתונים מה-Activity
    fun getPlanIdAt(position: Int): Int? = plans.getOrNull(position)?.planId
    fun getAllPlanIds(): List<Int> = plans.map { it.planId }


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkoutPlanViewHolder {
        // --- משתמשים בעיצוב השורה החדש שיצרנו ---
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.workout_plan_list_item, parent, false) // <-- שימוש ב-XML החדש
        return WorkoutPlanViewHolder(view)
    }

    override fun onBindViewHolder(holder: WorkoutPlanViewHolder, position: Int) {
        val currentPlan = plans[position]
        // --- מעבירים את הנתונים ואת מצב הבחירה ל-ViewHolder ---
        holder.bind(currentPlan, isSelectionMode, selectedIds.contains(currentPlan.planId))

        // --- מאזינים ללחיצות ---
        holder.itemView.setOnClickListener {
            onItemClicked(currentPlan, position)
        }
        holder.itemView.setOnLongClickListener {
            onItemLongClicked(currentPlan, position)
            // מחזירים true כי אנחנו רוצים שהלחיצה הארוכה תטופל כאן
            // (ותשמש גם להפעלת התפריט ב-Activity דרך ה-lambda)
            true
        }
    }

    override fun getItemCount() = plans.size

    fun submitList(newPlans: List<WorkoutPlan>) {
        plans = newPlans
        notifyDataSetChanged()
    }

    // --- ה-ViewHolder המעודכן ---
    class WorkoutPlanViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // --- חיבור לרכיבים מה-XML החדש ---
        private val checkBox: CheckBox = itemView.findViewById(R.id.checkboxPlan)
        private val textView: TextView = itemView.findViewById(R.id.tvPlanNameItem)

        // פונקציה שמקבלת את מצב הבחירה ומעדכנת את התצוגה
        fun bind(plan: WorkoutPlan, isSelectionMode: Boolean, isSelected: Boolean) {
            textView.text = plan.name
            textView.textSize = 20f

            // הצג/הסתר CheckBox בהתאם למצב
            checkBox.isVisible = isSelectionMode
            if (isSelectionMode) {
                // עדכן את מצב ה-CheckBox (מסומן/לא מסומן)
                checkBox.isChecked = isSelected
                // מונע מה-CheckBox "לגנוב" את הלחיצה מה-itemView
                checkBox.isClickable = false
                checkBox.isFocusable = false
            }
        }
    }
}
// --- ↑ ↑ ↑ סוף המתאם המשודרג ↑ ↑ ↑ ---