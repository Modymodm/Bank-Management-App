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

/** Device-local demo transfer. It never calls a payment provider or banking backend. */
class SendMoneyActivity : AppCompatActivity() {
    private val db by lazy { BankDb.get(this) }
    private var email = ""
    private lateinit var etRecipient: EditText
    private lateinit var etAmount: EditText
    private lateinit var etNote: EditText
    private lateinit var sendButton: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        email = Session.current(this) ?: run { finish(); return }
        enableEdgeToEdge()
        setContentView(R.layout.activity_send_money)
        findViewById<View>(R.id.screenRoot).applySystemBarsPadding()
        setupTopBar("Demo Send Money")
        findViewById<TextView>(R.id.tvAvailable).text = "Available demo balance: ${Money.format(db.balance(email))}"
        etRecipient = findViewById(R.id.etRecipient)
        etAmount = findViewById(R.id.etAmount)
        etNote = findViewById(R.id.etNote)
        sendButton = findViewById(R.id.btnConfirmSend)
        sendButton.setOnClickListener { onSendClicked() }
    }

    override fun onResume() {
        super.onResume()
        if (::sendButton.isInitialized) findViewById<TextView>(R.id.tvAvailable).text = "Available demo balance: ${Money.format(db.balance(email))}"
    }

    private fun onSendClicked() {
        hideKeyboard()
        val recipient = etRecipient.clean().trim()
        val amount = Money.parse(etAmount.text.toString())
        when {
            recipient.isBlank() -> etRecipient.error = "Enter a registered demo email or mobile number on this device"
            amount == null || !Validator.isValidAmount(amount) -> etAmount.error = "Enter a valid amount"
            else -> {
                val receiver = db.findUser(recipient)
                if (receiver == null) { etRecipient.error = "Demo recipient not found on this device"; return }
                if (receiver.email == email) { etRecipient.error = "You cannot send money to yourself"; return }
                confirm(receiver.name, receiver.email, recipient, amount)
            }
        }
    }

    private fun confirm(name: String, recipientEmail: String, recipientIdentifier: String, amount: Long) {
        val password = EditText(this).apply { hint = "Your app password"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
        val pad = (20 * resources.displayMetrics.density).toInt()
        val box = FrameLayout(this).apply { setPadding(pad, pad / 2, pad, 0); addView(password) }
        AlertDialog.Builder(this).setTitle("Confirm demo transfer")
            .setMessage("This is a local simulation only. Send ${Money.format(amount)} to $name ($recipientEmail)?")
            .setView(box).setNegativeButton("Cancel", null)
            .setPositiveButton("Simulate transfer") { _, _ ->
                if (!db.verifyPassword(email, password.text.toString())) { toast("Wrong password") } else {
                    when (val result = db.transfer(email, recipientIdentifier, amount, etNote.clean())) {
                        is TransferResult.Failure -> toast(result.message)
                        is TransferResult.Success -> showReceipt(result.reference, result.time, result.receiverName, amount)
                    }
                }
            }.show()
    }

    private fun showReceipt(reference: Long, time: Long, receiverName: String, amount: Long) {
        val date = SimpleDateFormat("MMM d, yyyy · hh:mm a", Locale.US).format(Date(time))
        AlertDialog.Builder(this).setTitle("Demo transfer completed")
            .setMessage("SIMULATION ONLY\nAmount: ${Money.format(amount)}\nTo: $receiverName\nDate: $date\nReference: DEMO-$reference")
            .setCancelable(false).setPositiveButton("Done") { _, _ -> finish() }.show()
    }
}
