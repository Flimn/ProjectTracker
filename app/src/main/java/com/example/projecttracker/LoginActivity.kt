package com.example.projecttracker

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import androidx.appcompat.app.AppCompatActivity
import com.example.projecttracker.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {
    private lateinit var b: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        title = "Login"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        b.btnLogin.setOnClickListener {
            val email = b.etEmail.text.toString().trim()
            val pw = b.etPassword.text.toString()
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                b.etEmail.error = "Enter a valid email"; return@setOnClickListener
            }
            if (pw.length < 6) {
                b.etPassword.error = "At least 6 characters"; return@setOnClickListener
            }
            // Phase 1: role selector simulates role-based paths (no Firebase yet)
            val instructor = b.rbInstructor.isChecked
            SampleData.isInstructor = instructor
            SampleData.currentUserName = if (instructor) SampleData.INSTRUCTOR_NAME
            else email.substringBefore("@").replaceFirstChar { it.uppercase() }

            val target = if (instructor) AdviseeListActivity::class.java else MainActivity::class.java
            startActivity(Intent(this, target))
            finish() // back from the home screen must not return to Login
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
