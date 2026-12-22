package com.example.smartbank.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoanCalculatorTest {

    @Test
    fun monthlyPayment_withInterest_isCorrect() {
        // 150,000 EGP at 24% for 36 months
        val result = LoanCalculator.calculate(150_000.0, 24.0, 36)
        assertEquals(5884.93, result.monthlyPayment, 0.01)
        assertEquals(211857.40, result.totalPayment, 0.1)
        assertEquals(61857.40, result.totalInterest, 0.1)
    }

    @Test
    fun monthlyPayment_shortLoan_isCorrect() {
        // 10,000 EGP at 12% for 12 months
        val result = LoanCalculator.calculate(10_000.0, 12.0, 12)
        assertEquals(888.49, result.monthlyPayment, 0.01)
        assertEquals(661.85, result.totalInterest, 0.1)
    }

    @Test
    fun zeroInterest_splitsPrincipalEvenly() {
        val result = LoanCalculator.calculate(12_000.0, 0.0, 12)
        assertEquals(1000.0, result.monthlyPayment, 0.0001)
        assertEquals(0.0, result.totalInterest, 0.0001)
    }

    @Test
    fun totalPayment_isAtLeastPrincipal() {
        val result = LoanCalculator.calculate(50_000.0, 21.0, 24)
        assertTrue(result.totalPayment >= 50_000.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun zeroAmount_isRejected() {
        LoanCalculator.calculate(0.0, 24.0, 12)
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeRate_isRejected() {
        LoanCalculator.calculate(10_000.0, -1.0, 12)
    }

    @Test(expected = IllegalArgumentException::class)
    fun zeroMonths_isRejected() {
        LoanCalculator.calculate(10_000.0, 24.0, 0)
    }
}
