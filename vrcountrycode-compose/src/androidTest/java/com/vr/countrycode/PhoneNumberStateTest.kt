package com.vr.countrycode

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.vr.countrycode.compose.PhoneNumberState
import com.vr.countrycode.util.CountryUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhoneNumberStateTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val appContext = instrumentation.targetContext

    @Test
    fun backspaceOnSeparatorDeletesPreviousDigitInCompose() {
        val jm = CountryUtils.getByIso(appContext, "jm")!!
        val state = PhoneNumberState(appContext, jm, "", mobileOnly = false)
        state.setNumber("8765551234")
        assertEquals("(876) 555-1234", state.text)
        val old = state.textFieldValue.text
        val withoutDash = old.removeRange(9, 10)
        state.onValueChange(TextFieldValue(withoutDash, TextRange(9)))
        assertEquals("(876) 551-234", state.text)
    }

    @Test
    fun composeStateRespectsExclusions() {
        val us = CountryUtils.getByIso(appContext, "us")!!
        val state = PhoneNumberState(appContext, us, "", mobileOnly = false, excludedIsos = listOf("in"))
        state.setNumber("+919876543210")
        assertEquals("us", state.country.iso)
        state.setNumber("+447400123456")
        assertEquals("gb", state.country.iso)
        assertTrue(state.isValid)
        assertEquals(
            listOf("ca"),
            CountryUtils.filterCountries(CountryUtils.getAllCountries(appContext), listOf("CA", "US"), listOf("us")).map { it.iso },
        )
    }
}
