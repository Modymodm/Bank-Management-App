package com.example.smartbank.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {

    @Test
    fun parsesWholeAndDecimalAmounts() {
        assertEquals(10_000L, Money.parse("100"))
        assertEquals(1_050L, Money.parse("10.5"))
        assertEquals(125_075L, Money.parse("1,250.75"))
    }

    @Test
    fun rejectsInvalidInput() {
        assertNull(Money.parse("abc"))
        assertNull(Money.parse(""))
        assertNull(Money.parse("10.555"))
    }

    @Test
    fun formatsPiastersAsEgp() {
        assertEquals("1,250.75 EGP", Money.format(125_075L))
        assertEquals("0.00 EGP", Money.format(0L))
        assertEquals("0.05 EGP", Money.format(5L))
    }
}
