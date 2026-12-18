package com.example.projecttracker

import android.app.DatePickerDialog
import android.content.Context
import java.io.Serializable
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

const val EXTRA_PROJECT_ID = "project_id"
const val EXTRA_TASK = "task"

val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

enum class Priority(val label: String) { LOW("Low"), MEDIUM("Medium"), HIGH("High") }

enum class TaskStatus(val label: String) {
    NOT_STARTED("Not Started"), IN_PROGRESS("In Progress"), COMPLETED("Completed")
}

enum class DeadlineState(val label: String, val colorHex: String) {
    COMPLETED("COMPLETED", "#2E7D32"),
    OVERDUE("OVERDUE", "#D32F2F"),
    DUE_NOW("DUE NOW", "#FF1744"),
    DUE_SOON("DUE SOON", "#EF6C00"),
    PENDING("PENDING", "#1565C0")
}

data class User(
    val identifier: String,
    val password: String,
    val role: String,
    val displayName: String
) : Serializable

data class Project(
    val id: String,
    var title: String,
    var course: String,
    var description: String,
    var dueDate: LocalDate,
    var adviser: String? = null,
    var ownerName: String = "Juan Dela Cruz"
) : Serializable

data class Task(
    val id: String,
    val projectId: String,
    var title: String,
    var description: String,
    var dueDate: LocalDate,
    var priority: Priority,
    var status: TaskStatus,
    var completedAt: LocalDate? = null
) : Serializable

data class Remark(
    val id: String,
    val projectId: String,
    val instructorName: String,
    val message: String
) : Serializable

/** Deadline state and progress are COMPUTED, never stored (BR-04, BR-05, BR-08). */
object DeadlineHelper {
    fun stateOf(t: Task, today: LocalDate = LocalDate.now()): DeadlineState = when {
        t.status == TaskStatus.COMPLETED -> DeadlineState.COMPLETED
        t.dueDate.isBefore(today) -> DeadlineState.OVERDUE
        t.dueDate.isEqual(today) -> DeadlineState.DUE_NOW
        ChronoUnit.DAYS.between(today, t.dueDate) <= 3 -> DeadlineState.DUE_SOON
        else -> DeadlineState.PENDING
    }

    fun progress(tasks: List<Task>): Int =
        if (tasks.isEmpty()) 0 else tasks.count { it.status == TaskStatus.COMPLETED } * 100 / tasks.size

    fun overdueCount(tasks: List<Task>, today: LocalDate = LocalDate.now()): Int =
        tasks.count { stateOf(it, today) == DeadlineState.OVERDUE || stateOf(it, today) == DeadlineState.DUE_NOW }

    fun isProjectCompleted(tasks: List<Task>): Boolean =
        tasks.isNotEmpty() && tasks.all { it.status == TaskStatus.COMPLETED }
}

fun Context.pickDate(initial: LocalDate?, onPicked: (LocalDate) -> Unit) {
    val d = initial ?: LocalDate.now()
    DatePickerDialog(this, { _, y, m, day -> onPicked(LocalDate.of(y, m + 1, day)) },
        d.year, d.monthValue - 1, d.dayOfMonth).show()
}
