package com.vr.countrycode

import android.content.res.Configuration
import android.view.ContextThemeWrapper
import android.view.KeyEvent
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.core.content.ContextCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.vr.countrycode.compose.PhoneNumberState
import com.vr.countrycode.util.CountryUtils
import com.vr.countrycode.view.VRPhoneInputLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class WorstCaseTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val appContext = instrumentation.targetContext
    private val context = ContextThemeWrapper(appContext, com.google.android.material.R.style.Theme_Material3_DayNight)

    private fun onMain(block: () -> Unit) = instrumentation.runOnMainSync(block)

    @Test
    fun backspaceOnSeparatorDeletesPreviousDigitInXml() = onMain {
        val layout = VRPhoneInputLayout(context)
        layout.picker.setCountryForNameCode("jm")
        layout.setNumber("8765551234")
        val edit = layout.editText
        assertEquals("(876) 555-1234", edit.text.toString())
        edit.setSelection(10)
        edit.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
        edit.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
        assertEquals("876555123".length, edit.text.count(Char::isDigit))
        assertEquals("(876) 551-234", edit.text.toString())
    }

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
    fun countryNamesFollowUserLanguageAndSortCorrectly() {
        val config = Configuration(appContext.resources.configuration).apply { setLocale(Locale.FRENCH) }
        val french = appContext.createConfigurationContext(config)
        val countries = CountryUtils.getAllCountries(french)
        assertEquals("Allemagne", countries.first { it.iso == "de" }.name)
        assertEquals("Germany", countries.first { it.iso == "de" }.englishName)
        val names = countries.map { it.name }
        val egypt = names.indexOf("Égypte")
        assertTrue(egypt > names.indexOf("Danemark"))
        assertTrue(egypt < names.indexOf("Espagne"))
        assertTrue(CountryUtils.getAllCountries(french).first { it.iso == "de" }.matches("germ"))
        assertEquals("Germany", CountryUtils.getAllCountries(appContext).first { it.iso == "de" }.name)
    }

    @Test
    fun everyCountryHasARealName() {
        CountryUtils.getAllCountries(appContext).forEach {
            assertTrue(it.iso, it.name.isNotBlank() && !it.name.equals(it.iso, ignoreCase = true))
        }
    }

    @Test
    fun validColorDiffersInDarkMode() {
        val night = Configuration(appContext.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
        }
        val day = Configuration(appContext.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
        }
        assertNotEquals(
            ContextCompat.getColor(appContext.createConfigurationContext(day), R.color.vrcc_valid),
            ContextCompat.getColor(appContext.createConfigurationContext(night), R.color.vrcc_valid),
        )
    }
}
