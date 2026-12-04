package com.example.projecttracker

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.projecttracker.databinding.FragmentProjectsBinding

class ProjectsFragment : Fragment() {
    private var _b: FragmentProjectsBinding? = null
    private val b get() = _b!!
    private lateinit var adapter: ProjectAdapter

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentProjectsBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = ProjectAdapter { p ->
            startActivity(Intent(requireContext(), ProjectDetailsActivity::class.java)
                .putExtra(EXTRA_PROJECT_ID, p.id))
        }
        b.rvProjects.adapter = adapter
        b.fabAddProject.setOnClickListener {
            startActivity(Intent(requireContext(), AddEditProjectActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        adapter.submit(SampleData.currentStudentProjects().sortedBy { it.dueDate })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
