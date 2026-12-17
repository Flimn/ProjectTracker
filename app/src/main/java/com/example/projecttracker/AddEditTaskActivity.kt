package com.example.projecttracker

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.projecttracker.databinding.ActivityAddEditTaskBinding
import java.time.LocalDate

class AddEditTaskActivity : AppCompatActivity() {
    private lateinit var b: ActivityAddEditTaskBinding
    private lateinit var project: Project
    private var existing: Task? = null
    private var dueDate: LocalDate? = null
    private lateinit var statusOptions: List<TaskStatus>

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityAddEditTaskBinding.inflate(layoutInflater)
        setContentView(b.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        project = intent.getStringExtra(EXTRA_PROJECT_ID)?.let { SampleData.projectById(it) }
            ?: run { finish(); return }
        existing = intent.getSerializableExtra(EXTRA_TASK) as? Task
        title = if (existing == null) getString(R.string.add_task) else getString(R.string.edit_task)
        b.tvProject.text = getString(R.string.project_label, project.title)

        // BR-06: allowed status transitions only
        statusOptions = when (existing?.status) {
            null -> listOf(TaskStatus.NOT_STARTED)
            TaskStatus.NOT_STARTED -> listOf(TaskStatus.NOT_STARTED, TaskStatus.IN_PROGRESS)
            TaskStatus.IN_PROGRESS -> listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED)
            TaskStatus.COMPLETED -> listOf(TaskStatus.COMPLETED, TaskStatus.IN_PROGRESS)
        }
        b.spStatus.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, statusOptions.map { it.label })

        val t = existing
        if (t != null) {
            b.etTitle.setText(t.title)
            b.etDescription.setText(t.description)
            dueDate = t.dueDate
            b.btnDate.text = t.dueDate.format(DATE_FMT)
            when (t.priority) {
                Priority.LOW -> b.rbLow.isChecked = true
                Priority.MEDIUM -> b.rbMedium.isChecked = true
                Priority.HIGH -> b.rbHigh.isChecked = true
            }
        } else {
            val defaultDate = if (LocalDate.now().isAfter(project.dueDate)) project.dueDate
            else LocalDate.now().plusDays(1).let { if (it.isAfter(project.dueDate)) project.dueDate else it }
            dueDate = defaultDate
            b.btnDate.text = defaultDate.format(DATE_FMT)
        }

        b.btnDate.setOnClickListener {
            pickDate(dueDate) { picked ->
                dueDate = picked
                b.btnDate.text = picked.format(DATE_FMT)
            }
        }
        b.btnCancel.setOnClickListener { finish() }
        b.btnSave.setOnClickListener { save() }
    }

    private fun save() {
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
            val isDuplicate = SampleData.tasksOf(project.id).any {
                !it.id.equals(old?.id, ignoreCase = true) &&
                        it.title.trim().equals(titleInput, ignoreCase = true)
            }
            if (isDuplicate) {
                val err = getString(R.string.duplicate_task_title_error)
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
        if (isDueDateChanged && date.isBefore(LocalDate.now()) && !project.dueDate.isBefore(LocalDate.now())) {
            val err = getString(R.string.error_due_date_past)
            b.tvError.text = err
            Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            return
        }
        val maxAllowedDate = if (project.dueDate.isBefore(LocalDate.now())) LocalDate.now() else project.dueDate
        if (date.isAfter(maxAllowedDate)) {
            val err = getString(R.string.task_due_date_max_error, project.dueDate.format(DATE_FMT))
            b.tvError.text = err
            Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            return
        }

        val status = statusOptions[b.spStatus.selectedItemPosition]
        val priority = when {
            b.rbLow.isChecked -> Priority.LOW
            b.rbHigh.isChecked -> Priority.HIGH
            else -> Priority.MEDIUM
        }
        val task = Task(
            id = old?.id ?: SampleData.newId("t"),
            projectId = project.id,
            title = titleInput,
            description = b.etDescription.text.toString().trim(),
            dueDate = date,
            priority = priority,
            status = status,
            completedAt = if (status == TaskStatus.COMPLETED) (old?.completedAt ?: LocalDate.now()) else null,
        )
        SampleData.saveTask(task, this)
        Toast.makeText(this, "Task saved successfully", Toast.LENGTH_SHORT).show()
        setResult(RESULT_OK, Intent().putExtra(EXTRA_TASK, task))
        finish()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
