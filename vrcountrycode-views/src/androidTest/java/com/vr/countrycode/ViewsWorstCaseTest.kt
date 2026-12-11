package com.vr.countrycode

import android.view.ContextThemeWrapper
import android.view.KeyEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.vr.countrycode.view.VRPhoneInputLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ViewsWorstCaseTest {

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
    fun excludingSelectedCountryMovesSelection() = onMain {
        val layout = VRPhoneInputLayout(context)
        layout.picker.setCountryForNameCode("in")
        layout.excludedCountries = "IN, PK"
        assertNotEquals("in", layout.country?.iso)
        assertFalse(layout.picker.availableCountries().any { it.iso == "in" || it.iso == "pk" })
        layout.picker.setCountryForNameCode("pk")
        assertNotEquals("pk", layout.country?.iso)
    }

    @Test
    fun pastedNumberFromExcludedCountryDoesNotSwitch() {
        lateinit var layout: VRPhoneInputLayout
        instrumentation.runOnMainSync {
            layout = VRPhoneInputLayout(context)
            layout.picker.setCountryForNameCode("us")
            layout.excludedCountries = "in"
            layout.setNumber("+919876543210")
        }
        instrumentation.waitForIdleSync()
        instrumentation.runOnMainSync {
            assertEquals("us", layout.country?.iso)
            assertFalse(layout.isValid)
        }
    }

    @Test
    fun masterListLimitsCountries() = onMain {
        val layout = VRPhoneInputLayout(context)
        layout.picker.customMasterCountries = "us,ca,mx"
        layout.excludedCountries = "mx"
        assertEquals(listOf("ca", "us"), layout.picker.availableCountries().map { it.iso }.sorted())
    }
}
