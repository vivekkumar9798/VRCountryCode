package com.vr.countrycode.util

import android.content.Context
import android.text.Editable
import android.text.Selection
import android.text.TextWatcher

class PhoneNumberFormatWatcher(
    private val context: Context,
    val iso: String,
    val formatEnabled: Boolean = true,
    private val onInternationalNumber: (InternationalNumber) -> Unit = {},
    private val onAfterChanged: () -> Unit = {},
) : TextWatcher {

    private var selfChange = false
    private var removedSeparatorAt = -1

    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
        removedSeparatorAt = if (!selfChange && s != null && count == 1 && after == 0 &&
            start < s.length && !PhoneNumberHelper.isDialable(s[start])
        ) {
            start
        } else {
            -1
        }
    }

    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

    override fun afterTextChanged(s: Editable?) {
        if (selfChange || s == null) return
        val separatorAt = removedSeparatorAt
        removedSeparatorAt = -1
        if (formatEnabled && separatorAt >= 0) {
            PhoneNumberHelper.deleteDigitBeforeSeparator(s, separatorAt)?.let { (text, cursor) ->
                selfChange = true
                try {
                    s.replace(0, s.length, text)
                    Selection.setSelection(s, cursor.coerceIn(0, s.length))
                } finally {
                    selfChange = false
                }
            }
        }
        val international = PhoneNumberHelper.detectInternational(context, s)
        if (international != null) {
            onInternationalNumber(international)
            return
        }
        if (formatEnabled) reformat(s)
        onAfterChanged()
    }

    fun reformat(s: Editable) {
        val result = PhoneNumberHelper.formatAsYouType(context, iso, s, Selection.getSelectionEnd(s))
        if (result.text == s.toString()) return
        selfChange = true
        try {
            s.replace(0, s.length, result.text)
            Selection.setSelection(s, result.cursor.coerceIn(0, s.length))
        } finally {
            selfChange = false
        }
    }
}
