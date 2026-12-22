package com.example.smartbank.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorTest {

    @Test
    fun emails() {
        assertTrue(Validator.isEmail("student@nu.edu.eg"))
        assertTrue(Validator.isEmail("  user.name+tag@example.com  "))
        assertFalse(Validator.isEmail("student@"))
        assertFalse(Validator.isEmail("@example.com"))
        assertFalse(Validator.isEmail("not an email"))
        assertFalse(Validator.isEmail("user@domain.c"))
    }

    @Test
    fun egyptianMobiles() {
        assertTrue(Validator.isMobile("01012345678"))
        assertTrue(Validator.isMobile("01112345678"))
        assertTrue(Validator.isMobile("01212345678"))
        assertTrue(Validator.isMobile("01512345678"))
        assertTrue(Validator.isMobile("  01099998888 "))
        assertFalse(Validator.isMobile("01312345678"))
        assertFalse(Validator.isMobile("0101234567"))
        assertFalse(Validator.isMobile("010123456789"))
        assertFalse(Validator.isMobile("1012345678"))
    }

    @Test
    fun passwordsAndNames() {
        assertTrue(Validator.isPassword("abcdef"))
        assertTrue(Validator.isPassword("StrongP@ss123"))
        assertFalse(Validator.isPassword("abcde"))
        assertFalse(Validator.isPassword(""))
        assertTrue(Validator.isName("Ali"))
        assertTrue(Validator.isName("  Sara Ahmed  "))
        assertFalse(Validator.isName("Al"))
        assertFalse(Validator.isName("   "))
    }

    @Test
    fun amountsAndBalance() {
        assertTrue(Validator.isValidAmount(1))
        assertTrue(Validator.isValidAmount(Validator.MAX_AMOUNT))
        assertFalse(Validator.isValidAmount(0))
        assertFalse(Validator.isValidAmount(-100))
        assertFalse(Validator.isValidAmount(Validator.MAX_AMOUNT + 1))

        assertTrue(Validator.canAfford(1_000, 1))
        assertTrue(Validator.canAfford(1_000, 1_000))
        assertFalse(Validator.canAfford(1_000, 1_001))
        assertFalse(Validator.canAfford(1_000, 0))
        assertFalse(Validator.canAfford(1_000, -50))
        assertFalse(Validator.canAfford(0, 1))
    }
}
