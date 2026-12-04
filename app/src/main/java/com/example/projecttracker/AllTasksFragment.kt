package com.example.projecttracker

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import com.example.projecttracker.databinding.FragmentAllTasksBinding

class AllTasksFragment : Fragment() {
    private var _b: FragmentAllTasksBinding? = null
    private val b get() = _b!!
    private lateinit var adapter: TaskAdapter

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentAllTasksBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = TaskAdapter { t ->
            startActivity(Intent(requireContext(), ProjectDetailsActivity::class.java)
                .putExtra(EXTRA_PROJECT_ID, t.projectId))
        }
        b.rvAllTasks.adapter = adapter

        val allStatesLabel = getString(R.string.all_states)
        val stateNames = listOf(allStatesLabel) + DeadlineState.entries.map { it.label }
        b.spState.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, stateNames)

        val listener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) = refresh()
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        b.spProject.onItemSelectedListener = listener
        b.spState.onItemSelectedListener = listener
    }

    override fun onResume() {
        super.onResume()
        val prev = b.spProject.selectedItem as? String
        val studentProjects = SampleData.currentStudentProjects()
        val allProjectsLabel = getString(R.string.all_projects)
        val names = listOf(allProjectsLabel) + studentProjects.map { it.title }
        b.spProject.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, names)
        val idx = names.indexOf(prev)
        if (idx >= 0) b.spProject.setSelection(idx)
        refresh()
    }

    private fun refresh() {
        if (_b == null) return
        val proj = b.spProject.selectedItem as? String
        val state = b.spState.selectedItem as? String
        val allProjectsLabel = getString(R.string.all_projects)
        val allStatesLabel = getString(R.string.all_states)
        val all = SampleData.currentStudentTasks()
        // same-day highlight: 2+ incomplete tasks due on the same date (FR-09)
        val counts = all.asSequence()
            .filter { it.status != TaskStatus.COMPLETED }
            .groupingBy { it.dueDate }
            .eachCount()
        var list = all.sortedBy { it.dueDate }
        if ((proj != null) && (proj != allProjectsLabel)) {
            list = list.filter { SampleData.projectById(it.projectId)?.title == proj }
        }
        if ((state != null) && (state != allStatesLabel)) {
            list = list.filter { DeadlineHelper.stateOf(it).label == state }
        }
        adapter.submit(list, counts)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
