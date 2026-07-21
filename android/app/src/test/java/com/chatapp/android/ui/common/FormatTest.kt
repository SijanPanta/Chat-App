package com.chatapp.android.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatTest {
    @Test
    fun `null stays null`() {
        assertNull(formatDate(null))
    }

    @Test
    fun `unparseable values are returned unchanged`() {
        assertEquals("not-a-date", formatDate("not-a-date"))
    }

    @Test
    fun `iso instants are formatted`() {
        val formatted = formatDate("2026-12-11T10:15:30Z")
        assertNotNull(formatted)
        assertEquals(12, formatted?.length)
        assertTrue(formatted != "2026-12-11T10:15:30Z")
    }
}
