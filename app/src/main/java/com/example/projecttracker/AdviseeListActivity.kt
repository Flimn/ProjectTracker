package com.example.projecttracker

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.projecttracker.databinding.ActivityAdviseeListBinding

class AdviseeListActivity : AppCompatActivity() {
    private lateinit var b: ActivityAdviseeListBinding
    private lateinit var adapter: ProjectAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SampleData.initData(this)
        b = ActivityAdviseeListBinding.inflate(layoutInflater)
        setContentView(b.root)

        title = getString(R.string.advisee_projects_title)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        adapter = ProjectAdapter { p ->
            startActivity(Intent(this, ProjectDetailsActivity::class.java).putExtra(EXTRA_PROJECT_ID, p.id))
        }
        b.rvAdvisees.adapter = adapter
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
        adapter.submit(
            SampleData.projects.asSequence()
                .filter { it.adviser == SampleData.INSTRUCTOR_NAME }
                .sortedBy { it.dueDate }
                .toList(),
        )
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
