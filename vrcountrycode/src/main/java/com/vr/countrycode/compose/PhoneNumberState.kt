package com.vr.countrycode.compose

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.vr.countrycode.model.Country
import com.vr.countrycode.util.CountryUtils
import com.vr.countrycode.util.PhoneNumberHelper

@Stable
class PhoneNumberState internal constructor(
    context: Context,
    initialCountry: Country,
    initialText: String,
    val mobileOnly: Boolean,
) {
    private val appContext = context.applicationContext

    var country: Country by mutableStateOf(initialCountry)
        private set

    var textFieldValue: TextFieldValue by mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length)))
        private set

    val text: String
        get() = textFieldValue.text

    val isEmpty: Boolean by derivedStateOf { PhoneNumberHelper.digitsOf(text).isEmpty() }

    val isValid: Boolean by derivedStateOf {
        PhoneNumberHelper.isValid(appContext, text, country.iso, mobileOnly)
    }

    val e164: String? by derivedStateOf {
        if (isValid) PhoneNumberHelper.formatE164(appContext, text, country.iso) else null
    }

    fun selectCountry(newCountry: Country) {
        country = newCountry
        val formatted = PhoneNumberHelper.formatAsYouType(appContext, newCountry.iso, text)
        textFieldValue = TextFieldValue(formatted.text, TextRange(formatted.cursor))
    }

    fun onValueChange(value: TextFieldValue) {
        val old = textFieldValue
        if (value.selection.collapsed && old.selection.collapsed &&
            value.text.length == old.text.length - 1 &&
            PhoneNumberHelper.digitsOf(value.text) == PhoneNumberHelper.digitsOf(old.text)
        ) {
            val removedAt = value.selection.start
            PhoneNumberHelper.deleteDigitBeforeSeparator(value.text, removedAt)?.let { (text, cursor) ->
                setFormatted(text, cursor)
                return
            }
        }
        PhoneNumberHelper.detectInternational(appContext, value.text)?.let { detected ->
            CountryUtils.getByIso(appContext, detected.iso)?.let { found ->
                country = found
                setFormatted(detected.nationalNumber, detected.nationalNumber.length)
                return
            }
        }
        setFormatted(value.text, value.selection.end)
    }

    fun setNumber(number: String) {
        onValueChange(TextFieldValue(number, TextRange(number.length)))
    }

    fun clear() {
        textFieldValue = TextFieldValue()
    }

    private fun setFormatted(raw: String, cursor: Int) {
        val formatted = PhoneNumberHelper.formatAsYouType(appContext, country.iso, raw, cursor)
        textFieldValue = TextFieldValue(formatted.text, TextRange(formatted.cursor))
    }

    companion object {
        internal fun saver(context: Context, mobileOnly: Boolean) = listSaver<PhoneNumberState, String>(
            save = { listOf(it.country.iso, it.text) },
            restore = { saved ->
                val country = CountryUtils.getByIso(context, saved[0]) ?: CountryUtils.detectCountry(context)
                PhoneNumberState(context, country, saved[1], mobileOnly)
            },
        )
    }
}

@Composable
fun rememberPhoneNumberState(
    defaultIso: String? = null,
    mobileOnly: Boolean = false,
    initialNumber: String = "",
): PhoneNumberState {
    val context = LocalContext.current
    return rememberSaveable(mobileOnly, saver = PhoneNumberState.saver(context, mobileOnly)) {
        val country = CountryUtils.getByIso(context, defaultIso) ?: CountryUtils.detectCountry(context)
        PhoneNumberState(context, country, "", mobileOnly).also {
            if (initialNumber.isNotBlank()) it.setNumber(initialNumber)
        }
    }
}
