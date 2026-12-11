package com.vr.countrycode

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.vr.countrycode.model.PhoneNumberKind
import com.vr.countrycode.model.PhoneNumberStatus
import com.vr.countrycode.util.PhoneNumberHelper
import com.vr.countrycode.util.ValidationMessages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ValidationTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun check(number: String, iso: String, mobileOnly: Boolean = false) =
        PhoneNumberHelper.validate(context, number, iso, mobileOnly)

    @Test
    fun emptyInput() {
        assertEquals(PhoneNumberStatus.EMPTY, check("", "in").status)
        assertEquals(PhoneNumberStatus.EMPTY, check(" - ( )", "in").status)
    }

    @Test
    fun tooShortAndTooLong() {
        assertEquals(PhoneNumberStatus.TOO_SHORT, check("98765", "in").status)
        assertEquals(PhoneNumberStatus.TOO_LONG, check("98765432101234", "in").status)
    }

    @Test
    fun validMobileHasKindAndE164() {
        val result = check("98765 43210", "in", mobileOnly = true)
        assertTrue(result.isValid)
        assertEquals(PhoneNumberKind.MOBILE, result.kind)
        assertEquals("+919876543210", result.e164)
    }

    @Test
    fun landlineRejectedInMobileOnlyMode() {
        val result = check("011 2345 6789", "in", mobileOnly = true)
        assertEquals(PhoneNumberStatus.NOT_MOBILE, result.status)
        assertEquals(PhoneNumberKind.FIXED_LINE, result.kind)
        assertTrue(check("011 2345 6789", "in").isValid)
    }

    @Test
    fun numberFromAnotherCountryIsDetected() {
        val result = check("2015550123", "jm")
        assertEquals(PhoneNumberStatus.WRONG_COUNTRY, result.status)
        assertEquals("us", result.detectedIso)
        assertTrue(result.isDefinitelyWrong)
        val message = ValidationMessages.errorMessage(context, result, null)
        assertTrue(message, message.contains("United States"))
    }

    @Test
    fun tollFreeKind() {
        val result = check("800 234 5678", "us")
        assertTrue(result.isValid)
        assertEquals(PhoneNumberKind.TOLL_FREE, result.kind)
        assertFalse(check("800 234 5678", "us", mobileOnly = true).isValid)
    }

    @Test
    fun validateAgreesWithIsValid() {
        listOf("9876543210" to "in", "09012345678" to "jp", "8765551234" to "jm", "123" to "gb").forEach { (n, iso) ->
            assertEquals("$n/$iso", PhoneNumberHelper.isValid(context, n, iso), check(n, iso).isValid)
        }
    }

    @Test
    fun errorsWaitWhileTypingUnlessDefinitelyWrong() {
        val short = check("98765", "in")
        assertFalse(ValidationMessages.shouldShowError(short, focused = true, digitCount = 5, expectedLength = 10))
        assertTrue(ValidationMessages.shouldShowError(short, focused = false, digitCount = 5, expectedLength = 10))
        val wrong = check("2015550123", "jm")
        assertTrue(ValidationMessages.shouldShowError(wrong, focused = true, digitCount = 10, expectedLength = 10))
    }
}
