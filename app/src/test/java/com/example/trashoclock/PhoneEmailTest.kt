package com.example.trashoclock

import com.example.trashoclock.auth.normalizePhone
import com.example.trashoclock.auth.phoneToEmail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneEmailTest {
    @Test
    fun commonFormatsNormalizeTo63() {
        listOf("9171234567", "09171234567", "639171234567", "+63 917 123 4567", "0917-123-4567").forEach {
            assertEquals(it, "639171234567", normalizePhone(it))
        }
    }

    @Test
    fun wrongLengthIsRejected() {
        assertNull(normalizePhone("917123456"))
        assertNull(normalizePhone("19171234567"))
        assertNull(normalizePhone(""))
    }

    @Test
    fun emailUsesNormalizedDigits() {
        assertEquals("639171234567@trashoclock.app", phoneToEmail(normalizePhone("+63 917 123 4567")!!))
    }
}
