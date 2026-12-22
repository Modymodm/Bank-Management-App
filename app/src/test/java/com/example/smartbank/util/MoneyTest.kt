package com.example.smartbank.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {

    @Test
    fun parsesWholeAndDecimalAmounts() {
        assertEquals(10_000L, Money.parse("100"))
        assertEquals(1_050L, Money.parse("10.5"))
        assertEquals(1_050L, Money.parse("10.50"))
        assertEquals(125_075L, Money.parse("1,250.75"))
        assertEquals(100_000_000L, Money.parse("1,000,000.00"))
    }

    @Test
    fun parsesZeroAndTrimmedWhitespace() {
        assertEquals(0L, Money.parse("0"))
        assertEquals(0L, Money.parse(" 0.00 "))
        assertEquals(25_050L, Money.parse("  250.50  "))
    }

    @Test
    fun rejectsInvalidInputAndExcessPrecision() {
        assertNull(Money.parse("abc"))
        assertNull(Money.parse(""))
        assertNull(Money.parse("   "))
        assertNull(Money.parse("10.555"))
        assertNull(Money.parse("12.34.56"))
    }

    @Test
    fun formatsPiastersAsEgp() {
        assertEquals("1,250.75 EGP", Money.format(125_075L))
        assertEquals("0.00 EGP", Money.format(0L))
        assertEquals("0.05 EGP", Money.format(5L))
        assertEquals("1,000,000.00 EGP", Money.format(100_000_000L))
        assertEquals("-50.25 EGP", Money.format(-5_025L))
    }
}
