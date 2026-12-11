package com.vr.countrycode

import android.os.Parcelable
import android.util.SparseArray
import android.view.ContextThemeWrapper
import android.widget.EditText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.vr.countrycode.util.CountryUtils
import com.vr.countrycode.view.VRCountryCodePicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VRCountryCodePickerTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = ContextThemeWrapper(instrumentation.targetContext, com.google.android.material.R.style.Theme_Material3_DayNight)

    private fun onMain(block: () -> Unit) = instrumentation.runOnMainSync(block)

    private fun newPicker(iso: String = "in"): Pair<VRCountryCodePicker, EditText> {
        val picker = VRCountryCodePicker(context)
        val input = EditText(context)
        picker.setCountryForNameCode(iso)
        picker.registerPhoneNumberTextView(input)
        return picker to input
    }

    @Test
    fun selectedCountrySurvivesStateRestore() = onMain {
        val (picker, _) = newPicker("jp")
        picker.id = PICKER_ID
        val state = SparseArray<Parcelable>()
        picker.saveHierarchyState(state)
        val (restored, _) = newPicker("in")
        restored.id = PICKER_ID
        restored.restoreHierarchyState(state)
        assertEquals("jp", restored.selectedCountry?.iso)
    }

    @Test
    fun changingCountryRevalidatesAndReformats() = onMain {
        val (picker, input) = newPicker("in")
        val events = mutableListOf<Boolean>()
        picker.setPhoneNumberValidityListener { _, valid -> events += valid }
        input.setText("9876543210")
        assertTrue(picker.isValid)
        picker.setCountryForNameCode("jp")
        assertFalse(picker.isValid)
        assertEquals(false, events.last())
        assertNull(picker.number)
        input.setText("09012345678")
        assertEquals("090-1234-5678", input.text.toString())
        assertEquals("+819012345678", picker.number)
    }

    @Test
    fun fullNumberHasDigitsOnlyAndDropsTrunkPrefix() = onMain {
        val (picker, input) = newPicker("jp")
        input.setText("090-1234-5678")
        assertEquals("819012345678", picker.fullNumber)
        val (indian, indianInput) = newPicker("in")
        indianInput.setText("98765 43210")
        assertEquals("919876543210", indian.fullNumber)
    }

    @Test
    fun mobileOnlyModeRejectsLandline() = onMain {
        val (picker, input) = newPicker("in")
        input.setText("011 2345 6789")
        assertTrue(picker.isValid)
        picker.isMobileOnly = true
        assertFalse(picker.isValid)
    }

    @Test
    fun nanpCountryShowsPlusOneAndValidatesTenDigits() = onMain {
        val (picker, input) = newPicker("jm")
        assertEquals("1", picker.selectedCountryCode)
        input.setText("8765551234")
        assertTrue(picker.isValid)
        assertEquals("+18765551234", picker.number)
        assertEquals("jm", CountryUtils.getByIso(context, "jm")?.iso)
    }

    private companion object {
        const val PICKER_ID = 4242
    }
}
