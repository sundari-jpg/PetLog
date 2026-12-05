package com.example.petlog

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()

        etEmail = findViewById(R.id.etLoginEmail)
        etPassword = findViewById(R.id.etLoginPassword)
        btnLogin = findViewById(R.id.btnLogin)

        val tvGoRegister = findViewById<android.widget.TextView>(
            R.id.tvGoRegister
        )

        btnLogin.setOnClickListener {
            loginUser()
        }

        tvGoRegister.setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }
    }

    private fun loginUser() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        if (email.isBlank()) {
            etEmail.error = getString(R.string.login_error_email_required)
            etEmail.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = getString(R.string.login_error_email_invalid)
            etEmail.requestFocus()
            return
        }

        if (password.isBlank()) {
            etPassword.error = getString(R.string.login_error_password_required)
            etPassword.requestFocus()
            return
        }

        btnLogin.isEnabled = false
        btnLogin.text = getString(R.string.login_processing)

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->

                btnLogin.isEnabled = true
                btnLogin.text = getString(R.string.login_button)

                if (task.isSuccessful) {
                    Toast.makeText(
                        this,
                        getString(R.string.login_success),
                        Toast.LENGTH_SHORT
                    ).show()

                    openDashboard()

                } else {
                    val message = when (task.exception) {
                        is FirebaseNetworkException ->
                            getString(R.string.login_error_network)

                        is FirebaseAuthInvalidUserException ->
                            getString(R.string.login_error_user_not_found)

                        is FirebaseAuthInvalidCredentialsException ->
                            getString(R.string.login_error_credentials)

                        else ->
                            getString(R.string.login_error_general)
                    }

                    Toast.makeText(
                        this,
                        message,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun openDashboard() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }

    override fun onStart() {
        super.onStart()

        if (::auth.isInitialized && auth.currentUser != null) {
            openDashboard()
        }
    }
}
