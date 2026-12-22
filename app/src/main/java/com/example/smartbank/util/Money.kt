package com.example.smartbank.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/**
 * All money in the app is a Long number of piasters (1 EGP = 100 piasters),
 * so there are no floating-point rounding errors in balances or transfers.
 */
object Money {

    /** Parses user input such as "1,250.75" into piasters. Returns null if invalid or has more than 2 decimals. */
    fun parse(text: String): Long? {
        val value = text.trim().replace(",", "").toBigDecimalOrNull() ?: return null
        if (value.stripTrailingZeros().scale() > 2) return null
        return try {
            value.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact()
        } catch (e: ArithmeticException) {
            null
        }
    }

    fun format(piasters: Long): String =
        String.format(Locale.US, "%,.2f", BigDecimal.valueOf(piasters, 2)) + " EGP"
}
