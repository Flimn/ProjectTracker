package com.example.projecttracker

import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import com.example.projecttracker.databinding.ActivityAddEditProjectBinding
import java.time.LocalDate

class AddEditProjectActivity : AppCompatActivity() {
    private lateinit var b: ActivityAddEditProjectBinding
    private var existing: Project? = null
    private var dueDate: LocalDate? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityAddEditProjectBinding.inflate(layoutInflater)
        setContentView(b.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        existing = intent.getStringExtra(EXTRA_PROJECT_ID)?.let { SampleData.projectById(it) }
        title = if (existing == null) getString(R.string.add_project) else getString(R.string.edit_project)

        val advisers = listOf(getString(R.string.no_adviser)) + SampleData.adviserNames
        b.spAdviser.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, advisers)

        existing?.let {
            b.etTitle.setText(it.title)
            b.etCourse.setText(it.course)
            b.etDescription.setText(it.description)
            dueDate = it.dueDate
            b.btnDate.text = it.dueDate.format(DATE_FMT)
            b.spAdviser.setSelection(advisers.indexOf(it.adviser).coerceAtLeast(0))
        }

        b.btnDate.setOnClickListener {
            pickDate(dueDate) { pickedDate ->
                dueDate = pickedDate
                b.btnDate.text = pickedDate.format(DATE_FMT)
            }
        }
        b.btnCancel.setOnClickListener { finish() }
        b.btnSave.setOnClickListener { save(advisers) }
    }

    private fun save(advisers: List<String>) {
        b.tvError.text = ""
        val titleInput = b.etTitle.text.toString().trim()
        if (titleInput.length !in (3..60)) {
            b.etTitle.error = getString(R.string.error_title_length)
            return
        }
        val date = dueDate
        if (date == null) {
            b.tvError.text = getString(R.string.error_select_due_date)
            return
        }
        val old = existing
        val isDueDateChanged = (old == null) || (old.dueDate != date)
        if (isDueDateChanged && date.isBefore(LocalDate.now())) {
            b.tvError.text = getString(R.string.error_due_date_past)
            return
        }
        if (old != null) {
            // BR-03: project due date cannot move before an existing task's due date
            val conflicts = SampleData.tasksOf(old.id).filter { it.dueDate.isAfter(date) }
            if (conflicts.isNotEmpty()) {
                val conflictTitles = conflicts.joinToString { it.title }
                b.tvError.text = getString(R.string.error_due_date_task_conflict, conflictTitles)
                return
            }
        }
        val adviser = b.spAdviser.selectedItemPosition.let { index -> if (index == 0) null else advisers[index] }
        val project = Project(
            id = old?.id ?: SampleData.newId("p"),
            title = titleInput,
            course = b.etCourse.text.toString().trim(),
            description = b.etDescription.text.toString().trim(),
            dueDate = date,
            adviser = adviser,
            ownerName = old?.ownerName ?: SampleData.currentUserName,
        )
        SampleData.saveProject(project)
        finish()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
