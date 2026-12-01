package com.example.smartbank.util

/** Pure input checks, kept free of Android classes so they can be unit tested. */
object Validator {
    const val MIN_PASSWORD_LENGTH = 6

    /** Largest single transaction: 1,000,000 EGP (in piasters). */
    const val MAX_AMOUNT = 100_000_000L

    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val EGYPT_MOBILE = Regex("^01[0125][0-9]{8}$")

    fun isEmail(text: String) = EMAIL.matches(text.trim())

    fun isMobile(text: String) = EGYPT_MOBILE.matches(text.trim())

    fun isName(text: String) = text.trim().length >= 3

    fun isPassword(text: String) = text.length >= MIN_PASSWORD_LENGTH

    fun isValidAmount(piasters: Long) = piasters in 1..MAX_AMOUNT

    fun canAfford(balance: Long, amount: Long) = amount in 1..balance
}
