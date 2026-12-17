package com.example.projecttracker

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import com.example.projecttracker.databinding.ActivityAdviseeListBinding

class AdviseeListActivity : AppCompatActivity() {
    private lateinit var b: ActivityAdviseeListBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SampleData.initData(this)
        b = ActivityAdviseeListBinding.inflate(layoutInflater)
        setContentView(b.root)

        title = getString(R.string.advisee_projects_title)

        val filterOptions = listOf(getString(R.string.my_advisee_projects), getString(R.string.all_student_projects))
        b.spFilter.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, filterOptions)
        b.spFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                refreshData()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        b.tvLogout.setOnClickListener {
            startActivity(
                Intent(this, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            )
        }
    }

    override fun onResume() {
        super.onResume()
        b.tvHeader.text = getString(R.string.hello_advisee_header, SampleData.currentUserName)
        refreshData()
    }

    private fun refreshData() {
        val adviseeProjects = SampleData.projects.filter { it.adviser == SampleData.INSTRUCTOR_NAME }
        val adviseeTasks = adviseeProjects.flatMap { SampleData.tasksOf(it.id) }

        b.tvAdviseeProjectsCount.text = adviseeProjects.size.toString()
        b.tvAdviseePendingCount.text = adviseeTasks.count { it.status != TaskStatus.COMPLETED }.toString()
        b.tvAdviseeOverdueCount.text = adviseeTasks.count { DeadlineHelper.stateOf(it) == DeadlineState.OVERDUE }.toString()

        val showAll = b.spFilter.selectedItemPosition == 1
        val projectsToShow = if (showAll) {
            SampleData.projects.sortedBy { it.dueDate }
        } else {
            adviseeProjects.sortedBy { it.dueDate }
        }

        val groupedByStudent = projectsToShow.groupBy { it.ownerName }
        b.rvAdvisees.adapter = TeacherStudentAdapter(groupedByStudent) { p ->
            startActivity(Intent(this, ProjectDetailsActivity::class.java).putExtra(EXTRA_PROJECT_ID, p.id))
        }
    }
}
