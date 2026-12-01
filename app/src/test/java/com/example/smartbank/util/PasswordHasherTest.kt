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
    fun saltsAreRandomAndChangeTheHash() {
        val a = PasswordHasher.newSalt()
        val b = PasswordHasher.newSalt()
        assertNotEquals(a, b)
        assertNotEquals(PasswordHasher.hash("same", a), PasswordHasher.hash("same", b))
    }

    @Test
    fun hashIsNeverThePlainPassword() {
        val salt = PasswordHasher.newSalt()
        assertEquals(64, PasswordHasher.hash("pw", salt).length)
    }
}
