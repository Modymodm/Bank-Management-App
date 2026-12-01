package com.example.smartbank.ui.auth

import android.content.Intent
import android.os.Bundle
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.smartbank.R
import com.example.smartbank.data.BankDb
import com.example.smartbank.data.Session
import com.example.smartbank.ui.dashboard.DashboardActivity
import com.example.smartbank.util.Validator
import com.example.smartbank.util.applySystemBarsPadding
import com.example.smartbank.util.clean
import com.example.smartbank.util.hideKeyboard
import com.example.smartbank.util.toast

/** Launcher screen. Skips straight to the dashboard if the user chose "Remember me". */
class LoginActivity : AppCompatActivity() {

    private val db by lazy { BankDb.get(this) }
    private var passwordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val saved = Session.current(this)
        if (saved != null && db.getUser(saved) != null) {
            openDashboard()
            return
        }

        enableEdgeToEdge()
        setContentView(R.layout.activity_login)
        findViewById<View>(R.id.screenRoot).applySystemBarsPadding()

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val toggle = findViewById<TextView>(R.id.btnTogglePassword)

        toggle.setOnClickListener {
            passwordVisible = !passwordVisible
            etPassword.transformationMethod = if (passwordVisible) null else PasswordTransformationMethod.getInstance()
            toggle.text = if (passwordVisible) "Hide" else "Show"
            etPassword.setSelection(etPassword.text.length)
        }

        findViewById<View>(R.id.btnLogin).setOnClickListener {
            hideKeyboard()
            val email = etEmail.clean()
            val password = etPassword.text.toString()
            when {
                !Validator.isEmail(email) -> etEmail.error = "Enter a valid email"
                password.isEmpty() -> etPassword.error = "Enter your password"
                else -> {
                    val user = db.login(email, password)
                    if (user == null) {
                        toast("Wrong email or password")
                    } else {
                        Session.start(this, user.email, findViewById<CheckBox>(R.id.cbRemember).isChecked)
                        openDashboard()
                    }
                }
            }
        }

        findViewById<View>(R.id.btnGoSignUp).setOnClickListener {
            startActivity(Intent(this, SignUpActivity::class.java))
        }
    }

    private fun openDashboard() {
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }
}
