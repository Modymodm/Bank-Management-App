package com.example.smartbank.ui.dashboard

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.smartbank.data.BankDb
import com.example.smartbank.data.Session
import com.example.smartbank.data.TxType
import com.example.smartbank.util.Money
import com.example.smartbank.util.toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow

/** Functional local-only dashboard tools. All values are explicitly simulations. */
class DemoToolsActivity : AppCompatActivity() {
    private val navy = Color.rgb(7, 18, 47)
    private val panel = Color.rgb(18, 41, 94)
    private val muted = Color.rgb(169, 184, 217)
    private val white = Color.WHITE
    private val accent = Color.rgb(41, 182, 246)
    private val prefs by lazy { getSharedPreferences("smartbank_demo_settings", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val email = Session.current(this) ?: run { finish(); return }
        when (intent.getStringExtra(EXTRA_MODE)) {
            MODE_NOTIFICATIONS -> showNotifications(email)
            MODE_RATES -> showRates()
            MODE_INSTALLMENTS -> showInstallments()
            MODE_SETTINGS -> showSettings(email)
            else -> showNotifications(email)
        }
    }

    private fun page(title: String, subtitle: String): LinearLayout {
        window.statusBarColor = navy
        window.navigationBarColor = Color.rgb(3, 8, 24)
        window.decorView.systemUiVisibility = 0
        val scroll = ScrollView(this)
        scroll.setBackgroundColor(navy)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
            setBackgroundColor(navy)
        }
        scroll.addView(content)
        setContentView(scroll)
        content.addView(TextView(this).apply {
            text = title; textSize = 27f; typeface = Typeface.DEFAULT_BOLD; setTextColor(white)
        })
        content.addView(TextView(this).apply {
            text = subtitle; textSize = 13f; setTextColor(muted); setPadding(0, dp(6), 0, dp(18))
        })
        content.addView(TextView(this).apply {
            text = "DEMO MODE • Simulated information only — no real banking service or money movement."
            textSize = 12f; setTextColor(Color.rgb(91, 224, 180)); setPadding(dp(12), dp(12), dp(12), dp(12)); setBackgroundColor(panel)
        }, match().apply { bottomMargin = dp(14) })
        return content
    }

    private fun showNotifications(email: String) {
        val content = page("Notifications", "Your recent demo account activity")
        val txs = BankDb.get(this).transactions(email, 30)
        val readAt = prefs.getLong("notifications_read_at", 0L)
        if (txs.isEmpty()) {
            content.addView(line("You're all caught up. Demo account activity will appear here."))
        } else txs.forEach { tx ->
            val label = when (tx.type) {
                TxType.DEPOSIT -> "Demo funds added"
                TxType.TRANSFER_IN -> "Demo transfer received"
                TxType.TRANSFER_OUT -> "Demo transfer sent"
            }
            val date = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(Date(tx.time))
            val readLabel = if (tx.time <= readAt) "✓ Read" else "● New"
            content.addView(line("$readLabel • $label\n${Money.format(tx.amount)} • $date\n${tx.counterparty.ifBlank { "SmartBank demo" }}"), match().apply { bottomMargin = dp(9) })
        }
        content.addView(Button(this).apply {
            text = "Mark all as read"
            setTextColor(white); backgroundTintList = android.content.res.ColorStateList.valueOf(accent)
            setOnClickListener { prefs.edit().putLong("notifications_read_at", System.currentTimeMillis()).apply(); toast("Demo notifications marked as read"); recreate() }
        }, match().apply { topMargin = dp(14) })
    }

    private fun showRates() {
        val content = page("CBE Interest Rates", "Sample rates for interface demonstration")
        val rates = listOf("Deposit / Savings" to "20.00%", "Lending" to "21.00%", "Main Operation" to "20.50%", "Overnight Deposit" to "19.00%")
        rates.forEach { (name, value) -> content.addView(line("$name\n$value per year (demo value)"), match().apply { bottomMargin = dp(9) }) }
        val refreshed = TextView(this).apply { text = "Demo values loaded for this session."; textSize = 12f; setTextColor(muted); setPadding(0, dp(8), 0, dp(8)) }
        content.addView(TextView(this).apply { text = "These are placeholder figures, not live Central Bank of Egypt rates. Do not use them for financial decisions."; textSize = 13f; setTextColor(Color.rgb(165, 75, 35)); setPadding(0, dp(12), 0, dp(12)) })
        content.addView(refreshed, match())
        content.addView(Button(this).apply { text = "Refresh demo rates"; setTextColor(white); backgroundTintList = android.content.res.ColorStateList.valueOf(accent); setOnClickListener { refreshed.text = "Demo values refreshed at " + SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(Date()); toast("Demo rates refreshed") } }, match())
    }

    private fun showInstallments() {
        val content = page("Installment Simulator", "Estimate a monthly payment for a demo purchase")
        val amount = field("Purchase amount (EGP)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val months = field("Number of months (3–36)", InputType.TYPE_CLASS_NUMBER)
        val annual = field("Annual demo rate %", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("18") }
        val result = line("Enter values and tap Calculate to see the estimate.")
        content.addView(amount); content.addView(months); content.addView(annual)
        content.addView(Button(this).apply {
            text = "Calculate installment"
            setTextColor(white); backgroundTintList = android.content.res.ColorStateList.valueOf(accent)
            setOnClickListener {
                val principal = amount.text.toString().toDoubleOrNull()
                val n = months.text.toString().toIntOrNull()
                val rate = annual.text.toString().toDoubleOrNull()
                if (principal == null || principal <= 0 || n == null || n !in 3..36 || rate == null || rate !in 0.0..100.0) {
                    toast("Check amount, months (3–36), and rate (0–100)")
                } else {
                    val r = rate / 1200.0
                    val payment = if (r == 0.0) principal / n else principal * r / (1.0 - (1.0 + r).pow(-n))
                    result.text = "Estimated monthly payment: ${"%,.2f".format(Locale.US, payment)} EGP\nTotal estimate: ${"%,.2f".format(Locale.US, payment*n)} EGP\n\nSimulation only — no credit approval or contract is created."
                }
            }
        }, match().apply { topMargin = dp(12) })
        content.addView(result, match().apply { topMargin = dp(12) })
    }

    private fun showSettings(email: String) {
        val content = page("Settings", "Local preferences for this demo app")
        content.addView(line("Signed in as\n$email"), match().apply { bottomMargin = dp(12) })
        listOf("Notifications preference (local only)" to "notifications", "Balance reminder preference (local only)" to "reminders").forEach { (label, key) ->
            val toggle = Switch(this).apply {
                text = label; textSize = 15f; setTextColor(white); isChecked = prefs.getBoolean(key, key != "dark_theme")
                setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(key, checked).apply() }
                setPadding(dp(12), dp(10), dp(12), dp(10)); setBackgroundColor(panel)
            }
            content.addView(toggle, match().apply { bottomMargin = dp(8) })
        }
        content.addView(Button(this).apply {
            text = "Reset demo preferences"
            setTextColor(white); backgroundTintList = android.content.res.ColorStateList.valueOf(accent)
            setOnClickListener { prefs.edit().clear().apply(); toast("Demo preferences reset"); recreate() }
        }, match().apply { topMargin = dp(14) })
    }

    private fun field(hintText: String, type: Int) = EditText(this).apply {
        hint = hintText; inputType = type; textSize = 15f; setSingleLine(true)
        setTextColor(white); setHintTextColor(muted)
        setPadding(dp(12), dp(12), dp(12), dp(12)); setBackgroundColor(panel)
        layoutParams = match().apply { bottomMargin = dp(10) }
    }
    private fun line(value: String) = TextView(this).apply {
        text = value; textSize = 15f; setTextColor(white); setPadding(dp(14), dp(14), dp(14), dp(14)); setBackgroundColor(panel)
    }
    private fun match() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_MODE = "demo_tools_mode"
        const val MODE_NOTIFICATIONS = "notifications"
        const val MODE_RATES = "rates"
        const val MODE_INSTALLMENTS = "installments"
        const val MODE_SETTINGS = "settings"
    }
}
