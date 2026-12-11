package com.vr.countrycode

import android.view.ContextThemeWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.vr.countrycode.compose.PhoneNumberState
import com.vr.countrycode.util.CountryUtils
import com.vr.countrycode.view.VRPhoneInputLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExclusionTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val appContext = instrumentation.targetContext
    private val context = ContextThemeWrapper(appContext, com.google.android.material.R.style.Theme_Material3_DayNight)

    @Test
    fun excludingSelectedCountryMovesSelection() = instrumentation.runOnMainSync {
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
    fun masterListLimitsCountries() = instrumentation.runOnMainSync {
        val layout = VRPhoneInputLayout(context)
        layout.picker.customMasterCountries = "us,ca,mx"
        layout.excludedCountries = "mx"
        assertEquals(listOf("ca", "us"), layout.picker.availableCountries().map { it.iso }.sorted())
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
