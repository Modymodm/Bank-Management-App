package com.example.smartbank.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TxTest {

    private fun tx(type: TxType) = Tx(1, type, 500, "Ali", "", 0L)

    @Test
    fun sentMoneyReducesBalance() = assertEquals(-500L, tx(TxType.TRANSFER_OUT).signedAmount)

    @Test
    fun receivedAndDepositsIncreaseBalance() {
        assertEquals(500L, tx(TxType.TRANSFER_IN).signedAmount)
        assertEquals(500L, tx(TxType.DEPOSIT).signedAmount)
    }
}
