package com.example.projecttracker

import java.time.LocalDate

/** In-memory mock data for the Phase 1 local prototype (replaced by Firestore later). */
object SampleData {
    const val INSTRUCTOR_NAME = "Prof. Reyes"
    val adviserNames = listOf("Prof. Reyes", "Prof. Santos")

    var currentUserName = "Student"
    var isInstructor = false

    val projects = mutableListOf<Project>()
    val tasks = mutableListOf<Task>()
    val remarks = mutableListOf<Remark>()
    private var counter = 100

    fun newId(prefix: String) = "$prefix${counter++}"

    init {
        val t = LocalDate.now()
        projects += Project("p1", "Database Systems Final Project", "DBSYS32", "ERD, tables, queries and report.", t.plusDays(14), "Prof. Reyes")
        projects += Project("p2", "Integrative Programming App", "INTPROG", "Android app with Firebase.", t.plusDays(10), "Prof. Santos")
        projects += Project("p3", "Software Engineering Documentation", "SOFTENG", "Agile docs and test plan.", t.plusDays(21), "Prof. Reyes")

        tasks += Task("t1", "p1", "Draft ERD", "Entities and relationships", t.minusDays(3), Priority.HIGH, TaskStatus.IN_PROGRESS)
        tasks += Task("t2", "p1", "Build tables", "Create MySQL tables", t.minusDays(4), Priority.MEDIUM, TaskStatus.COMPLETED, t.minusDays(5))
        tasks += Task("t3", "p1", "Write SQL queries", "Joins and reports", t.plusDays(2), Priority.MEDIUM, TaskStatus.NOT_STARTED)
        tasks += Task("t4", "p1", "Final report", "Compile documentation", t.plusDays(13), Priority.LOW, TaskStatus.NOT_STARTED)
        tasks += Task("t5", "p2", "Proposal", "Phase 1 proposal", t.minusDays(6), Priority.MEDIUM, TaskStatus.COMPLETED, t.minusDays(6))
        tasks += Task("t6", "p2", "Wireframes", "Main screens", t.plusDays(2), Priority.HIGH, TaskStatus.IN_PROGRESS)
        tasks += Task("t7", "p2", "Local prototype", "RecyclerView and navigation", t.plusDays(7), Priority.HIGH, TaskStatus.NOT_STARTED)
        tasks += Task("t8", "p3", "Agile methodology doc", "Describe the process", t.plusDays(1), Priority.MEDIUM, TaskStatus.NOT_STARTED)
        tasks += Task("t9", "p3", "Test plan", "Test cases", t.plusDays(5), Priority.MEDIUM, TaskStatus.NOT_STARTED)

        remarks += Remark("r1", "p1", "Prof. Reyes", "Finalize ERD before Friday.")
    }

    fun projectById(id: String) = projects.firstOrNull { it.id == id }
    fun tasksOf(projectId: String) = tasks.filter { it.projectId == projectId }.sortedBy { it.dueDate }
    fun remarksOf(projectId: String) = remarks.filter { it.projectId == projectId }

    fun saveTask(task: Task) {
        val i = tasks.indexOfFirst { it.id == task.id }
        if (i >= 0) tasks[i] = task else tasks.add(task)
    }

    fun saveProject(p: Project) {
        val i = projects.indexOfFirst { it.id == p.id }
        if (i >= 0) projects[i] = p else projects.add(p)
    }

    fun deleteProject(id: String) {
        projects.removeAll { it.id == id }
        tasks.removeAll { it.projectId == id }
        remarks.removeAll { it.projectId == id }
    }
}
