package com.example.smartbank

import kotlin.math.pow

/** Result of a loan calculation. All amounts are in EGP. */
data class LoanResult(
    val monthlyPayment: Double,
    val totalPayment: Double,
    val totalInterest: Double
)

/**
 * Pure calculation logic for the Loan Calculator (no Android classes),
 * so it can be unit tested on the development machine.
 *
 * Monthly payment (standard amortization formula):
 *   payment = P * r * (1 + r)^n / ((1 + r)^n - 1)
 * where P = loan amount, r = monthly rate (annual % / 12 / 100), n = months.
 */
object LoanCalculator {

    fun calculate(principal: Double, annualRatePercent: Double, months: Int): LoanResult {
        require(principal > 0) { "Loan amount must be greater than 0" }
        require(annualRatePercent >= 0) { "Interest rate cannot be negative" }
        require(months > 0) { "Duration must be at least 1 month" }

        val monthlyRate = annualRatePercent / 12 / 100
        val monthlyPayment = if (monthlyRate == 0.0) {
            principal / months
        } else {
            val factor = (1 + monthlyRate).pow(months)
            principal * monthlyRate * factor / (factor - 1)
        }

        val totalPayment = monthlyPayment * months
        return LoanResult(
            monthlyPayment = monthlyPayment,
            totalPayment = totalPayment,
            totalInterest = totalPayment - principal
        )
    }
}
