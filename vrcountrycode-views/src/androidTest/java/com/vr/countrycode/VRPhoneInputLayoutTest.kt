package com.vr.countrycode

import android.os.Parcelable
import android.util.SparseArray
import android.view.ContextThemeWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.vr.countrycode.core.R as CoreR
import com.vr.countrycode.view.VRPhoneInputLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VRPhoneInputLayoutTest {

    private val context = ContextThemeWrapper(
        InstrumentationRegistry.getInstrumentation().targetContext,
        com.google.android.material.R.style.Theme_Material3_DayNight,
    )

    private fun onMain(block: () -> Unit) = InstrumentationRegistry.getInstrumentation().runOnMainSync(block)

    @Test
    fun placeholderIsAMessageByDefault() = onMain {
        val layout = VRPhoneInputLayout(context)
        layout.picker.setCountryForNameCode("in")
        assertEquals(context.getString(CoreR.string.vrcc_phone_placeholder), layout.editText.hint.toString())
    }

    @Test
    fun exampleNumberFollowsSelectedCountryWhenEnabled() = onMain {
        val layout = VRPhoneInputLayout(context)
        layout.isExampleNumberShown = true
        layout.picker.setCountryForNameCode("jm")
        assertEquals("(876) 210-1234", layout.editText.hint.toString())
        layout.picker.setCountryForNameCode("in")
        assertEquals("081234 56789", layout.editText.hint.toString())
    }

    @Test
    fun customHintIsKept() = onMain {
        val layout = VRPhoneInputLayout(context)
        layout.picker.isHintEnabled = false
        layout.editText.hint = "Mobile"
        layout.picker.setCountryForNameCode("jm")
        assertEquals("Mobile", layout.editText.hint.toString())
    }

    @Test
    fun listenerReportsE164OnlyWhenValid() = onMain {
        val layout = VRPhoneInputLayout(context)
        layout.picker.setCountryForNameCode("in")
        val events = mutableListOf<Pair<String?, Boolean>>()
        layout.setOnPhoneNumberChangeListener { _, e164, valid -> events += e164 to valid }
        layout.setNumber("98765")
        assertNull(layout.number)
        layout.setNumber("9876543210")
        assertTrue(layout.isValid)
        assertEquals("+919876543210" to true, events.last())
        layout.clear()
        assertFalse(layout.isValid)
        assertEquals(null to false, events.last())
    }

    @Test
    fun internationalPasteSwitchesCountry() {
        lateinit var layout: VRPhoneInputLayout
        onMain {
            layout = VRPhoneInputLayout(context)
            layout.picker.setCountryForNameCode("in")
            layout.setNumber("+18765551234")
        }
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        onMain {
            assertEquals("jm", layout.country?.iso)
            assertEquals("+18765551234", layout.number)
        }
    }

    @Test
    fun stateSurvivesRecreation() = onMain {
        val first = VRPhoneInputLayout(context).apply { id = 777 }
        first.picker.setCountryForNameCode("jp")
        first.setNumber("09012345678")
        val container = SparseArray<Parcelable>()
        first.saveHierarchyState(container)

        val second = VRPhoneInputLayout(context).apply { id = 777 }
        second.restoreHierarchyState(container)
        assertEquals("jp", second.country?.iso)
        assertEquals("090-1234-5678", second.editText.text.toString())
        assertEquals("+819012345678", second.number)
    }
}
