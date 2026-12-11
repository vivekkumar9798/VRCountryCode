package com.vr.countrycode

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vr.countrycode.compose.PhoneNumberState
import com.vr.countrycode.compose.VRCountryCodeDefaults
import com.vr.countrycode.compose.VRPhoneNumberField
import com.vr.countrycode.compose.rememberPhoneNumberState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhoneNumberFieldUiTest {

    @get:Rule
    val rule = createComposeRule()

    private lateinit var state: PhoneNumberState

    private fun show(defaultIso: String, mobileOnly: Boolean = false) {
        rule.setContent {
            MaterialTheme {
                state = rememberPhoneNumberState(defaultIso = defaultIso, mobileOnly = mobileOnly)
                VRPhoneNumberField(state = state)
            }
        }
    }

    private val field get() = rule.onNode(hasSetTextAction())

    @Test
    fun typingFormatsAndValidates() {
        show("in")
        rule.onNodeWithText("Select your country and enter your number").assertIsDisplayed()
        field.performTextInput("9876543210")
        rule.onNodeWithText("98765 43210").assertIsDisplayed()
        rule.onNodeWithText("Looks good").assertIsDisplayed()
        assertEquals("+919876543210", state.e164)
    }

    @Test
    fun partialNumberShowsNoErrorWhileTyping() {
        show("in")
        field.performTextInput("98765")
        rule.onNodeWithText("Select your country and enter your number").assertIsDisplayed()
        rule.onNodeWithText("Number is too short").assertDoesNotExist()
    }

    @Test
    fun wrongCountryMessageShowsImmediately() {
        show("jm")
        field.performTextInput("2015550123")
        rule.onNodeWithText("This looks like a number from United States").assertIsDisplayed()
        field.performTextClearance()
        rule.onNodeWithText("Select your country and enter your number").assertIsDisplayed()
    }

    @Test
    fun landlineRejectedInMobileOnlyMode() {
        show("in", mobileOnly = true)
        field.performTextInput("01123456789")
        rule.onNodeWithText("Enter a mobile number").assertIsDisplayed()
        assertEquals(null, state.e164)
    }

    @Test
    fun pasteInternationalSwitchesCountry() {
        show("us")
        field.performTextInput("+81 90 1234 5678")
        rule.onNodeWithText("Looks good").assertIsDisplayed()
        assertEquals("jp", state.country.iso)
        assertEquals("+819012345678", state.e164)
    }

    @Test
    fun placeholderIsAMessageNotANumber() {
        show("in")
        rule.onNodeWithText("Enter mobile number").assertIsDisplayed()
        rule.onNodeWithText("081234 56789").assertDoesNotExist()
    }

    @Test
    fun exampleNumberShownWhenEnabled() {
        rule.setContent {
            MaterialTheme {
                state = rememberPhoneNumberState(defaultIso = "in")
                VRPhoneNumberField(state = state, showExampleNumber = true)
            }
        }
        rule.onNodeWithText("081234 56789").assertIsDisplayed()
    }

    @Test
    fun customPickerColorsOpenTheSheet() {
        rule.setContent {
            MaterialTheme {
                state = rememberPhoneNumberState(defaultIso = "in")
                VRPhoneNumberField(
                    state = state,
                    pickerColors = VRCountryCodeDefaults.colors(
                        textColor = Color.Red,
                        sheetContainerColor = Color.White,
                        sectionHeaderColor = Color.Blue,
                    ),
                )
            }
        }
        rule.onNodeWithText("+91").performClick()
        rule.onNodeWithText("Select Country").assertIsDisplayed()
    }
}
