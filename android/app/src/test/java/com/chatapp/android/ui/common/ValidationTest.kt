package com.chatapp.android.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidationTest {
    @Test
    fun `username needs at least three non-blank characters`() {
        assertEquals("Username must be at least 3 characters", Validation.username("ab"))
        assertEquals("Username must be at least 3 characters", Validation.username("   "))
        assertNull(Validation.username("abc"))
        assertNull(Validation.username("  abc  "))
    }

    @Test
    fun `email must look like an address`() {
        assertNull(Validation.email("user@example.com"))
        assertNull(Validation.email("  user@example.com  "))
        assertEquals("Enter a valid email address", Validation.email("user"))
        assertEquals("Enter a valid email address", Validation.email("user@example"))
        assertEquals("Enter a valid email address", Validation.email("user example@test.com"))
    }

    @Test
    fun `password rules are all reported`() {
        assertEquals("Password must be at least 8 characters", Validation.password("Ab1!"))
        assertEquals("Password needs an uppercase letter", Validation.password("abcdefg1!"))
        assertEquals("Password needs a lowercase letter", Validation.password("ABCDEFG1!"))
        assertEquals("Password needs a number", Validation.password("Abcdefgh!"))
        assertEquals("Password needs a special character", Validation.password("Abcdefg1"))
        assertNull(Validation.password("Abcdefg1!"))
    }
}
