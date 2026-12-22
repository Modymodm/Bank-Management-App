package com.example.smartbank.ui.dashboard

import com.example.smartbank.ui.auth.FirebaseAuthActivity
import com.example.smartbank.ui.cards.DemoCardsActivity
import com.example.smartbank.ui.assistant.BankAssistantActivity

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.example.smartbank.R
import com.example.smartbank.data.BankDb
import com.example.smartbank.data.Session
import com.google.firebase.auth.FirebaseAuth
import com.example.smartbank.ui.balance.BalanceActivity
import com.example.smartbank.ui.certificates.CertificatesActivity
import com.example.smartbank.ui.loan.LoanCalculatorActivity
import com.example.smartbank.ui.transactions.ReceiveMoneyActivity
import com.example.smartbank.ui.transactions.SendMoneyActivity
import com.example.smartbank.ui.transactions.TransactionsActivity
import com.example.smartbank.ui.transactions.TxBinder
import com.example.smartbank.util.Money

/** SmartBank demo dashboard: local demo balance, recent transactions, chart, and feature navigation. */
class DashboardActivity : AppCompatActivity() {

    private lateinit var drawer: DrawerLayout
    private lateinit var db: BankDb
    private lateinit var email: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val current = Session.current(this)
        if (current == null) {
            goToLogin()
            return
        }
        email = current
        db = BankDb.get(this)

        enableEdgeToEdge()
        setContentView(R.layout.activity_dashboard)
        drawer = findViewById(R.id.drawer)
        applyWindowInsets()

        bindTopBar()
        bindQuickButtons()
        bindRates()
        bindActionCards()
        bindSidebar()
    }

    /** Reloads the data so a transfer made on another screen shows up immediately. */
    override fun onResume() {
        super.onResume()
        if (::db.isInitialized) {
            // One-time welcome credit for a fresh local demo profile (100,000 EGP).
            if (db.balance(email) == 0L && db.transactionCount(email) == 0) db.deposit(email, 10_000_000L)
            refresh()
        }
    }

    // ---------------------------------------------------------------- live data

    private fun refresh() {
        val user = db.getUser(email)
        if (user == null) {
            Session.clear(this)
            goToLogin()
            return
        }
        findViewById<TextView>(R.id.tvWelcome).text = "DEMO • Welcome, ${user.name} 👋"
        findViewById<TextView>(R.id.tvUserName).text = user.name

        bindStat(R.id.statBalance, R.drawable.ic_wallet, "Demo Balance", Money.format(db.balance(email)))
        bindStat(R.id.statCertificates, R.drawable.ic_certificate, "Certificates", Money.format(0))
        bindStat(R.id.statLoans, R.drawable.ic_group, "Active Loans", Money.format(0))
        bindStat(R.id.statTransactions, R.drawable.ic_swap, "Total Transactions", db.transactionCount(email).toString())
        findViewById<View>(R.id.statBalance).setOnClickListener { open(BalanceActivity::class.java) }
        findViewById<View>(R.id.statCertificates).setOnClickListener { open(CertificatesActivity::class.java) }
        findViewById<View>(R.id.statLoans).setOnClickListener { open(LoanCalculatorActivity::class.java) }
        findViewById<View>(R.id.statTransactions).setOnClickListener { open(TransactionsActivity::class.java) }

        val history = db.balanceHistory(email, 6)
        findViewById<ChartView>(R.id.chartOverview).apply {
            labels = history.map { it.label }
            values = history.map { it.balance / 100f }
        }

        val recent = db.transactions(email, 3)
        listOf(R.id.tx1, R.id.tx2, R.id.tx3).forEachIndexed { i, id ->
            val row = findViewById<View>(id)
            if (i < recent.size) {
                row.visibility = View.VISIBLE
                TxBinder.bind(row, recent[i])
            } else {
                row.visibility = View.GONE
            }
        }
        findViewById<View>(R.id.tvNoTx).visibility = if (recent.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun bindStat(id: Int, @DrawableRes icon: Int, label: String, value: String) {
        val card = findViewById<View>(id)
        card.findViewById<ImageView>(R.id.statIcon).setImageResource(icon)
        card.findViewById<TextView>(R.id.statLabel).text = label
        card.findViewById<TextView>(R.id.statValue).text = value
        card.findViewById<View>(R.id.statChange).visibility = View.GONE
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

    // ---------------------------------------------------------------- static parts

    private fun bindTopBar() {
        findViewById<View>(R.id.btnMenu).setOnClickListener { drawer.openDrawer(GravityCompat.START) }
        findViewById<View>(R.id.btnNotifications).setOnClickListener { openTools(DemoToolsActivity.MODE_NOTIFICATIONS) }
        findViewById<View>(R.id.btnViewAll).setOnClickListener { open(TransactionsActivity::class.java) }
        findViewById<View>(R.id.btnUpdateRates).setOnClickListener { openTools(DemoToolsActivity.MODE_RATES) }
    }

    private fun bindQuickButtons() {
        findViewById<View>(R.id.btnQuickSend).setOnClickListener { open(SendMoneyActivity::class.java) }
        findViewById<View>(R.id.btnQuickReceive).setOnClickListener { open(ReceiveMoneyActivity::class.java) }
    }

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

    private fun bindActionCards() {
        // The promo CTA was present in activity_dashboard.xml but had no click listener.
        findViewById<View>(R.id.btnAIAssistant).setOnClickListener {
            open(BankAssistantActivity::class.java)
        }
        bindAction(
            R.id.cardSavings, R.drawable.ic_certificate,
            "Savings Certificates", "Get attractive returns with\nflexible options",
            "View Certificates  →", "Up to", "20%", "Annual Yield"
        ) { open(CertificatesActivity::class.java) }

        bindAction(
            R.id.cardLoan, R.drawable.ic_money,
            "Loan Calculator", "Calculate your loan easily",
            "Calculate Now  →", "From", "24%", "Interest Rate"
        ) { open(LoanCalculatorActivity::class.java) }

        bindAction(
            R.id.cardInstallments, R.drawable.ic_calendar,
            "Installment Plans", "Buy now, pay later",
            "Simulate Plan  →", "From", "6 to 36", "Months"
        ) { openTools(DemoToolsActivity.MODE_INSTALLMENTS) }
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

    // ---------------------------------------------------------------- sidebar

    private fun bindSidebar() {
        bindNav(R.id.navDashboard, R.drawable.ic_home, "Dashboard", selected = true)
        bindNav(R.id.navAccounts, R.drawable.ic_wallet, "Accounts") { open(BalanceActivity::class.java) }
        bindNav(R.id.navSavings, R.drawable.ic_certificate, "Savings Certificates") { open(CertificatesActivity::class.java) }
        bindNav(R.id.navLoans, R.drawable.ic_money, "Loans") { open(LoanCalculatorActivity::class.java) }
        bindNav(R.id.navInstallments, R.drawable.ic_calendar, "Installment Plans") { openTools(DemoToolsActivity.MODE_INSTALLMENTS) }
        bindNav(R.id.navTransactions, R.drawable.ic_swap, "Transactions") { open(TransactionsActivity::class.java) }
        bindNav(R.id.navRates, R.drawable.ic_percent, "Demo Interest Rates") { openTools(DemoToolsActivity.MODE_RATES) }
        bindNav(R.id.navSettings, R.drawable.ic_settings, "Settings") { openTools(DemoToolsActivity.MODE_SETTINGS) }
        bindNav(R.id.navCards, R.drawable.ic_wallet, "My Cards") { open(DemoCardsActivity::class.java) }
        addAssistantNavigation()
        bindNav(R.id.navLogout, R.drawable.ic_logout, "Logout", danger = true) {
            Session.clear(this)
            FirebaseAuth.getInstance().signOut()
            goToLogin()
        }
        // The admin panel is a Phase 2 feature, so it stays hidden for now.
        findViewById<View>(R.id.navAdmin).visibility = View.GONE
    }

    private fun bindNav(
        id: Int, @DrawableRes icon: Int, label: String,
        selected: Boolean = false, danger: Boolean = false, onClick: (() -> Unit)? = null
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
            if (!selected) onClick?.invoke()
        }
    }

    // ---------------------------------------------------------------- helpers

    private fun addAssistantNavigation() {
        val container = findViewById<android.widget.LinearLayout>(R.id.sidebar)
        val item = layoutInflater.inflate(R.layout.item_nav, container, false)
        item.findViewById<ImageView>(R.id.navIcon).apply {
            setImageResource(R.drawable.ic_bank)
            imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this@DashboardActivity, R.color.text_secondary))
        }
        item.findViewById<TextView>(R.id.navLabel).apply {
            text = "AI Assistant"
            setTextColor(ContextCompat.getColor(this@DashboardActivity, R.color.text_secondary))
        }
        item.setOnClickListener {
            drawer.closeDrawer(GravityCompat.START)
            open(BankAssistantActivity::class.java)
        }
        val logout = findViewById<View>(R.id.navLogout)
        container.addView(item, (container.indexOfChild(logout) - 1).coerceAtLeast(0))
    }

    private fun open(screen: Class<*>) = startActivity(Intent(this, screen))

    private fun openTools(mode: String) = startActivity(Intent(this, DemoToolsActivity::class.java).putExtra(DemoToolsActivity.EXTRA_MODE, mode))


    private fun goToLogin() {
        startActivity(Intent(this, FirebaseAuthActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
}
