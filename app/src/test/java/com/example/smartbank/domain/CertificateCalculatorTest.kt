package com.example.smartbank.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CertificateCalculatorTest {

    @Test
    fun oneYearAtTwentyPercent() {
        val result = CertificateCalculator.calculate(100_000.0, CertificatePlan(1, 20.0))
        assertEquals(20_000.0, result.interest, 0.001)
        assertEquals(120_000.0, result.maturity, 0.001)
        assertEquals(20.0, result.roiPercent, 0.001)
    }

    @Test
    fun threeYearsIsSimpleInterest() {
        val result = CertificateCalculator.calculate(50_000.0, CertificatePlan(3, 18.0))
        assertEquals(27_000.0, result.interest, 0.001)
        assertEquals(77_000.0, result.maturity, 0.001)
        assertEquals(54.0, result.roiPercent, 0.001)
    }

    @Test
    fun allDefaultPlansProducePositiveReturn() {
        assertTrue(CertificateCalculator.PLANS.isNotEmpty())
        CertificateCalculator.PLANS.forEach { plan ->
            val result = CertificateCalculator.calculate(10_000.0, plan)
            assertTrue(result.interest > 0.0)
            assertEquals(10_000.0 + result.interest, result.maturity, 0.001)
        }
    }

    @Test
    fun planLabelsAreReadable() {
        assertEquals("1 Year Certificate - 20%", CertificateCalculator.PLANS[0].label)
        assertEquals("3 Years Certificate - 18%", CertificateCalculator.PLANS[1].label)
    }

    @Test(expected = IllegalArgumentException::class)
    fun zeroAmountIsRejected() {
        CertificateCalculator.calculate(0.0, CertificatePlan(1, 20.0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeAmountIsRejected() {
        CertificateCalculator.calculate(-1_000.0, CertificatePlan(1, 20.0))
    }
}
