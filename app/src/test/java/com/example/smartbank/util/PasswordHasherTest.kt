package com.example.smartbank.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test
    fun correctPasswordVerifies() {
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash("secret123", salt)
        assertTrue(PasswordHasher.verify("secret123", salt, hash))
        assertFalse(PasswordHasher.verify("wrong", salt, hash))
    }

    @Test
    fun verificationIsCaseSensitive() {
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash("Secret123", salt)
        assertFalse(PasswordHasher.verify("secret123", salt, hash))
    }

    @Test
    fun hashingIsDeterministicForSameSalt() {
        val salt = PasswordHasher.newSalt()
        assertEquals(
            PasswordHasher.hash("bankPass!2026", salt),
            PasswordHasher.hash("bankPass!2026", salt)
        )
    }

    @Test
    fun saltsAreRandomAndChangeTheHash() {
        val a = PasswordHasher.newSalt()
        val b = PasswordHasher.newSalt()
        assertNotEquals(a, b)
        assertNotEquals(PasswordHasher.hash("same", a), PasswordHasher.hash("same", b))
    }

    @Test
    fun hashIs64CharLowercaseHexAndNeverPlaintext() {
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash("pw", salt)
        assertEquals(64, hash.length)
        assertTrue(Regex("^[0-9a-f]{64}$").matches(hash))
        assertFalse(hash.contains("pw"))
    }
}
