package com.example.smartbank.domain

data class CertificatePlan(val years: Int, val ratePercent: Double) {
    val label: String
        get() = "$years ${if (years == 1) "Year" else "Years"} Certificate - ${ratePercent.toInt()}%"
}

/** Amounts in EGP. ROI is a percentage of the invested amount. */
data class CertificateResult(val interest: Double, val maturity: Double, val roiPercent: Double)

/** Simple-interest calculator for savings certificates (pure Kotlin, unit tested). */
object CertificateCalculator {

    val PLANS = listOf(
        CertificatePlan(1, 20.0),
        CertificatePlan(3, 18.0),
        CertificatePlan(5, 16.0)
    )

    fun calculate(amount: Double, plan: CertificatePlan): CertificateResult {
        require(amount > 0) { "Amount must be greater than 0" }
        val interest = amount * (plan.ratePercent / 100) * plan.years
        return CertificateResult(interest, amount + interest, interest / amount * 100)
    }
}
