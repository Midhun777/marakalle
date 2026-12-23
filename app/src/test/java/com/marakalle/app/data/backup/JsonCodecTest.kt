package com.marakalle.app.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonCodecTest {

    @Test
    fun `round trips nested structures and Malayalam unicode`() {
        val payload = linkedMapOf<String, Any?>(
            "app" to "marakalle",
            "title" to "മറക്കല്ലേ \"Medicine\"\nDaily",
            "version" to 2L,
            "active" to true,
            "ratio" to 0.75,
            "empty" to null,
            "items" to listOf(1L, "two", linkedMapOf("ok" to false)),
        )
        val encoded = JsonCodec.stringify(payload, pretty = true)
        val decoded = JsonCodec.parse(encoded) as Map<*, *>

        assertEquals("marakalle", decoded["app"])
        assertEquals("മറക്കല്ലേ \"Medicine\"\nDaily", decoded["title"])
        assertEquals(2L, decoded["version"])
        assertEquals(true, decoded["active"])
        assertEquals(0.75, decoded["ratio"])
        assertNull(decoded["empty"])
        val items = decoded["items"] as List<*>
        assertEquals(3, items.size)
        assertEquals(false, (items[2] as Map<*, *>)["ok"])
        assertTrue(encoded.contains("\n"))
    }
}
