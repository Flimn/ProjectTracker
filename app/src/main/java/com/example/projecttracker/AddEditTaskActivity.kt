package com.example.projecttracker

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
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
        title = if (existing == null) "Add Task" else "Edit Task"
        b.tvProject.text = "Project: ${project.title}"

        // BR-06: allowed status transitions only
        statusOptions = when (existing?.status) {
            null -> listOf(TaskStatus.NOT_STARTED)
            TaskStatus.NOT_STARTED -> listOf(TaskStatus.NOT_STARTED, TaskStatus.IN_PROGRESS)
            TaskStatus.IN_PROGRESS -> listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED)
            TaskStatus.COMPLETED -> listOf(TaskStatus.COMPLETED, TaskStatus.IN_PROGRESS)
        }
        b.spStatus.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, statusOptions.map { it.label })

        existing?.let {
            b.etTitle.setText(it.title)
            b.etDescription.setText(it.description)
            dueDate = it.dueDate
            b.btnDate.text = it.dueDate.format(DATE_FMT)
            when (it.priority) {
                Priority.LOW -> b.rbLow.isChecked = true
                Priority.MEDIUM -> b.rbMedium.isChecked = true
                Priority.HIGH -> b.rbHigh.isChecked = true
            }
        }

        b.btnDate.setOnClickListener {
            pickDate(dueDate) { dueDate = it; b.btnDate.text = it.format(DATE_FMT) }
        }
        b.btnCancel.setOnClickListener { finish() }
        b.btnSave.setOnClickListener { save() }
    }

    private fun save() {
        b.tvError.text = ""
        val title = b.etTitle.text.toString().trim()
        if (title.length !in 3..60) { b.etTitle.error = "Title must be 3–60 characters"; return }
        val date = dueDate
        if (date == null) { b.tvError.text = "Please select a due date."; return }
        val old = existing
        if ((old == null || old.dueDate != date) && date.isBefore(LocalDate.now())) {
            b.tvError.text = "Due date cannot be earlier than today."; return
        }
        if (date.isAfter(project.dueDate)) {
            b.tvError.text = "Task due date cannot be later than the project due date (${project.dueDate.format(DATE_FMT)})."; return
        }
        val duplicate = SampleData.tasksOf(project.id).any { it.id != old?.id && it.title.equals(title, ignoreCase = true) }
        if (duplicate) { b.tvError.text = "A task with this title already exists in this project."; return }

        val status = statusOptions[b.spStatus.selectedItemPosition]
        val priority = when {
            b.rbLow.isChecked -> Priority.LOW
            b.rbHigh.isChecked -> Priority.HIGH
            else -> Priority.MEDIUM
        }
        val task = Task(
            id = old?.id ?: SampleData.newId("t"),
            projectId = project.id,
            title = title,
            description = b.etDescription.text.toString().trim(),
            dueDate = date,
            priority = priority,
            status = status,
            completedAt = if (status == TaskStatus.COMPLETED) (old?.completedAt ?: LocalDate.now()) else null
        )
        setResult(RESULT_OK, Intent().putExtra(EXTRA_TASK, task))
        finish() // returns to Project Details without leaving this form in the back stack
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
