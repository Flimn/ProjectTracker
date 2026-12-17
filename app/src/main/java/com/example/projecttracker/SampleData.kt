package com.example.projecttracker

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.core.content.edit
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object SampleData {
    var INSTRUCTOR_NAME = "Prof. Reyes"
    val adviserNames = mutableListOf("Prof. Reyes", "Prof. Santos")
    val studentNames = mutableListOf("Student", "Juan Dela Cruz")

    var currentUserName = "Student"
    var isInstructor = false

    val users = mutableListOf<User>()
    val projects = mutableListOf<Project>()
    val tasks = mutableListOf<Task>()
    val remarks = mutableListOf<Remark>()
    private var counter = 100

    private var initialized = false
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    fun newId(prefix: String) = "$prefix${counter++}"

    fun clearAllData(context: Context) {
        val prefs = context.getSharedPreferences("project_tracker_prefs", Context.MODE_PRIVATE)
        prefs.edit { clear() }
        projects.clear()
        tasks.clear()
        remarks.clear()
        users.clear()
        adviserNames.clear()
        studentNames.clear()
        initialized = false
    }

    init {
        resetDefaults()
    }

    private fun resetDefaults() {
        projects.clear()
        tasks.clear()
        remarks.clear()
        users.clear()
        adviserNames.clear()
        studentNames.clear()
    }

    fun initData(context: Context) {
        if (initialized) return
        val prefs = context.getSharedPreferences("project_tracker_prefs", Context.MODE_PRIVATE)
        val savedProjects = prefs.getString("projects", null)
        val savedTasks = prefs.getString("tasks", null)
        val savedRemarks = prefs.getString("remarks", null)
        val savedAdvisers = prefs.getString("advisers", null)
        val savedStudents = prefs.getString("students", null)
        val savedUsers = prefs.getString("users", null)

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

                if (!savedUsers.isNullOrEmpty()) {
                    val uArray = JSONArray(savedUsers)
                    for (i in 0 until uArray.length()) {
                        val u = userFromJson(uArray.getJSONObject(i))
                        if (!users.any { it.identifier.equals(u.identifier, ignoreCase = true) }) {
                            users.add(u)
                        }
                    }
                }

                if (!savedAdvisers.isNullOrEmpty()) {
                    val aArray = JSONArray(savedAdvisers)
                    for (i in 0 until aArray.length()) {
                        val name = aArray.getString(i)
                        if (!adviserNames.contains(name)) adviserNames.add(name)
                    }
                }
                if (!savedStudents.isNullOrEmpty()) {
                    val sArray = JSONArray(savedStudents)
                    for (i in 0 until sArray.length()) {
                        val name = sArray.getString(i)
                        if (!studentNames.contains(name)) studentNames.add(name)
                    }
                }
                initialized = true
                syncFromFirebase()
                return
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        resetDefaults()
        initialized = true
        syncFromFirebase()
    }

    fun persist(context: Context) {
        try {
            val prefs = context.getSharedPreferences("project_tracker_prefs", Context.MODE_PRIVATE)
            val pArray = JSONArray().apply { projects.forEach { put(it.toJson()) } }
            val tArray = JSONArray().apply { tasks.forEach { put(it.toJson()) } }
            val rArray = JSONArray().apply { remarks.forEach { put(it.toJson()) } }
            val aArray = JSONArray().apply { adviserNames.forEach { put(it) } }
            val sArray = JSONArray().apply { studentNames.forEach { put(it) } }
            val uArray = JSONArray().apply { users.forEach { put(it.toJson()) } }

            prefs.edit {
                putString("projects", pArray.toString())
                putString("tasks", tArray.toString())
                putString("remarks", rArray.toString())
                putString("advisers", aArray.toString())
                putString("students", sArray.toString())
                putString("users", uArray.toString())
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun findUser(identifier: String): User? =
        users.firstOrNull { it.identifier.equals(identifier.trim(), ignoreCase = true) }

    fun registerUser(user: User, context: Context? = null) {
        val i = users.indexOfFirst { it.identifier.equals(user.identifier, ignoreCase = true) }
        if (i >= 0) users[i] = user else users.add(user)
        context?.let { persist(it) }
        saveUserToFirebase(user)
    }

    fun addAdviserName(name: String, context: Context? = null) {
        val formatted = if (name.startsWith("Prof.", ignoreCase = true) || name.startsWith("Dr.", ignoreCase = true)) {
            name
        } else {
            "Prof. $name"
        }
        if (!adviserNames.contains(formatted)) {
            adviserNames.add(formatted)
            context?.let { persist(it) }
            try {
                firestore.collection("teachers").document(formatted).set(mapOf("instructorName" to formatted, "role" to "Instructor"))
            } catch (_: Exception) {}
        }
    }

    fun addStudentName(name: String, context: Context? = null) {
        if (name.isBlank()) return
        val formatted = name.trim().replaceFirstChar { it.uppercase() }
        if (!studentNames.any { it.equals(formatted, ignoreCase = true) }) {
            studentNames.add(formatted)
            context?.let { persist(it) }
        }
    }

    fun currentStudentProjects(): List<Project> {
        return projects.filter { it.ownerName.equals(currentUserName, ignoreCase = true) }
    }

    fun currentStudentTasks(): List<Task> {
        val myProjectIds = currentStudentProjects().map { it.id }.toSet()
        return tasks.filter { myProjectIds.contains(it.projectId) }
    }

    fun projectById(id: String) = projects.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }
    fun tasksOf(projectId: String) = tasks.filter { it.projectId == projectId }.sortedBy { it.dueDate }
    fun remarksOf(projectId: String) = remarks.filter { it.projectId == projectId }

    fun saveTask(task: Task, context: Context? = null) {
        val i = tasks.indexOfFirst { it.id == task.id }
        if (i >= 0) tasks[i] = task else tasks.add(task)
        context?.let { persist(it) }
        saveTaskToFirebase(task, context)
    }

    fun saveProject(p: Project, context: Context? = null) {
        val i = projects.indexOfFirst { it.id == p.id }
        if (i >= 0) projects[i] = p else projects.add(p)
        context?.let { persist(it) }
        saveProjectToFirebase(p, context)
    }

    fun deleteProject(id: String, context: Context? = null) {
        projects.removeAll { it.id == id }
        tasks.removeAll { it.projectId == id }
        remarks.removeAll { it.projectId == id }
        context?.let { persist(it) }
        deleteProjectFromFirebase(id, context)
    }

    fun addRemark(remark: Remark, context: Context? = null) {
        remarks.add(remark)
        context?.let { persist(it) }
        saveRemarkToFirebase(remark, context)
    }

    // --- FIREBASE CREATE (WRITE) OPERATIONS ---
    private fun saveUserToFirebase(user: User) {
        try {
            val map = mapOf(
                "identifier" to user.identifier.lowercase(),
                "password" to user.password,
                "role" to user.role,
                "displayName" to user.displayName,
            )
            firestore.collection("Users").document(user.identifier.lowercase()).set(map)
                .addOnSuccessListener { Log.d("FirebaseSync", "User saved to Firebase: ${user.identifier}") }
                .addOnFailureListener { e -> Log.e("FirebaseSync", "Failed to save user to Firebase", e) }

            if (user.role.equals("Instructor", ignoreCase = true)) {
                firestore.collection("teachers").document(user.displayName)
                    .set(mapOf("instructorName" to user.displayName, "role" to "Instructor", "identifier" to user.identifier))
            }
        } catch (e: Exception) {
            Log.e("FirebaseSync", "Error saving user to Firebase", e)
        }
    }

    private fun saveProjectToFirebase(project: Project, context: Context? = null) {
        try {
            val map = mapOf(
                "id" to project.id,
                "title" to project.title,
                "course" to project.course,
                "description" to project.description,
                "dueDate" to project.dueDate.toString(),
                "adviser" to (project.adviser ?: ""),
                "ownerName" to project.ownerName,
            )
            val studentDoc = firestore.collection("students").document(project.ownerName)
            studentDoc.set(mapOf("studentName" to project.ownerName, "role" to "Student"))
            studentDoc.collection("projects").document(project.id).set(map)
                .addOnSuccessListener {
                    Log.d("FirebaseSync", "Project saved to Firebase: ${project.id}")
                    context?.let { ctx -> Toast.makeText(ctx, "Firebase: Project synced!", Toast.LENGTH_SHORT).show() }
                }
                .addOnFailureListener { e ->
                    Log.e("FirebaseSync", "Failed to save project to Firebase", e)
                    context?.let { ctx -> Toast.makeText(ctx, "Firebase error: ${e.message}", Toast.LENGTH_LONG).show() }
                }
        } catch (e: Exception) {
            Log.e("FirebaseSync", "Error saving project to Firebase", e)
        }
    }

    private fun saveTaskToFirebase(task: Task, context: Context? = null) {
        try {
            val map = mapOf(
                "id" to task.id,
                "projectId" to task.projectId,
                "title" to task.title,
                "description" to task.description,
                "dueDate" to task.dueDate.toString(),
                "priority" to task.priority.name,
                "status" to task.status.name,
                "completedAt" to (task.completedAt?.toString() ?: ""),
            )
            val owner = projectById(task.projectId)?.ownerName ?: currentUserName
            val studentDoc = firestore.collection("students").document(owner)
            studentDoc.set(mapOf("studentName" to owner, "role" to "Student"))
            studentDoc.collection("tasks").document(task.id).set(map)
                .addOnSuccessListener {
                    Log.d("FirebaseSync", "Task saved to Firebase: ${task.id}")
                    context?.let { ctx -> Toast.makeText(ctx, "Firebase: Task synced!", Toast.LENGTH_SHORT).show() }
                }
                .addOnFailureListener { e ->
                    Log.e("FirebaseSync", "Failed to save task to Firebase", e)
                    context?.let { ctx -> Toast.makeText(ctx, "Firebase error: ${e.message}", Toast.LENGTH_LONG).show() }
                }
        } catch (e: Exception) {
            Log.e("FirebaseSync", "Error saving task to Firebase", e)
        }
    }

    private fun saveRemarkToFirebase(remark: Remark, context: Context? = null) {
        try {
            val map = mapOf(
                "id" to remark.id,
                "projectId" to remark.projectId,
                "instructorName" to remark.instructorName,
                "message" to remark.message,
            )
            // Organized hierarchy: teachers -> {TeacherName} -> remarks -> {remarkId}
            val teacherDoc = firestore.collection("teachers").document(remark.instructorName)
            teacherDoc.set(mapOf("instructorName" to remark.instructorName, "role" to "Instructor"))
            teacherDoc.collection("remarks").document(remark.id).set(map)
                .addOnSuccessListener {
                    Log.d("FirebaseSync", "Remark saved to Firebase: ${remark.id}")
                    context?.let { ctx -> Toast.makeText(ctx, "Firebase: Remark synced!", Toast.LENGTH_SHORT).show() }
                }
                .addOnFailureListener { e ->
                    Log.e("FirebaseSync", "Failed to save remark to Firebase", e)
                    context?.let { ctx -> Toast.makeText(ctx, "Firebase error: ${e.message}", Toast.LENGTH_LONG).show() }
                }

            // Also save to top-level "remarks" collection so remarks are guaranteed to sync
            firestore.collection("remarks").document(remark.id).set(map)
        } catch (e: Exception) {
            Log.e("FirebaseSync", "Error saving remark to Firebase", e)
        }
    }

    private fun deleteProjectFromFirebase(id: String, context: Context? = null) {
        try {
            val owner = projectById(id)?.ownerName ?: currentUserName
            firestore.collection("students").document(owner).collection("projects").document(id).delete()
                .addOnSuccessListener {
                    Log.d("FirebaseSync", "Project deleted from Firebase: $id")
                    context?.let { ctx -> Toast.makeText(ctx, "Firebase: Project deleted!", Toast.LENGTH_SHORT).show() }
                }
                .addOnFailureListener { e ->
                    Log.e("FirebaseSync", "Failed to delete project from Firebase", e)
                    context?.let { ctx -> Toast.makeText(ctx, "Firebase error: ${e.message}", Toast.LENGTH_LONG).show() }
                }
        } catch (e: Exception) {
            Log.e("FirebaseSync", "Error deleting project from Firebase", e)
        }
    }

    // --- FIREBASE READ (RETRIEVE) OPERATIONS ---
    fun syncFromFirebase(onComplete: (() -> Unit)? = null) {
        try {
            firestore.collection("Users").get()
                .addOnSuccessListener { snapshot ->
                    val fetchedUsers = snapshot.documents.mapNotNull { doc ->
                        try {
                            User(
                                identifier = doc.getString("identifier") ?: doc.id,
                                password = doc.getString("password") ?: "",
                                role = doc.getString("role") ?: "Student",
                                displayName = doc.getString("displayName") ?: "Student",
                            )
                        } catch (_: Exception) { null }
                    }
                    fetchedUsers.forEach { u ->
                        val idx = users.indexOfFirst { it.identifier.equals(u.identifier, ignoreCase = true) }
                        if (idx >= 0) users[idx] = u else users.add(u)
                    }
                }
                .addOnFailureListener { e -> Log.e("FirebaseSync", "Failed to fetch Users from Firebase", e) }

            // Helper to process and add fetched projects
            val processProjects: (List<Project>) -> Unit = { fetched ->
                if (fetched.isNotEmpty()) {
                    fetched.forEach { remote ->
                        val idx = projects.indexOfFirst { it.id == remote.id }
                        if (idx >= 0) projects[idx] = remote else projects.add(remote)
                        remote.adviser?.let { adviser ->
                            if (!adviserNames.contains(adviser)) adviserNames.add(adviser)
                        }
                        if (remote.ownerName.isNotBlank() && !studentNames.contains(remote.ownerName)) {
                            studentNames.add(remote.ownerName)
                        }
                    }
                    onComplete?.invoke()
                }
            }

            val projectParser: (QuerySnapshot) -> List<Project> = { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    try {
                        Project(
                            id = doc.getString("id") ?: doc.id,
                            title = doc.getString("title") ?: "",
                            course = doc.getString("course") ?: "",
                            description = doc.getString("description") ?: "",
                            dueDate = LocalDate.parse(doc.getString("dueDate")),
                            adviser = doc.getString("adviser").takeIf { !it.isNullOrEmpty() },
                            ownerName = doc.getString("ownerName") ?: "Student",
                        )
                    } catch (_: Exception) { null }
                }
            }

            firestore.collectionGroup("projects").get()
                .addOnSuccessListener { snapshot -> processProjects(projectParser(snapshot)) }
                .addOnFailureListener { e -> Log.e("FirebaseSync", "Failed to fetch projects from Firebase", e) }

            firestore.collectionGroup("user_projects").get()
                .addOnSuccessListener { snapshot -> processProjects(projectParser(snapshot)) }

            val taskParser: (QuerySnapshot) -> List<Task> = { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    try {
                        Task(
                            id = doc.getString("id") ?: doc.id,
                            projectId = doc.getString("projectId") ?: "",
                            title = doc.getString("title") ?: "",
                            description = doc.getString("description") ?: "",
                            dueDate = LocalDate.parse(doc.getString("dueDate")),
                            priority = Priority.valueOf(doc.getString("priority") ?: "MEDIUM"),
                            status = TaskStatus.valueOf(doc.getString("status") ?: "NOT_STARTED"),
                            completedAt = doc.getString("completedAt").takeIf { !it.isNullOrEmpty() }?.let { LocalDate.parse(it) },
                        )
                    } catch (_: Exception) { null }
                }
            }

            val processTasks: (List<Task>) -> Unit = { fetchedTasks ->
                fetchedTasks.forEach { remote ->
                    val idx = tasks.indexOfFirst { it.id == remote.id }
                    if (idx >= 0) tasks[idx] = remote else tasks.add(remote)
                }
            }

            firestore.collectionGroup("tasks").get()
                .addOnSuccessListener { snapshot -> processTasks(taskParser(snapshot)) }
                .addOnFailureListener { e -> Log.e("FirebaseSync", "Failed to fetch tasks from Firebase", e) }

            firestore.collectionGroup("user_tasks").get()
                .addOnSuccessListener { snapshot -> processTasks(taskParser(snapshot)) }

            // Fetch from both collectionGroup AND top-level remarks collection for reliability
            firestore.collectionGroup("remarks").get()
                .addOnSuccessListener { snapshot ->
                    val fetchedRemarks = snapshot.documents.mapNotNull { doc ->
                        try {
                            Remark(
                                id = doc.getString("id") ?: doc.id,
                                projectId = doc.getString("projectId") ?: "",
                                instructorName = doc.getString("instructorName") ?: "",
                                message = doc.getString("message") ?: "",
                            )
                        } catch (_: Exception) { null }
                    }
                    fetchedRemarks.forEach { remote ->
                        val idx = remarks.indexOfFirst { it.id == remote.id }
                        if (idx >= 0) remarks[idx] = remote else remarks.add(remote)
                    }
                }
                .addOnFailureListener { e -> Log.e("FirebaseSync", "Failed to fetch remarks group from Firebase", e) }

            firestore.collection("remarks").get()
                .addOnSuccessListener { snapshot ->
                    val fetchedRemarks = snapshot.documents.mapNotNull { doc ->
                        try {
                            Remark(
                                id = doc.getString("id") ?: doc.id,
                                projectId = doc.getString("projectId") ?: "",
                                instructorName = doc.getString("instructorName") ?: "",
                                message = doc.getString("message") ?: "",
                            )
                        } catch (_: Exception) { null }
                    }
                    fetchedRemarks.forEach { remote ->
                        val idx = remarks.indexOfFirst { it.id == remote.id }
                        if (idx >= 0) remarks[idx] = remote else remarks.add(remote)
                    }
                }
                .addOnFailureListener { e -> Log.e("FirebaseSync", "Failed to fetch remarks from Firebase", e) }
        } catch (e: Exception) {
            Log.e("FirebaseSync", "Error syncing from Firebase", e)
        }
    }

    private fun User.toJson() = JSONObject().apply {
        put("identifier", identifier)
        put("password", password)
        put("role", role)
        put("displayName", displayName)
    }

    private fun userFromJson(json: JSONObject) = User(
        identifier = json.getString("identifier"),
        password = json.getString("password"),
        role = json.getString("role"),
        displayName = json.getString("displayName"),
    )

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
