package com.nu.bankapp.balance

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.fragment.app.Fragment
import com.nu.bankapp.R
import java.util.Locale

class BalanceFragment : Fragment(R.layout.fragment_balance) {

    private val account = Account(12450.0)
    private var hidden = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvBalance = view.findViewById<TextView>(R.id.tvBalance)
        val btnToggle = view.findViewById<ImageButton>(R.id.btnToggleBalance)
        val grid = view.findViewById<GridLayout>(R.id.gridActions)

        fun render() {
            tvBalance.text = if (hidden) {
                "EGP ••••••"
            } else {
                "EGP " + String.format(Locale.US, "%,.2f", account.balance)
            }
        }

        render()
        btnToggle.setOnClickListener {
            hidden = !hidden
            render()
        }

        addAction(grid, "Send Money", android.R.drawable.ic_menu_send) { toast("Send Money") }
        addAction(grid, "Receive Money", android.R.drawable.stat_sys_download) { toast("Receive Money") }
        addAction(grid, "Pay Bills", android.R.drawable.ic_menu_agenda) { toast("Pay Bills") }
        addAction(grid, "History", android.R.drawable.ic_menu_recent_history) { toast("History") }
    }

    private fun addAction(grid: GridLayout, label: String, @DrawableRes icon: Int, onClick: () -> Unit) {
        val item = LayoutInflater.from(requireContext()).inflate(R.layout.item_action, grid, false)
        item.findViewById<TextView>(R.id.tvLabel).text = label
        item.findViewById<ImageView>(R.id.ivIcon).setImageResource(icon)
        item.setOnClickListener { onClick() }
        val params = GridLayout.LayoutParams(
            GridLayout.spec(GridLayout.UNDEFINED, 1f),
            GridLayout.spec(GridLayout.UNDEFINED, 1f)
        )
        params.width = 0
        item.layoutParams = params
        grid.addView(item)
    }

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
}
