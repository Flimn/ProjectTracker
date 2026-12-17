package com.example.projecttracker

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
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
        val pageTitle = if (existing == null) getString(R.string.add_project) else getString(R.string.edit_project)
        title = pageTitle
        b.tvHeader.text = pageTitle

        val advisers = listOf(getString(R.string.no_adviser)) + SampleData.adviserNames
        b.spAdviser.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, advisers)

        val p = existing
        if (p != null) {
            b.etTitle.setText(p.title)
            b.etCourse.setText(p.course)
            b.etDescription.setText(p.description)
            dueDate = p.dueDate
            b.btnDate.text = p.dueDate.format(DATE_FMT)
            b.spAdviser.setSelection(advisers.indexOf(p.adviser).coerceAtLeast(0))
        } else {
            val defaultDate = LocalDate.now().plusDays(7)
            dueDate = defaultDate
            b.btnDate.text = defaultDate.format(DATE_FMT)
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
            val err = getString(R.string.error_title_length)
            b.etTitle.error = err
            b.tvError.text = err
            Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            return
        }
        val old = existing
        val isTitleSameAsExisting = (old != null) && old.title.trim().equals(titleInput, ignoreCase = true)

        if (!isTitleSameAsExisting) {
            val owner = old?.ownerName ?: SampleData.currentUserName
            val isDuplicate = SampleData.projects.any {
                it.ownerName.equals(owner, ignoreCase = true) &&
                        !it.id.equals(old?.id, ignoreCase = true) &&
                        it.title.trim().equals(titleInput, ignoreCase = true)
            }
            if (isDuplicate) {
                val err = getString(R.string.duplicate_project_title_error)
                b.etTitle.error = err
                b.tvError.text = err
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
                return
            }
        }
        val date = dueDate
        if (date == null) {
            val err = getString(R.string.error_select_due_date)
            b.etTitle.error = err
            b.tvError.text = err
            Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            return
        }
        val isDueDateChanged = (old == null) || (old.dueDate != date)
        if (isDueDateChanged && date.isBefore(LocalDate.now())) {
            val err = getString(R.string.error_due_date_past)
            b.tvError.text = err
            Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            return
        }
        if (old != null) {
            // BR-03: project due date cannot move before an existing task's due date
            val conflicts = SampleData.tasksOf(old.id).filter { it.dueDate.isAfter(date) }
            if (conflicts.isNotEmpty()) {
                val conflictTitles = conflicts.joinToString { it.title }
                val err = getString(R.string.error_due_date_task_conflict, conflictTitles)
                b.tvError.text = err
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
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
        SampleData.saveProject(project, this)
        Toast.makeText(this, "Project saved successfully", Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
