package com.example.projecttracker

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.projecttracker.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SampleData.initData(this)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        b.bottomNav.setOnItemSelectedListener { item ->
             val (f: Fragment, titleText: String) = when (item.itemId) {
                R.id.nav_dashboard -> DashboardFragment() to "Dashboard"
                R.id.nav_projects -> ProjectsFragment() to "Projects"
                else -> AllTasksFragment() to "All Tasks"
            }
            title = titleText
            supportFragmentManager.beginTransaction().replace(R.id.container, f).commit()
            true
        }
        if (savedInstanceState == null) b.bottomNav.selectedItemId = R.id.nav_dashboard
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
