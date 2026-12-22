package com.example.smartbank.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorTest {

    @Test
    fun emails() {
        assertTrue(Validator.isEmail("student@nu.edu.eg"))
        assertFalse(Validator.isEmail("student@"))
        assertFalse(Validator.isEmail("not an email"))
    }

    @Test
    fun egyptianMobiles() {
        assertTrue(Validator.isMobile("01012345678"))
        assertFalse(Validator.isMobile("0131234567"))
        assertFalse(Validator.isMobile("1012345678"))
    }

    @Test
    fun passwordsAndNames() {
        assertTrue(Validator.isPassword("abcdef"))
        assertFalse(Validator.isPassword("abc"))
        assertTrue(Validator.isName("Ali"))
        assertFalse(Validator.isName("Al"))
    }

    @Test
    fun amountsAndBalance() {
        assertTrue(Validator.isValidAmount(1))
        assertFalse(Validator.isValidAmount(0))
        assertFalse(Validator.isValidAmount(Validator.MAX_AMOUNT + 1))
        assertTrue(Validator.canAfford(1_000, 1_000))
        assertFalse(Validator.canAfford(1_000, 1_001))
        assertFalse(Validator.canAfford(1_000, 0))
    }
}
