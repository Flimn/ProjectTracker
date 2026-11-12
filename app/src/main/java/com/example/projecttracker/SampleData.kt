package com.example.projecttracker

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object SampleData {
    const val INSTRUCTOR_NAME = "Prof. Reyes"
    val adviserNames = listOf("Prof. Reyes", "Prof. Santos")

    var currentUserName = "Student"
    var isInstructor = false

    val projects = mutableListOf<Project>()
    val tasks = mutableListOf<Task>()
    val remarks = mutableListOf<Remark>()
    private var counter = 100

    private var initialized = false

    fun newId(prefix: String) = "$prefix${counter++}"

    init {
        resetDefaults()
    }

    private fun resetDefaults() {
        projects.clear()
        tasks.clear()
        remarks.clear()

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

    fun initData(context: Context) {
        if (initialized) return
        val prefs = context.getSharedPreferences("project_tracker_prefs", Context.MODE_PRIVATE)
        val savedProjects = prefs.getString("projects", null)
        val savedTasks = prefs.getString("tasks", null)
        val savedRemarks = prefs.getString("remarks", null)

        if (!savedProjects.isNullOrEmpty() && !savedTasks.isNullOrEmpty()) {
            try {
                projects.clear()
                val pArray = JSONArray(savedProjects)
                for (i in 0 until pArray.length()) {
                    projects.add(projectFromJson(pArray.getJSONObject(i)))
                }

                tasks.clear()
                val tArray = JSONArray(savedTasks)
                for (i in 0 until tArray.length()) {
                    tasks.add(taskFromJson(tArray.getJSONObject(i)))
                }

                remarks.clear()
                if (!savedRemarks.isNullOrEmpty()) {
                    val rArray = JSONArray(savedRemarks)
                    for (i in 0 until rArray.length()) {
                        remarks.add(remarkFromJson(rArray.getJSONObject(i)))
                    }
                }
                initialized = true
                return
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        resetDefaults()
        initialized = true
    }

    fun persist(context: Context) {
        try {
            val prefs = context.getSharedPreferences("project_tracker_prefs", Context.MODE_PRIVATE)
            val pArray = JSONArray().apply { projects.forEach { put(it.toJson()) } }
            val tArray = JSONArray().apply { tasks.forEach { put(it.toJson()) } }
            val rArray = JSONArray().apply { remarks.forEach { put(it.toJson()) } }

            prefs.edit {
                putString("projects", pArray.toString())
                putString("tasks", tArray.toString())
                putString("remarks", rArray.toString())
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun projectById(id: String) = projects.firstOrNull { it.id == id }
    fun tasksOf(projectId: String) = tasks.filter { it.projectId == projectId }.sortedBy { it.dueDate }
    fun remarksOf(projectId: String) = remarks.filter { it.projectId == projectId }

    fun saveTask(task: Task, context: Context? = null) {
        val i = tasks.indexOfFirst { it.id == task.id }
        if (i >= 0) tasks[i] = task else tasks.add(task)
        context?.let { persist(it) }
    }

    fun saveProject(p: Project, context: Context? = null) {
        val i = projects.indexOfFirst { it.id == p.id }
        if (i >= 0) projects[i] = p else projects.add(p)
        context?.let { persist(it) }
    }

    fun deleteProject(id: String, context: Context? = null) {
        projects.removeAll { it.id == id }
        tasks.removeAll { it.projectId == id }
        remarks.removeAll { it.projectId == id }
        context?.let { persist(it) }
    }

    fun addRemark(remark: Remark, context: Context? = null) {
        remarks.add(remark)
        context?.let { persist(it) }
    }

    private fun Project.toJson() = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("course", course)
        put("description", description)
        put("dueDate", dueDate.toString())
        put("adviser", adviser ?: JSONObject.NULL)
        put("ownerName", ownerName)
    }

    private fun projectFromJson(json: JSONObject) = Project(
        id = json.getString("id"),
        title = json.getString("title"),
        course = json.getString("course"),
        description = json.getString("description"),
        dueDate = LocalDate.parse(json.getString("dueDate")),
        adviser = if (json.isNull("adviser")) null else json.getString("adviser"),
        ownerName = json.optString("ownerName", "Student"),
    )

    private fun Task.toJson() = JSONObject().apply {
        put("id", id)
        put("projectId", projectId)
        put("title", title)
        put("description", description)
        put("dueDate", dueDate.toString())
        put("priority", priority.name)
        put("status", status.name)
        put("completedAt", completedAt?.toString() ?: JSONObject.NULL)
    }

    private fun taskFromJson(json: JSONObject) = Task(
        id = json.getString("id"),
        projectId = json.getString("projectId"),
        title = json.getString("title"),
        description = json.getString("description"),
        dueDate = LocalDate.parse(json.getString("dueDate")),
        priority = Priority.valueOf(json.getString("priority")),
        status = TaskStatus.valueOf(json.getString("status")),
        completedAt = if (json.isNull("completedAt")) null else LocalDate.parse(json.getString("completedAt")),
    )

    private fun Remark.toJson() = JSONObject().apply {
        put("id", id)
        put("projectId", projectId)
        put("instructorName", instructorName)
        put("message", message)
    }

    private fun remarkFromJson(json: JSONObject) = Remark(
        id = json.getString("id"),
        projectId = json.getString("projectId"),
        instructorName = json.getString("instructorName"),
        message = json.getString("message"),
    )
}
