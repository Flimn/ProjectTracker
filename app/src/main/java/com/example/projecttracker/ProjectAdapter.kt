package com.example.projecttracker

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.toColorInt
import androidx.recyclerview.widget.RecyclerView
import com.example.projecttracker.databinding.ItemProjectBinding
import java.time.LocalDate

class ProjectAdapter(private val onClick: (Project) -> Unit) : RecyclerView.Adapter<ProjectAdapter.VH>() {
    private var items = listOf<Project>()

    class VH(val b: ItemProjectBinding) : RecyclerView.ViewHolder(b.root)

    @SuppressLint("NotifyDataSetChanged")
    fun submit(list: List<Project>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemProjectBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val p = items[position]
        val tasks = SampleData.tasksOf(p.id)
        val pct = DeadlineHelper.progress(tasks)
        val overdue = DeadlineHelper.overdueCount(tasks)
        val done = tasks.count { it.status == TaskStatus.COMPLETED }
        val today = LocalDate.now()
        val isProjectDueToday = p.dueDate.isEqual(today)
        val isProjectOverdue = p.dueDate.isBefore(today) && !DeadlineHelper.isProjectCompleted(tasks)
        val hasDueNowTasks = tasks.any { DeadlineHelper.stateOf(it) == DeadlineState.DUE_NOW }

        with(holder.b) {
            val context = root.context

            if (isProjectDueToday || hasDueNowTasks) {
                tvDueNowBanner.visibility = View.VISIBLE
                tvDueNowBanner.text = "DUE NOW - PROJECT / TASKS DUE TODAY!"
                tvDueNowBanner.setBackgroundColor("#FF1744".toColorInt())
                root.strokeColor = "#FF1744".toColorInt()
                root.strokeWidth = 6
                root.setCardBackgroundColor("#FFF0F2".toColorInt())
            } else if (isProjectOverdue || overdue > 0) {
                tvDueNowBanner.visibility = View.VISIBLE
                tvDueNowBanner.text = "OVERDUE PROJECT / TASKS!"
                tvDueNowBanner.setBackgroundColor("#D32F2F".toColorInt())
                root.strokeColor = "#D32F2F".toColorInt()
                root.strokeWidth = 6
                root.setCardBackgroundColor("#FFEBEE".toColorInt())
            } else {
                tvDueNowBanner.visibility = View.GONE
                root.strokeColor = "#00000000".toColorInt()
                root.strokeWidth = 0
                root.setCardBackgroundColor("#FFFFFF".toColorInt())
            }

            if (SampleData.isInstructor) {
                tvStudentOwner.visibility = View.VISIBLE
                tvStudentOwner.text = context.getString(R.string.student_owner_format, p.ownerName)
            } else {
                tvStudentOwner.visibility = View.GONE
            }
            tvTitle.text = p.title
            val adviserText = p.adviser ?: context.getString(R.string.none)
            tvMeta.text = context.getString(R.string.project_adapter_meta, p.course, p.dueDate.format(DATE_FMT), adviserText)
            pbProgress.progress = pct
            tvProgress.text = if (tasks.isEmpty()) "No tasks yet" else
                "$pct% · $done of ${tasks.size} tasks done" +
                        if (DeadlineHelper.isProjectCompleted(tasks)) " · Completed" else ""
            if (overdue > 0) {
                tvOverdue.visibility = View.VISIBLE
                tvOverdue.text = context.getString(R.string.overdue_count, overdue)
            } else tvOverdue.visibility = View.GONE
            root.setOnClickListener { onClick(p) }
        }
    }
}
