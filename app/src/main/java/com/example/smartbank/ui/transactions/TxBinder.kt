package com.example.smartbank.ui.transactions

import android.content.res.ColorStateList
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.smartbank.R
import com.example.smartbank.data.Tx
import com.example.smartbank.data.TxType
import com.example.smartbank.util.Money
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Fills one layout/item_transaction.xml row with a transaction (used by the dashboard and the history screen). */
object TxBinder {

    fun bind(row: View, tx: Tx) {
        val context = row.context
        val incoming = tx.type != TxType.TRANSFER_OUT

        val title = when (tx.type) {
            TxType.DEPOSIT -> "Deposit"
            TxType.TRANSFER_IN -> "Received from ${tx.counterparty}"
            TxType.TRANSFER_OUT -> "Sent to ${tx.counterparty}"
        }
        val date = SimpleDateFormat("MMM d, yyyy · hh:mm a", Locale.US).format(Date(tx.time))

        row.findViewById<ImageView>(R.id.txIcon).apply {
            setImageResource(if (incoming) R.drawable.ic_arrow_up else R.drawable.ic_arrow_down)
            backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, if (incoming) R.color.positive else R.color.warning)
            )
        }
        row.findViewById<TextView>(R.id.txTitle).text = title
        row.findViewById<TextView>(R.id.txDate).text = if (tx.note.isEmpty()) date else "$date · ${tx.note}"
        row.findViewById<TextView>(R.id.txAmount).apply {
            text = (if (incoming) "+" else "-") + Money.format(tx.amount)
            setTextColor(ContextCompat.getColor(context, if (incoming) R.color.positive else R.color.negative))
        }
    }
}
