package com.vr.countrycode

import com.vr.countrycode.model.Country
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CountryTest {

    private fun country(iso: String, code: String, name: String, area: String = "", english: String = name) =
        Country(iso, code, name, "10", "10", area, english)

    @Test
    fun flagIsBuiltFromIso() {
        assertEquals("🇮🇳", country("in", "91", "India").flag)
        assertEquals("", country("x", "0", "Bad").flag)
    }

    @Test
    fun searchIgnoresAccentsAndPunctuation() {
        assertTrue(country("ax", "358", "Åland Islands").matches("aland"))
        assertTrue(country("ci", "225", "Côte d'Ivoire").matches("cote d ivoire"))
        assertTrue(country("cw", "599", "Curaçao").matches("curacao"))
    }

    @Test
    fun searchUsesEnglishNameForLocalizedList() {
        assertTrue(country("de", "49", "Германия", english = "Germany").matches("germ"))
    }

    @Test
    fun searchByDialCodeIncludingAreaCode() {
        val jamaica = country("jm", "1", "Jamaica", area = "876")
        assertTrue(jamaica.matches("+1876"))
        assertTrue(jamaica.matches("1"))
        assertFalse(jamaica.matches("44"))
        assertFalse(country("in", "91", "India").matches("92"))
        assertTrue(country("in", "91", "India").matches("+91"))
    }
}
