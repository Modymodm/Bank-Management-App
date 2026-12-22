package com.example.smartbank.ui.balance

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.fragment.app.Fragment
import com.example.smartbank.R
import com.example.smartbank.data.BankDb
import com.example.smartbank.data.Session
import com.example.smartbank.ui.transactions.ReceiveMoneyActivity
import com.example.smartbank.ui.transactions.SendMoneyActivity
import com.example.smartbank.ui.transactions.TransactionsActivity
import com.example.smartbank.util.Money
import com.example.smartbank.util.toast

/** Total balance card (with show/hide) and the quick actions grid. */
class BalanceFragment : Fragment(R.layout.fragment_balance) {

    private var hidden = false
    private var email = ""

    private lateinit var tvBalance: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        email = Session.current(requireContext()) ?: ""

        tvBalance = view.findViewById(R.id.tvBalance)
        view.findViewById<TextView>(R.id.tvAccount).text = "Account • $email"
        view.findViewById<ImageButton>(R.id.btnToggleBalance).setOnClickListener {
            hidden = !hidden
            renderBalance()
        }

        val grid = view.findViewById<GridLayout>(R.id.gridActions)
        addAction(grid, "Send Money", android.R.drawable.ic_menu_send) { open(SendMoneyActivity::class.java) }
        addAction(grid, "Receive Money", android.R.drawable.stat_sys_download) { open(ReceiveMoneyActivity::class.java) }
        addAction(grid, "History", android.R.drawable.ic_menu_recent_history) { open(TransactionsActivity::class.java) }
        addAction(grid, "Pay Bills", android.R.drawable.ic_menu_agenda) { requireContext().toast("Pay Bills – coming soon") }
    }

    override fun onResume() {
        super.onResume()
        renderBalance()
    }

    private fun renderBalance() {
        tvBalance.text = if (hidden) "EGP ••••••" else Money.format(BankDb.get(requireContext()).balance(email))
    }

    private fun open(screen: Class<*>) = startActivity(Intent(requireContext(), screen))

    private fun addAction(grid: GridLayout, label: String, @DrawableRes icon: Int, onClick: () -> Unit) {
        val item = LayoutInflater.from(requireContext()).inflate(R.layout.item_action, grid, false)
        item.findViewById<TextView>(R.id.tvLabel).text = label
        item.findViewById<ImageView>(R.id.ivIcon).setImageResource(icon)
        item.setOnClickListener { onClick() }
        item.layoutParams = GridLayout.LayoutParams(
            GridLayout.spec(GridLayout.UNDEFINED, 1f),
            GridLayout.spec(GridLayout.UNDEFINED, 1f)
        ).apply { width = 0 }
        grid.addView(item)
    }
}
