package com.example.projecttracker

import android.content.Intent
import android.os.Bundle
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
            SampleData.isInstructor = isInstructor

            val displayName = if (input.contains("@")) {
                input.substringBefore("@").replaceFirstChar { it.uppercase() }
            } else {
                input.replaceFirstChar { it.uppercase() }
            }

            if (isInstructor) {
                val instructorTitle = if (displayName.startsWith("Prof.", ignoreCase = true) || displayName.startsWith("Dr.", ignoreCase = true)) {
                    displayName
                } else {
                    "Prof. $displayName"
                }
                SampleData.INSTRUCTOR_NAME = instructorTitle
                SampleData.currentUserName = instructorTitle
                SampleData.addAdviserName(instructorTitle, this)
            } else {
                SampleData.currentUserName = displayName
            }

            // Attempt Firebase Auth sign-in if email format is used
            if (input.contains("@")) {
                try {
                    auth.signInWithEmailAndPassword(input, pw)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                Toast.makeText(this, "Firebase Auth: Signed in as ${auth.currentUser?.email}", Toast.LENGTH_SHORT).show()
                            }
                        }
                } catch (_: Exception) {
                    // Fallback to local session
                }
            }

            val target = if (isInstructor) AdviseeListActivity::class.java else MainActivity::class.java
            startActivity(Intent(this, target))
            finish()
        }
    }
}
