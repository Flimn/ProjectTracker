package com.example.projecttracker

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.toColorInt
import androidx.recyclerview.widget.RecyclerView
import com.example.projecttracker.databinding.ItemTaskBinding
import java.time.LocalDate

class TaskAdapter(private val onClick: (Task) -> Unit) : RecyclerView.Adapter<TaskAdapter.VH>() {
    private var items = listOf<Task>()
    private var sameDay: Map<LocalDate, Int> = emptyMap()

    class VH(val b: ItemTaskBinding) : RecyclerView.ViewHolder(b.root)

    @SuppressLint("NotifyDataSetChanged")
    fun submit(list: List<Task>, sameDayCounts: Map<LocalDate, Int> = emptyMap()) {
        items = list
        sameDay = sameDayCounts
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val t = items[position]
        val state = DeadlineHelper.stateOf(t)
        val color = state.colorHex.toColorInt()
        val course = SampleData.projectById(t.projectId)?.course ?: ""
        with(holder.b) {
            val context = root.context
            tvTitle.text = t.title
            tvMeta.text = context.getString(R.string.task_adapter_meta, course, t.dueDate.format(DATE_FMT), t.priority.label, t.status.label)
            tvState.text = state.label
            tvState.setTextColor(color)
            root.strokeColor = color
            val n = sameDay[t.dueDate] ?: 0
            if ((t.status != TaskStatus.COMPLETED) && (n >= 2)) {
                tvSameDay.visibility = View.VISIBLE
                tvSameDay.text = context.getString(R.string.same_day_tasks_count, n)
            } else tvSameDay.visibility = View.GONE
            root.setOnClickListener { onClick(t) }
        }
    }
}
