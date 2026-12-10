package com.vr.countrycode.util

import android.content.Context
import io.michaelrocks.libphonenumber.android.NumberParseException
import io.michaelrocks.libphonenumber.android.PhoneNumberUtil
import io.michaelrocks.libphonenumber.android.PhoneNumberUtil.PhoneNumberType
import io.michaelrocks.libphonenumber.android.Phonenumber
import java.util.Locale

data class FormattedNumber(val text: String, val cursor: Int)

data class InternationalNumber(val iso: String, val nationalNumber: String)

object PhoneNumberHelper {

    @Volatile
    private var instance: PhoneNumberUtil? = null

    private val MOBILE_TYPES = setOf(PhoneNumberType.MOBILE, PhoneNumberType.FIXED_LINE_OR_MOBILE)

    @JvmStatic
    fun util(context: Context): PhoneNumberUtil =
        instance ?: synchronized(this) {
            instance ?: PhoneNumberUtil.createInstance(context.applicationContext).also { instance = it }
        }

    @JvmStatic
    fun digitsOf(text: CharSequence): String = text.filter(Char::isDigit).toString()

    @JvmStatic
    fun parse(context: Context, number: String, iso: String?): Phonenumber.PhoneNumber? {
        if (number.isBlank()) return null
        return try {
            util(context).parse(number, iso?.uppercase(Locale.ROOT))
        } catch (_: NumberParseException) {
            null
        }
    }

    @JvmStatic
    @JvmOverloads
    fun isValid(context: Context, number: String, iso: String, mobileOnly: Boolean = false): Boolean {
        val parsed = parse(context, number, iso) ?: return false
        return isValid(context, parsed, iso, mobileOnly)
    }

    @JvmStatic
    @JvmOverloads
    fun isValid(context: Context, number: Phonenumber.PhoneNumber, iso: String, mobileOnly: Boolean = false): Boolean {
        val util = util(context)
        if (!util.isValidNumberForRegion(number, iso.uppercase(Locale.ROOT))) return false
        return !mobileOnly || util.getNumberType(number) in MOBILE_TYPES
    }

    @JvmStatic
    fun formatE164(context: Context, number: String, iso: String): String? =
        parse(context, number, iso)?.let { util(context).format(it, PhoneNumberUtil.PhoneNumberFormat.E164) }

    @JvmStatic
    fun formatInternational(context: Context, number: String, iso: String?): String? =
        parse(context, number, iso)?.let { util(context).format(it, PhoneNumberUtil.PhoneNumberFormat.INTERNATIONAL) }

    @JvmStatic
    fun exampleHint(context: Context, iso: String): String? {
        val util = util(context)
        return util.getExampleNumberForType(iso.uppercase(Locale.ROOT), PhoneNumberType.MOBILE)
            ?.let { util.format(it, PhoneNumberUtil.PhoneNumberFormat.NATIONAL) }
    }

    @JvmStatic
    fun regionForNumber(context: Context, fullNumber: String): String? {
        val digits = digitsOf(fullNumber)
        if (digits.isEmpty()) return null
        val parsed = parse(context, "+$digits", null) ?: return null
        return util(context).getRegionCodeForNumber(parsed)
    }

    @JvmStatic
    fun detectInternational(context: Context, text: CharSequence): InternationalNumber? {
        val raw = text.trim().toString()
        val international = when {
            raw.startsWith("+") -> "+" + digitsOf(raw)
            raw.startsWith("00") -> "+" + digitsOf(raw).removePrefix("00")
            else -> return null
        }
        val parsed = parse(context, international, null) ?: return null
        val util = util(context)
        if (!util.isValidNumber(parsed)) return null
        val region = util.getRegionCodeForNumber(parsed) ?: return null
        return InternationalNumber(region.lowercase(Locale.ROOT), util.getNationalSignificantNumber(parsed))
    }

    @JvmStatic
    fun formatAsYouType(context: Context, iso: String, text: CharSequence, cursor: Int = text.length): FormattedNumber {
        val safeCursor = cursor.coerceIn(0, text.length)
        val digitsBeforeCursor = text.subSequence(0, safeCursor).count(::isDialable)
        val formatter = util(context).getAsYouTypeFormatter(iso.uppercase(Locale.ROOT))
        var formatted = ""
        text.forEach { if (isDialable(it)) formatted = formatter.inputDigit(it) }
        return FormattedNumber(formatted, cursorFor(formatted, digitsBeforeCursor))
    }

    private fun cursorFor(text: String, dialableCount: Int): Int {
        if (dialableCount == 0) return 0
        var seen = 0
        text.forEachIndexed { index, char ->
            if (isDialable(char)) {
                seen++
                if (seen == dialableCount) return index + 1
            }
        }
        return text.length
    }

    @JvmStatic
    fun deleteDigitBeforeSeparator(text: CharSequence, removedIndex: Int): Pair<String, Int>? {
        val target = (minOf(removedIndex, text.length) - 1 downTo 0).firstOrNull { isDialable(text[it]) } ?: return null
        val updated = StringBuilder(text).deleteCharAt(target).toString()
        return updated to target
    }

    internal fun isDialable(char: Char): Boolean = char.isDigit() || char == '+'
}
