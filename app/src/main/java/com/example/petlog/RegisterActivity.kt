package com.example.petlog

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.userProfileChangeRequest

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    private lateinit var etName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etConfirmPassword: TextInputEditText
    private lateinit var btnRegister: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()

        etName = findViewById(R.id.etRegisterName)
        etEmail = findViewById(R.id.etRegisterEmail)
        etPassword = findViewById(R.id.etRegisterPassword)
        etConfirmPassword = findViewById(
            R.id.etRegisterConfirmPassword
        )
        btnRegister = findViewById(R.id.btnRegister)

        val tvGoLogin = findViewById<TextView>(R.id.tvGoLogin)

        btnRegister.setOnClickListener {
            registerUser()
        }

        tvGoLogin.setOnClickListener {
            finish()
        }
    }

    private fun registerUser() {
        val name = etName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()

        if (name.isBlank()) {
            etName.error = getString(R.string.register_error_name)
            etName.requestFocus()
            return
        }

        if (email.isBlank()) {
            etEmail.error = getString(R.string.register_error_email_required)
            etEmail.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = getString(R.string.register_error_email_invalid)
            etEmail.requestFocus()
            return
        }

        if (password.isBlank()) {
            etPassword.error = getString(R.string.register_error_password_required)
            etPassword.requestFocus()
            return
        }

        if (password.length < 6) {
            etPassword.error = getString(R.string.register_error_password_length)
            etPassword.requestFocus()
            return
        }

        if (confirmPassword.isBlank()) {
            etConfirmPassword.error =
                getString(R.string.register_error_confirm_required)
            etConfirmPassword.requestFocus()
            return
        }

        if (password != confirmPassword) {
            etConfirmPassword.error =
                getString(R.string.register_error_password_mismatch)
            etConfirmPassword.requestFocus()
            return
        }

        btnRegister.isEnabled = false
        btnRegister.text = getString(R.string.register_processing)

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->

                if (task.isSuccessful) {
                    val user = auth.currentUser

                    if (user == null) {
                        finishLoading()

                        Toast.makeText(
                            this,
                            getString(R.string.register_error_session),
                            Toast.LENGTH_LONG
                        ).show()
                        return@addOnCompleteListener
                    }

                    val profileUpdates = userProfileChangeRequest {
                        displayName = name
                    }

                    user.updateProfile(profileUpdates)
                        .addOnCompleteListener {

                            finishLoading()

                            Toast.makeText(
                                this,
                                getString(R.string.register_success, name),
                                Toast.LENGTH_LONG
                            ).show()

                            openDashboard()
                        }

                } else {
                    finishLoading()

                    val message = when (task.exception) {
                        is FirebaseNetworkException ->
                            getString(R.string.register_error_network)

                        is FirebaseAuthUserCollisionException ->
                            getString(R.string.register_error_email_used)

                        is FirebaseAuthWeakPasswordException ->
                            getString(R.string.register_error_weak_password)

                        is FirebaseAuthInvalidCredentialsException ->
                            getString(R.string.register_error_email_invalid)

                        else ->
                            getString(R.string.register_error_general)
                    }

                    Toast.makeText(
                        this,
                        message,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun finishLoading() {
        btnRegister.isEnabled = true
        btnRegister.text = getString(R.string.register_button)
    }

    private fun openDashboard() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }
}
