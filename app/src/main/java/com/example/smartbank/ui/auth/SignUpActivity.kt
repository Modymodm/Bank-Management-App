package com.example.smartbank.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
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
import com.example.smartbank.util.setupTopBar
import com.example.smartbank.util.toast

/** Creates a new account, then logs the user in. */
class SignUpActivity : AppCompatActivity() {

    private val db by lazy { BankDb.get(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_signup)
        findViewById<View>(R.id.screenRoot).applySystemBarsPadding()
        setupTopBar("Create Account")

        val etName = findViewById<EditText>(R.id.etName)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPhone = findViewById<EditText>(R.id.etPhone)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val etConfirm = findViewById<EditText>(R.id.etConfirm)

        findViewById<View>(R.id.btnCreate).setOnClickListener {
            hideKeyboard()
            val password = etPassword.text.toString()
            when {
                !Validator.isName(etName.clean()) -> etName.error = "Enter your full name"
                !Validator.isEmail(etEmail.clean()) -> etEmail.error = "Enter a valid email"
                !Validator.isMobile(etPhone.clean()) -> etPhone.error = "Enter a valid Egyptian mobile (01XXXXXXXXX)"
                !Validator.isPassword(password) ->
                    etPassword.error = "At least ${Validator.MIN_PASSWORD_LENGTH} characters"
                password != etConfirm.text.toString() -> etConfirm.error = "Passwords do not match"
                else -> {
                    val error = db.register(etName.clean(), etEmail.clean(), etPhone.clean(), password)
                    if (error != null) {
                        toast(error)
                    } else {
                        Session.start(this, etEmail.clean().lowercase(), true)
                        startActivity(
                            Intent(this, DashboardActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                    }
                }
            }
        }
    }
}
