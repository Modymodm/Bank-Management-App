package com.example.smartbank.domain

import com.example.smartbank.data.Tx

/** [lines] are newest first; each pairs a movement with the balance right after it. All in piasters. */
data class Statement(
    val opening: Long,
    val totalIn: Long,
    val totalOut: Long,
    val closing: Long,
    val lines: List<Pair<Tx, Long>>
)

/** Builds the statement for movements since [from] (epoch millis), working back from the current balance. */
fun buildStatement(balance: Long, all: List<Tx>, from: Long): Statement {
    var running = balance
    var totalIn = 0L
    var totalOut = 0L
    val lines = ArrayList<Pair<Tx, Long>>()
    for (tx in all.sortedWith(compareByDescending<Tx> { it.time }.thenByDescending { it.id })) {
        if (tx.time < from) break
        lines.add(tx to running)
        if (tx.signedAmount >= 0) totalIn += tx.signedAmount else totalOut -= tx.signedAmount
        running -= tx.signedAmount
    }
    return Statement(running, totalIn, totalOut, balance, lines)
}
