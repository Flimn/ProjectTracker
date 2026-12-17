package com.example.projecttracker

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.projecttracker.databinding.ItemProjectBinding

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
        with(holder.b) {
            val context = root.context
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
