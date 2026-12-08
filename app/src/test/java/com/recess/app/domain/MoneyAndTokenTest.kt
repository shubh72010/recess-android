package com.recess.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom

class MoneyAndTokenTest {

    @Test
    fun `paise format as rupees without stray decimals`() {
        assertEquals("₹30", formatPaise(3000))
        assertEquals("₹40.50", formatPaise(4050))
        assertEquals("₹0.99", formatPaise(99))
        assertEquals("-₹12", formatPaise(-1200))
    }

    @Test
    fun `generated tokens are stable, readable and unambiguous`() {
        val token = CollectionTokens.generate(SecureRandom(), "RC")
        assertEquals(8, token.length)
        assertTrue(token.startsWith("RC-"))
        val body = token.removePrefix("RC-")
        assertFalse(body.any { it in "O0I1" })
        assertEquals(token, CollectionTokens.normalize(token))
    }

    @Test
    fun `typed tokens are normalised before matching`() {
        assertEquals("RC-4K7PD", CollectionTokens.normalize(" rc-4k7pd "))
        assertEquals("RC-4K7PD", CollectionTokens.normalize("RC4K7PD"))
        assertEquals("RC-4K7PD", CollectionTokens.normalize("rc 4k7 pd"))
    }
}
