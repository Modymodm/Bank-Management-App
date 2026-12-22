package com.example.smartbank.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    @Test
    fun ledgerRunningBalanceComputesCorrectlyAcrossMixedTransactions() {
        val ledger = listOf(
            Tx(1, TxType.DEPOSIT, 100_000L, "", "Initial deposit", 1_000L),
            Tx(2, TxType.TRANSFER_OUT, 25_000L, "Omar", "Rent", 2_000L),
            Tx(3, TxType.TRANSFER_IN, 10_500L, "Sara", "Refund", 3_000L),
            Tx(4, TxType.TRANSFER_OUT, 5_500L, "Ali", "Dinner", 4_000L)
        )

        val finalBalance = ledger.sumOf { it.signedAmount }
        assertEquals(80_000L, finalBalance)
    }

    @Test
    fun userDataClassSupportsEqualityAndCopy() {
        val user = User("ali@smartbank.eg", "Ali Hassan", "01012345678")
        val updated = user.copy(name = "Ali M. Hassan")

        assertEquals("ali@smartbank.eg", updated.email)
        assertNotEquals(user, updated)
    }

    @Test
    fun monthPointStoresLabelAndPiasterBalance() {
        val point = MonthPoint("Dec", 250_075L)
        assertEquals("Dec", point.label)
        assertEquals(250_075L, point.balance)
    }

    @Test
    fun transferResultDistinguishesSuccessAndFailure() {
        val ok: TransferResult = TransferResult.Success("Mona", 42L, 1_700_000_000L)
        val fail: TransferResult = TransferResult.Failure("Insufficient balance")

        assertTrue(ok is TransferResult.Success)
        assertTrue(fail is TransferResult.Failure)
        assertEquals("Mona", (ok as TransferResult.Success).receiverName)
        assertEquals(42L, ok.reference)
        assertEquals("Insufficient balance", (fail as TransferResult.Failure).message)
    }
}
