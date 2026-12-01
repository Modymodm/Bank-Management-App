package com.example.smartbank.ui.transactions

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
import com.example.smartbank.data.Tx
import com.example.smartbank.data.TxType
import com.example.smartbank.util.applySystemBarsPadding
import com.example.smartbank.util.setupTopBar

/** Full transaction history with filter chips: All / Received / Sent / Deposits. */
class TransactionsActivity : AppCompatActivity() {

    private enum class Filter(val chipId: Int, val type: TxType?) {
        ALL(R.id.chipAll, null),
        RECEIVED(R.id.chipReceived, TxType.TRANSFER_IN),
        SENT(R.id.chipSent, TxType.TRANSFER_OUT),
        DEPOSITS(R.id.chipDeposits, TxType.DEPOSIT)
    }

    private var email = ""
    private var all: List<Tx> = emptyList()
    private var filter = Filter.ALL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val current = Session.current(this)
        if (current == null) {
            finish()
            return
        }
        email = current

        enableEdgeToEdge()
        setContentView(R.layout.activity_transactions)
        findViewById<View>(R.id.screenRoot).applySystemBarsPadding()
        setupTopBar("Transactions")

        Filter.values().forEach { f ->
            findViewById<View>(f.chipId).setOnClickListener {
                filter = f
                render()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (email.isEmpty()) return
        all = BankDb.get(this).transactions(email)
        render()
    }

    private fun render() {
        Filter.values().forEach { f ->
            findViewById<View>(f.chipId).setBackgroundResource(
                if (f == filter) R.drawable.bg_button else R.drawable.bg_search
            )
        }

        val list = findViewById<LinearLayout>(R.id.txList)
        list.removeAllViews()
        val shown = all.filter { filter.type == null || it.type == filter.type }
        findViewById<TextView>(R.id.tvEmpty).visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE

        val inflater = LayoutInflater.from(this)
        shown.forEach { tx ->
            val row = inflater.inflate(R.layout.item_transaction, list, false)
            TxBinder.bind(row, tx)
            list.addView(row)
        }
    }
}
