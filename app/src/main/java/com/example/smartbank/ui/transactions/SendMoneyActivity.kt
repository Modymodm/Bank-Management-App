package com.example.smartbank.ui.transactions

import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.smartbank.R
import com.example.smartbank.data.BankDb
import com.example.smartbank.data.Session
import com.example.smartbank.data.TransferResult
import com.example.smartbank.data.User
import com.example.smartbank.util.Money
import com.example.smartbank.util.Validator
import com.example.smartbank.util.applySystemBarsPadding
import com.example.smartbank.util.clean
import com.example.smartbank.util.hideKeyboard
import com.example.smartbank.util.setupTopBar
import com.example.smartbank.util.toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Send money to another Smart Bank user by email or mobile number (InstaPay-style flow). */
class SendMoneyActivity : AppCompatActivity() {

    private val db by lazy { BankDb.get(this) }
    private var email = ""

    private lateinit var etRecipient: EditText
    private lateinit var etAmount: EditText
    private lateinit var etNote: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val current = Session.current(this)
        if (current == null) {
            finish()
            return
        }
        email = current

        enableEdgeToEdge()
        setContentView(R.layout.activity_send_money)
        findViewById<View>(R.id.screenRoot).applySystemBarsPadding()
        setupTopBar("Send Money")

        etRecipient = findViewById(R.id.etRecipient)
        etAmount = findViewById(R.id.etAmount)
        etNote = findViewById(R.id.etNote)
        findViewById<View>(R.id.btnConfirmSend).setOnClickListener { onSendClicked() }
    }

    override fun onResume() {
        super.onResume()
        if (email.isNotEmpty()) {
            findViewById<TextView>(R.id.tvAvailable).text = Money.format(db.balance(email))
        }
    }

    private fun onSendClicked() {
        hideKeyboard()
        val receiver = db.findUser(etRecipient.clean())
        val amount = Money.parse(etAmount.text.toString())

        when {
            etRecipient.clean().isEmpty() -> etRecipient.error = "Enter an email or mobile number"
            receiver == null -> etRecipient.error = "No account found"
            receiver.email == email -> etRecipient.error = "You cannot send money to yourself"
            amount == null || !Validator.isValidAmount(amount) -> etAmount.error = "Enter a valid amount"
            !Validator.canAfford(db.balance(email), amount) -> etAmount.error = "Insufficient balance"
            else -> confirm(receiver, amount)
        }
    }

    /** Asks for the account password before any money moves. */
    private fun confirm(receiver: User, amount: Long) {
        val input = EditText(this).apply {
            hint = "Enter your password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val pad = (20 * resources.displayMetrics.density).toInt()
        val box = FrameLayout(this).apply {
            setPadding(pad, pad / 2, pad, 0)
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle("Confirm transfer")
            .setMessage("Send ${Money.format(amount)} to ${receiver.name}?")
            .setView(box)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Send") { _, _ -> execute(receiver, amount, input.text.toString()) }
            .show()
    }

    private fun execute(receiver: User, amount: Long, password: String) {
        if (!db.verifyPassword(email, password)) {
            toast("Wrong password")
            return
        }
        when (val result = db.transfer(email, receiver.email, amount, etNote.clean())) {
            is TransferResult.Success -> showReceipt(result, amount)
            is TransferResult.Failure -> toast(result.message)
        }
    }

    private fun showReceipt(result: TransferResult.Success, amount: Long) {
        val date = SimpleDateFormat("MMM d, yyyy · hh:mm a", Locale.US).format(Date(result.time))
        AlertDialog.Builder(this)
            .setTitle("Transfer successful")
            .setMessage(
                "Amount: ${Money.format(amount)}\nTo: ${result.receiverName}\nDate: $date\nReference: #${result.reference}"
            )
            .setCancelable(false)
            .setPositiveButton("Done") { _, _ -> finish() }
            .show()
    }
}
