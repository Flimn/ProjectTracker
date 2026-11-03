package com.example.projecttracker

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.projecttracker.databinding.ActivityProjectDetailsBinding

class ProjectDetailsActivity : AppCompatActivity() {
    private lateinit var b: ActivityProjectDetailsBinding
    private lateinit var projectId: String
    private lateinit var adapter: TaskAdapter
    private val readOnly get() = SampleData.isInstructor

    // Receives the saved Task back from AddEditTaskActivity (data passing + result)
    @Suppress("DEPRECATION")
    private val taskLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == RESULT_OK) {
            val t = r.data?.getSerializableExtra(EXTRA_TASK) as? Task ?: return@registerForActivityResult
            SampleData.saveTask(t)
            Toast.makeText(this, "Task saved", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityProjectDetailsBinding.inflate(layoutInflater)
        setContentView(b.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        projectId = intent.getStringExtra(EXTRA_PROJECT_ID) ?: run { finish(); return }

        adapter = TaskAdapter { t ->
            if (!readOnly) taskLauncher.launch(
                Intent(this, AddEditTaskActivity::class.java)
                    .putExtra(EXTRA_PROJECT_ID, projectId)
                    .putExtra(EXTRA_TASK, t)
            )
        }
        b.rvTasks.adapter = adapter

        if (readOnly) {
            b.fabAddTask.visibility = View.GONE
            b.llOwnerActions.visibility = View.GONE
            b.llRemarkInput.visibility = View.VISIBLE
        }

        b.fabAddTask.setOnClickListener {
            taskLauncher.launch(Intent(this, AddEditTaskActivity::class.java).putExtra(EXTRA_PROJECT_ID, projectId))
        }
        b.btnEditProject.setOnClickListener {
            startActivity(Intent(this, AddEditProjectActivity::class.java).putExtra(EXTRA_PROJECT_ID, projectId))
        }
        b.btnDeleteProject.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete project?")
                .setMessage("This also deletes its tasks and remarks.")
                .setPositiveButton("Delete") { _, _ ->
                    SampleData.deleteProject(projectId)
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
        b.btnSendRemark.setOnClickListener {
            val msg = b.etRemark.text.toString().trim()
            if (msg.isEmpty()) { b.etRemark.error = "Write a remark first"; return@setOnClickListener }
            SampleData.remarks += Remark(SampleData.newId("r"), projectId, SampleData.INSTRUCTOR_NAME, msg)
            b.etRemark.text.clear()
            refresh()
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val p = SampleData.projectById(projectId) ?: run { finish(); return }
        val tasks = SampleData.tasksOf(projectId)
        val pct = DeadlineHelper.progress(tasks)
        title = p.title
        b.tvInfo.text = "Course: ${p.course}   Due: ${p.dueDate.format(DATE_FMT)}\nAdviser: ${p.adviser ?: "none"}\n${p.description}"
        b.pbProgress.progress = pct
        b.tvProgress.text = if (tasks.isEmpty()) "No tasks yet" else
            "$pct% · ${tasks.count { it.status == TaskStatus.COMPLETED }} of ${tasks.size} tasks done · ${DeadlineHelper.overdueCount(tasks)} overdue"
        adapter.submit(tasks)
        val remarks = SampleData.remarksOf(projectId)
        b.tvRemarks.text = if (remarks.isEmpty()) "No remarks yet." else
            remarks.joinToString("\n") { "\"${it.message}\" — ${it.instructorName}" }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
