package com.example.smartbank.ui.transactions

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.smartbank.R
import com.example.smartbank.data.BankDb
import com.example.smartbank.data.Session
import com.example.smartbank.util.Money
import com.example.smartbank.util.Validator
import com.example.smartbank.util.applySystemBarsPadding
import com.example.smartbank.util.clean
import com.example.smartbank.util.hideKeyboard
import com.example.smartbank.util.setupTopBar
import com.example.smartbank.util.toast

/** Shows the user's payment details so others can send money, plus a demo "add funds" button. */
class ReceiveMoneyActivity : AppCompatActivity() {

    private val db by lazy { BankDb.get(this) }
    private var email = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val current = Session.current(this)
        val user = current?.let { db.getUser(it) }
        if (user == null) {
            finish()
            return
        }
        email = user.email

        enableEdgeToEdge()
        setContentView(R.layout.activity_receive_money)
        findViewById<View>(R.id.screenRoot).applySystemBarsPadding()
        setupTopBar("Demo Receive Money")

        findViewById<TextView>(R.id.tvName).text = user.name
        findViewById<TextView>(R.id.tvEmail).text = user.email
        findViewById<TextView>(R.id.tvPhone).text = user.phone

        findViewById<View>(R.id.btnCopyEmail).setOnClickListener { copy("Email", user.email) }
        findViewById<View>(R.id.btnCopyPhone).setOnClickListener { copy("Mobile", user.phone) }
        findViewById<View>(R.id.btnShare).setOnClickListener {
            val text = "Send me money on Smart Bank:\nEmail: ${user.email}\nMobile: ${user.phone}"
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            startActivity(Intent.createChooser(send, "Share payment details"))
        }

        val etFunds = findViewById<EditText>(R.id.etFunds)
        findViewById<View>(R.id.btnAddFunds).setOnClickListener {
            hideKeyboard()
            val amount = Money.parse(etFunds.text.toString())
            if (amount == null || !Validator.isValidAmount(amount)) {
                etFunds.error = "Enter a valid amount"
            } else {
                val added = db.deposit(email, amount)
                if (added) {
                    etFunds.text.clear()
                    showBalance()
                    toast("Demo funds added locally — no real money")
                } else toast("Could not add demo funds")
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (email.isNotEmpty()) showBalance()
    }

    private fun showBalance() {
        findViewById<TextView>(R.id.tvBalance).text = "Current demo balance: ${Money.format(db.balance(email))}"
    }

    private fun copy(label: String, value: String) {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, value))
        toast("$label copied")
    }
}
