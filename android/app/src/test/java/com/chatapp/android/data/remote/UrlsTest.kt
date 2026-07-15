package com.chatapp.android.data.remote

import com.chatapp.android.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlsTest {
    @Test
    fun `blank paths have no image`() {
        assertNull(Urls.image(null))
        assertNull(Urls.image(""))
        assertNull(Urls.image("   "))
    }

    @Test
    fun `absolute urls are kept`() {
        assertEquals("http://example.com/a.png", Urls.image("http://example.com/a.png"))
        assertEquals("https://example.com/a.png", Urls.image("https://example.com/a.png"))
    }

    @Test
    fun `relative paths are served from the api host`() {
        assertEquals(BuildConfig.BASE_URL + "/uploads/a.png", Urls.image("/uploads/a.png"))
    }
}
