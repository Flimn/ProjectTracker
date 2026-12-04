package com.example.projecttracker

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.projecttracker.databinding.FragmentDashboardBinding

class DashboardFragment : Fragment() {
    private var _b: FragmentDashboardBinding? = null
    private val b get() = _b!!
    private lateinit var adapter: TaskAdapter

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentDashboardBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = TaskAdapter { t ->
            startActivity(Intent(requireContext(), ProjectDetailsActivity::class.java)
                .putExtra(EXTRA_PROJECT_ID, t.projectId))
        }
        b.rvUpcoming.adapter = adapter
        b.tvLogout.setOnClickListener {
            // clear the whole back stack when logging out
            startActivity(Intent(requireContext(), LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        }
    }

    override fun onResume() {
        super.onResume()
        val all = if (SampleData.isInstructor) SampleData.tasks else SampleData.currentStudentTasks()
        val states = all.map { DeadlineHelper.stateOf(it) }
        b.tvGreeting.text = getString(R.string.hello_user, SampleData.currentUserName)
        b.tvOverdue.text = states.count { it == DeadlineState.OVERDUE }.toString()
        b.tvDueSoon.text = states.count { it == DeadlineState.DUE_SOON }.toString()
        b.tvPending.text = states.count { it == DeadlineState.PENDING }.toString()
        adapter.submit(
            all.asSequence()
                .filter { it.status != TaskStatus.COMPLETED }
                .sortedBy { it.dueDate }
                .take(6)
                .toList(),
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
