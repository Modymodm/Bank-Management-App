package com.example.smartbank.ui.balance

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.smartbank.R
import com.example.smartbank.data.BankDb
import com.example.smartbank.data.Session
import com.example.smartbank.domain.Statement
import com.example.smartbank.domain.buildStatement
import com.example.smartbank.ui.transactions.TxBinder
import com.example.smartbank.util.Money
import com.example.smartbank.util.applySystemBarsPadding
import com.example.smartbank.util.setupTopBar
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Account statement: summary, running balance per movement, period filter and sharing as text. */
class StatementActivity : AppCompatActivity() {

    private var email = ""
    private var months = 0 // 0 = all time, 1 = this month, 3 = last three months
    private lateinit var statement: Statement

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        email = Session.current(this) ?: return finish()
        enableEdgeToEdge()
        setContentView(R.layout.activity_statement)
        findViewById<View>(R.id.screenRoot).applySystemBarsPadding()
        setupTopBar("Account Statement")

        mapOf(R.id.chipAll to 0, R.id.chipMonth to 1, R.id.chipQuarter to 3).forEach { (id, value) ->
            findViewById<View>(id).setOnClickListener {
                months = value
                render()
            }
        }
        findViewById<View>(R.id.chipShare).setOnClickListener { share() }
    }

    override fun onResume() {
        super.onResume()
        if (email.isNotEmpty()) render()
    }

    private fun periodStart(): Long = if (months == 0) 0L else Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, -(months - 1))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun summary() = "Opening balance: ${Money.format(statement.opening)}\n" +
        "Money in: ${Money.format(statement.totalIn)}\n" +
        "Money out: ${Money.format(statement.totalOut)}\n" +
        "Current balance: ${Money.format(statement.closing)}"

    private fun render() {
        val db = BankDb.get(this)
        statement = buildStatement(db.balance(email), db.transactions(email), periodStart())

        mapOf(R.id.chipAll to 0, R.id.chipMonth to 1, R.id.chipQuarter to 3).forEach { (id, value) ->
            findViewById<View>(id).setBackgroundResource(
                if (value == months) R.drawable.bg_button else R.drawable.bg_search
            )
        }
        findViewById<TextView>(R.id.tvSummary).text = summary()
        findViewById<View>(R.id.tvEmpty).visibility = if (statement.lines.isEmpty()) View.VISIBLE else View.GONE

        val list = findViewById<LinearLayout>(R.id.txList)
        list.removeAllViews()
        statement.lines.forEach { (tx, after) ->
            val row = LayoutInflater.from(this).inflate(R.layout.item_transaction, list, false)
            TxBinder.bind(row, tx)
            row.findViewById<TextView>(R.id.txDate).append("\nBalance: ${Money.format(after)}")
            list.addView(row)
        }
    }

    private fun share() {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val rows = statement.lines.joinToString("\n") { (tx, after) ->
            "${date.format(Date(tx.time))} | ${tx.type} | ${Money.format(tx.signedAmount)} | ${Money.format(after)}"
        }
        val intent = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Account statement - $email\n${summary()}\n\n$rows")
        startActivity(Intent.createChooser(intent, "Share statement"))
    }
}
