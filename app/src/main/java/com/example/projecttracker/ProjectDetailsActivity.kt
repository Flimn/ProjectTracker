package com.example.projecttracker

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.toColorInt
import com.example.projecttracker.databinding.ActivityProjectDetailsBinding
import java.time.LocalDate

class ProjectDetailsActivity : AppCompatActivity() {
    private lateinit var b: ActivityProjectDetailsBinding
    private lateinit var projectId: String
    private lateinit var adapter: TaskAdapter
    private val readOnly get() = SampleData.isInstructor

    // Receives the saved Task back from AddEditTaskActivity (data passing + result)
    @Suppress("DEPRECATION")
    private val taskLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == RESULT_OK) {
            val t = (r.data?.getSerializableExtra(EXTRA_TASK) as? Task) ?: return@registerForActivityResult
            SampleData.saveTask(t, this)
            Toast.makeText(this, getString(R.string.task_saved), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityProjectDetailsBinding.inflate(layoutInflater)
        setContentView(b.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        projectId = intent.getStringExtra(EXTRA_PROJECT_ID) ?: run { finish(); return }

        adapter = TaskAdapter { t ->
            if (!readOnly) {
                taskLauncher.launch(
                    Intent(this, AddEditTaskActivity::class.java)
                        .putExtra(EXTRA_PROJECT_ID, projectId)
                        .putExtra(EXTRA_TASK, t),
                )
            }
        }
        b.rvTasks.adapter = adapter

        if (readOnly) {
            b.fabAddTask.visibility = View.GONE
            b.llOwnerActions.visibility = View.GONE
            b.llRemarkInput.visibility = View.VISIBLE
            b.btnRemindStudent.visibility = View.VISIBLE
        }

        b.btnRemindStudent.setOnClickListener {
            val p = SampleData.projectById(projectId) ?: return@setOnClickListener
            val msg = getString(R.string.reminder_remark_text, SampleData.currentUserName, p.dueDate.format(DATE_FMT))
            val remark = Remark(SampleData.newId("r"), projectId, SampleData.currentUserName, msg)
            SampleData.addRemark(remark, this)
            Toast.makeText(this, getString(R.string.reminder_sent_toast, p.ownerName), Toast.LENGTH_SHORT).show()
            refresh()
        }

        b.fabAddTask.setOnClickListener {
            taskLauncher.launch(Intent(this, AddEditTaskActivity::class.java).putExtra(EXTRA_PROJECT_ID, projectId))
        }
        b.btnEditProject.setOnClickListener {
            startActivity(Intent(this, AddEditProjectActivity::class.java).putExtra(EXTRA_PROJECT_ID, projectId))
        }
        b.btnDeleteProject.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.delete_project_dialog_title))
                .setMessage(getString(R.string.delete_project_dialog_message))
                .setPositiveButton(getString(R.string.delete_project)) { _, _ ->
                    SampleData.deleteProject(projectId, this)
                    finish()
                }
                .setNegativeButton(getString(R.string.cancel), null)
                .show()
        }
        b.btnSendRemark.setOnClickListener {
            val msg = b.etRemark.text.toString().trim()
            if (msg.isEmpty()) {
                b.etRemark.error = getString(R.string.write_remark_first_error)
                return@setOnClickListener
            }
            val remark = Remark(SampleData.newId("r"), projectId, SampleData.INSTRUCTOR_NAME, msg)
            SampleData.addRemark(remark, this)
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
        val today = LocalDate.now()
        val isProjectDueToday = p.dueDate.isEqual(today)
        val isProjectOverdue = p.dueDate.isBefore(today) && !DeadlineHelper.isProjectCompleted(tasks)
        val dueNowTasks = tasks.count { DeadlineHelper.stateOf(it) == DeadlineState.DUE_NOW }

        if (isProjectDueToday || dueNowTasks > 0) {
            b.tvDueNowBanner.visibility = View.VISIBLE
            b.tvDueNowBanner.text = "DUE NOW - PROJECT / TASKS ARE DUE TODAY!"
            b.tvDueNowBanner.setBackgroundColor("#FF1744".toColorInt())
        } else if (isProjectOverdue || DeadlineHelper.overdueCount(tasks) > 0) {
            b.tvDueNowBanner.visibility = View.VISIBLE
            b.tvDueNowBanner.text = "OVERDUE - ACTION REQUIRED IMMEDIATELY!"
            b.tvDueNowBanner.setBackgroundColor("#D32F2F".toColorInt())
        } else {
            b.tvDueNowBanner.visibility = View.GONE
        }

        title = p.title
        val adviserDisplay = p.adviser ?: getString(R.string.none)
        if (SampleData.isInstructor) {
            b.tvStudentOwnerHeader.visibility = View.VISIBLE
            b.tvStudentOwnerHeader.text = getString(R.string.student_owner_format, p.ownerName)
        } else {
            b.tvStudentOwnerHeader.visibility = View.GONE
        }
        b.tvInfo.text = getString(R.string.project_info_format_no_owner, p.course, p.dueDate.format(DATE_FMT), adviserDisplay, p.description)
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
