package com.example.smartbank.data

enum class TxType { DEPOSIT, TRANSFER_IN, TRANSFER_OUT }

data class User(val email: String, val name: String, val phone: String)

/** One account movement. [amount] is always positive, in piasters. */
data class Tx(
    val id: Long,
    val type: TxType,
    val amount: Long,
    val counterparty: String,
    val note: String,
    val time: Long
) {
    /** Effect on the balance: negative for money sent. */
    val signedAmount: Long get() = if (type == TxType.TRANSFER_OUT) -amount else amount
}

/** Balance at the end of a month, used by the dashboard chart. */
data class MonthPoint(val label: String, val balance: Long)

sealed interface TransferResult {
    data class Success(val receiverName: String, val reference: Long, val time: Long) : TransferResult
    data class Failure(val message: String) : TransferResult
}
