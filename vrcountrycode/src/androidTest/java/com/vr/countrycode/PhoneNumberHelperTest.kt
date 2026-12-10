package com.vr.countrycode

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.vr.countrycode.util.CountryUtils
import com.vr.countrycode.util.PhoneNumberHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhoneNumberHelperTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun countryFromNumberUsesRealRegion() {
        assertEquals("jm", CountryUtils.getByNumber(context, "+1 876 555 1234")?.iso)
        assertEquals("us", CountryUtils.getByNumber(context, "+1 201 555 0123")?.iso)
        assertEquals("ca", CountryUtils.getByNumber(context, "+1 416 555 0123")?.iso)
        assertEquals("kz", CountryUtils.getByNumber(context, "+7 701 123 4567")?.iso)
        assertEquals("ru", CountryUtils.getByNumber(context, "+7 912 345 6789")?.iso)
        assertEquals("in", CountryUtils.getByNumber(context, "919876543210")?.iso)
    }

    @Test
    fun phoneCodeLookupPrefersMainRegion() {
        assertEquals("us", CountryUtils.getByPhoneCode(context, "1")?.iso)
        assertEquals("jm", CountryUtils.getByPhoneCode(context, "+1876")?.iso)
        assertEquals("gb", CountryUtils.getByPhoneCode(context, "44")?.iso)
    }

    @Test
    fun mobileOnlyRejectsLandline() {
        assertTrue(PhoneNumberHelper.isValid(context, "011 2345 6789", "in"))
        assertFalse(PhoneNumberHelper.isValid(context, "011 2345 6789", "in", mobileOnly = true))
        assertTrue(PhoneNumberHelper.isValid(context, "98765 43210", "in", mobileOnly = true))
    }

    @Test
    fun numberMustBelongToSelectedCountry() {
        assertFalse(PhoneNumberHelper.isValid(context, "+81 90 1234 5678", "in"))
    }

    @Test
    fun detectsPastedInternationalNumber() {
        val detected = PhoneNumberHelper.detectInternational(context, "+91 98765 43210")
        assertEquals("in", detected?.iso)
        assertEquals("9876543210", detected?.nationalNumber)
        assertEquals("jp", PhoneNumberHelper.detectInternational(context, "0081 90-1234-5678")?.iso)
        assertNull(PhoneNumberHelper.detectInternational(context, "98765 43210"))
        assertNull(PhoneNumberHelper.detectInternational(context, "+91 987"))
    }

    @Test
    fun formatsAsYouTypeAndKeepsCursor() {
        val result = PhoneNumberHelper.formatAsYouType(context, "jp", "09012345678")
        assertEquals("090-1234-5678", result.text)
        assertEquals(result.text.length, result.cursor)
        val middle = PhoneNumberHelper.formatAsYouType(context, "jp", "09012345678", cursor = 4)
        assertEquals(5, middle.cursor)
    }
}
