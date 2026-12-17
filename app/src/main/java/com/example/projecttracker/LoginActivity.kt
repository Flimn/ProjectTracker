package com.example.projecttracker

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.projecttracker.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {
    private lateinit var b: ActivityLoginBinding
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SampleData.initData(this)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        title = getString(R.string.login)

        // Switch UI mode when role toggle button changes
        b.toggleRole.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                if (checkedId == R.id.btnInstructorRole) {
                    b.tvPortalTitle.text = getString(R.string.instructor_login_title)
                    b.etIdentifier.hint = getString(R.string.instructor_username_hint)
                    b.btnLogin.text = getString(R.string.login_as_instructor)
                } else {
                    b.tvPortalTitle.text = getString(R.string.student_login_title)
                    b.etIdentifier.hint = getString(R.string.student_username_hint)
                    b.btnLogin.text = getString(R.string.login_as_student)
                }
            }
        }

        b.btnLogin.setOnClickListener {
            val input = b.etIdentifier.text.toString().trim()
            val pw = b.etPassword.text.toString()

            if (input.length < 2) {
                b.etIdentifier.error = getString(R.string.enter_name_error)
                return@setOnClickListener
            }
            if (pw.length < 3) {
                b.etPassword.error = "At least 3 characters"
                return@setOnClickListener
            }

            val isInstructor = b.toggleRole.checkedButtonId == R.id.btnInstructorRole
            val role = if (isInstructor) "Instructor" else "Student"
            val identifierKey = input.lowercase()

            val displayName = if (isInstructor) {
                if (input.startsWith("Prof.", ignoreCase = true) || input.startsWith("Dr.", ignoreCase = true)) {
                    input
                } else {
                    "Prof. ${input.replaceFirstChar { it.uppercase() }}"
                }
            } else {
                if (input.contains("@")) {
                    input.substringBefore("@").replaceFirstChar { it.uppercase() }
                } else {
                    input.replaceFirstChar { it.uppercase() }
                }
            }

            // Check if user already exists
            val existingUser = SampleData.findUser(identifierKey)
            if (existingUser != null) {
                // Check if role matches selected portal
                if (existingUser.role != role) {
                    val roleErrMsg = "Account registered as a ${existingUser.role}"
                    b.etIdentifier.error = roleErrMsg
                    Toast.makeText(
                        this,
                        "This account is registered as a ${existingUser.role}. Please switch to the ${existingUser.role} Portal.",
                        Toast.LENGTH_LONG,
                    ).show()
                    return@setOnClickListener
                }
                // Validate password
                if (existingUser.password != pw) {
                    b.etPassword.error = "Incorrect password for this user"
                    Toast.makeText(this, "Incorrect password for $displayName", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                SampleData.isInstructor = (existingUser.role == "Instructor")
                SampleData.currentUserName = existingUser.displayName
                if (SampleData.isInstructor) {
                    SampleData.INSTRUCTOR_NAME = existingUser.displayName
                    SampleData.addAdviserName(existingUser.displayName, this)
                } else {
                    SampleData.addStudentName(existingUser.displayName, this)
                }
            } else {
                // Register NEW user with password
                val newUser = User(
                    identifier = identifierKey,
                    password = pw,
                    role = role,
                    displayName = displayName,
                )
                SampleData.registerUser(newUser, this)
                SampleData.isInstructor = isInstructor
                SampleData.currentUserName = displayName
                if (isInstructor) {
                    SampleData.INSTRUCTOR_NAME = displayName
                    SampleData.addAdviserName(displayName, this)
                } else {
                    SampleData.addStudentName(displayName, this)
                }
                Toast.makeText(this, "New $role account created for $displayName", Toast.LENGTH_SHORT).show()
            }

            // Attempt Firebase Auth sign-in or anonymous sign-in to satisfy Firestore auth rules
            try {
                if (input.contains("@")) {
                    auth.signInWithEmailAndPassword(input, pw)
                        .addOnCompleteListener { task ->
                            if (!task.isSuccessful) {
                                auth.createUserWithEmailAndPassword(input, pw)
                                    .addOnFailureListener {
                                        auth.signInAnonymously()
                                    }
                            }
                        }
                } else {
                    if (auth.currentUser == null) {
                        auth.signInAnonymously()
                    }
                }
            } catch (e: Exception) {
                Log.e("LoginActivity", "Firebase Auth exception", e)
            }

            val target = if (SampleData.isInstructor) AdviseeListActivity::class.java else MainActivity::class.java
            startActivity(Intent(this, target))
            finish()
        }
    }
}
