package com.example.projecttracker

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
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

        b.btnLogin.setOnClickListener {
            val email = b.etEmail.text.toString().trim()
            val pw = b.etPassword.text.toString()
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                b.etEmail.error = "Enter a valid email"; return@setOnClickListener
            }
            if (pw.length < 6) {
                b.etPassword.error = "At least 6 characters"; return@setOnClickListener
            }
            // Role selection simulation
            val instructor = b.rbInstructor.isChecked
            SampleData.isInstructor = instructor
            SampleData.currentUserName = if (instructor) SampleData.INSTRUCTOR_NAME
            else email.substringBefore("@").replaceFirstChar { it.uppercase() }

            // Attempt Firebase Auth sign-in if connected
            try {
                auth.signInWithEmailAndPassword(email, pw)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            Toast.makeText(this, "Firebase Auth: Signed in as ${auth.currentUser?.email}", Toast.LENGTH_SHORT).show()
                        }
                    }
            } catch (_: Exception) {
                // Graceful fallback to local session
            }

            val target = if (instructor) AdviseeListActivity::class.java else MainActivity::class.java
            startActivity(Intent(this, target))
            finish()
        }
    }
}
