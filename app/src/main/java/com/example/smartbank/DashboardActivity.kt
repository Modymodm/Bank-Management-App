package com.example.smartbank

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout

/**
 * Smart Bank dashboard screen (UI only, with sample data).
 * The "Calculate Now" button opens the Loan Calculator screen.
 */
class DashboardActivity : AppCompatActivity() {

    private lateinit var drawer: DrawerLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_dashboard)

        drawer = findViewById(R.id.drawer)
        applyWindowInsets()

        bindTopBar()
        bindStats()
        bindRates()
        bindActionCards()
        bindTransactions()
        bindSidebar()
    }

    // ---------------------------------------------------------------- insets

    private fun applyWindowInsets() {
        val content = findViewById<View>(R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(content) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        val sidebar = findViewById<View>(R.id.sidebar)
        val sidebarPadding = sidebar.paddingLeft
        ViewCompat.setOnApplyWindowInsetsListener(sidebar) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(sidebarPadding, sidebarPadding + bars.top, sidebarPadding, sidebarPadding + bars.bottom)
            insets
        }
    }

    // ---------------------------------------------------------------- top bar

    private fun bindTopBar() {
        findViewById<View>(R.id.btnMenu).setOnClickListener { drawer.openDrawer(GravityCompat.START) }
        findViewById<View>(R.id.btnNotifications).setOnClickListener { soon("Notifications") }
        findViewById<View>(R.id.btnExplore).setOnClickListener { soon("Explore Services") }
        findViewById<View>(R.id.btnViewAll).setOnClickListener { soon("All transactions") }
        findViewById<View>(R.id.btnUpdateRates).setOnClickListener { soon("Update CBE rates") }
    }

    // ---------------------------------------------------------------- stats

    private fun bindStats() {
        bindStat(R.id.statBalance, R.drawable.ic_wallet, "Total Balance", "125,000 EGP", "↑ +5%")
        bindStat(R.id.statCertificates, R.drawable.ic_certificate, "Certificates", "200,000 EGP", "↑ +0%")
        bindStat(R.id.statLoans, R.drawable.ic_group, "Active Loans", "150,000 EGP", "↑ +0%")
        bindStat(R.id.statTransactions, R.drawable.ic_swap, "Total Transactions", "12", "↑ +12%")
    }

    private fun bindStat(id: Int, @DrawableRes icon: Int, label: String, value: String, change: String) {
        val card = findViewById<View>(id)
        card.findViewById<ImageView>(R.id.statIcon).setImageResource(icon)
        card.findViewById<TextView>(R.id.statLabel).text = label
        card.findViewById<TextView>(R.id.statValue).text = value
        card.findViewById<TextView>(R.id.statChange).text = change
    }

    // ---------------------------------------------------------------- CBE rates

    private fun bindRates() {
        bindRate(R.id.rateDeposit, "Deposit Rate", "20.00%")
        bindRate(R.id.rateLending, "Lending Rate", "21.00%")
        bindRate(R.id.rateMain, "Main Operation", "20.50%")
    }

    private fun bindRate(id: Int, label: String, value: String) {
        val row = findViewById<View>(id)
        row.findViewById<TextView>(R.id.rateLabel).text = label
        row.findViewById<TextView>(R.id.rateValue).text = value
    }

    // ---------------------------------------------------------------- action cards

    private fun bindActionCards() {
        bindAction(
            R.id.cardSavings, R.drawable.ic_certificate,
            "Savings Certificates", "Get attractive returns with\nflexible options",
            "View Certificates  →", "Up to", "20%", "Annual Yield"
        ) { soon("Savings Certificates") }

        bindAction(
            R.id.cardLoan, R.drawable.ic_money,
            "Loan Calculator", "Calculate your loan easily",
            "Calculate Now  →", "From", "24%", "Interest Rate"
        ) { startActivity(Intent(this, LoanCalculatorActivity::class.java)) }

        bindAction(
            R.id.cardInstallments, R.drawable.ic_calendar,
            "Installment Plans", "Buy now, pay later",
            "Simulate Plan  →", "From", "6 to 36", "Months"
        ) { soon("Installment Plans") }
    }

    private fun bindAction(
        id: Int, @DrawableRes icon: Int, title: String, subtitle: String,
        button: String, hint: String, big: String, caption: String,
        onClick: () -> Unit
    ) {
        val card = findViewById<View>(id)
        card.findViewById<ImageView>(R.id.actionIcon).setImageResource(icon)
        card.findViewById<TextView>(R.id.actionTitle).text = title
        card.findViewById<TextView>(R.id.actionSubtitle).text = subtitle
        card.findViewById<TextView>(R.id.actionHint).text = hint
        card.findViewById<TextView>(R.id.actionBig).text = big
        card.findViewById<TextView>(R.id.actionCaption).text = caption
        card.findViewById<TextView>(R.id.actionButton).apply {
            text = button
            setOnClickListener { onClick() }
        }
    }

    // ---------------------------------------------------------------- transactions

    private fun bindTransactions() {
        bindTransaction(R.id.tx1, R.drawable.ic_arrow_up, R.color.positive, "Deposit",
            "Nov 29, 2026 · 10:30 AM", "+10,000 EGP", R.color.positive)
        bindTransaction(R.id.tx2, R.drawable.ic_arrow_down, R.color.warning, "Withdrawal",
            "Nov 28, 2026 · 06:15 PM", "-5,000 EGP", R.color.negative)
        bindTransaction(R.id.tx3, R.drawable.ic_swap, R.color.primary, "Transfer",
            "Nov 27, 2026 · 03:20 PM", "-2,000 EGP", R.color.negative)
    }

    private fun bindTransaction(
        id: Int, @DrawableRes icon: Int, @ColorRes iconBg: Int,
        title: String, date: String, amount: String, @ColorRes amountColor: Int
    ) {
        val row = findViewById<View>(id)
        row.findViewById<ImageView>(R.id.txIcon).apply {
            setImageResource(icon)
            backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, iconBg))
        }
        row.findViewById<TextView>(R.id.txTitle).text = title
        row.findViewById<TextView>(R.id.txDate).text = date
        row.findViewById<TextView>(R.id.txAmount).apply {
            text = amount
            setTextColor(ContextCompat.getColor(context, amountColor))
        }
    }

    // ---------------------------------------------------------------- sidebar

    private fun bindSidebar() {
        bindNav(R.id.navDashboard, R.drawable.ic_home, "Dashboard", selected = true)
        bindNav(R.id.navAccounts, R.drawable.ic_wallet, "Accounts")
        bindNav(R.id.navSavings, R.drawable.ic_certificate, "Savings Certificates")
        bindNav(R.id.navLoans, R.drawable.ic_money, "Loans")
        bindNav(R.id.navInstallments, R.drawable.ic_calendar, "Installment Plans")
        bindNav(R.id.navTransactions, R.drawable.ic_swap, "Transactions")
        bindNav(R.id.navRates, R.drawable.ic_percent, "CBE Interest Rates")
        bindNav(R.id.navAdmin, R.drawable.ic_lock, "Admin Panel")
        bindNav(R.id.navSettings, R.drawable.ic_settings, "Settings")
        bindNav(R.id.navLogout, R.drawable.ic_logout, "Logout", danger = true)
    }

    private fun bindNav(
        id: Int, @DrawableRes icon: Int, label: String,
        selected: Boolean = false, danger: Boolean = false
    ) {
        val item = findViewById<View>(id)
        val icn = item.findViewById<ImageView>(R.id.navIcon)
        val txt = item.findViewById<TextView>(R.id.navLabel)
        icn.setImageResource(icon)
        txt.text = label

        val color = when {
            selected -> R.color.white
            danger -> R.color.negative
            else -> R.color.text_secondary
        }
        icn.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, color))
        txt.setTextColor(ContextCompat.getColor(this, color))
        if (selected) {
            item.setBackgroundResource(R.drawable.bg_nav_selected)
            txt.paint.isFakeBoldText = true
        }

        item.setOnClickListener {
            drawer.closeDrawer(GravityCompat.START)
            if (!selected) soon(label)
        }
    }

    private fun soon(feature: String) {
        Toast.makeText(this, "$feature – coming soon", Toast.LENGTH_SHORT).show()
    }
}
