package com.vr.countrycode.model

import java.text.Normalizer
import java.util.Locale

data class Country(
    val iso: String,
    val phoneCode: String,
    val name: String,
    val min: String,
    val max: String,
    val areaCode: String = "",
    val englishName: String = name,
) {
    val isoUpper: String
        get() = iso.uppercase(Locale.ROOT)

    val flag: String
        get() {
            val code = isoUpper
            if (code.length != 2 || !code.all { it in 'A'..'Z' }) return ""
            return buildString {
                code.forEach { appendCodePoint(REGIONAL_INDICATOR_A + (it - 'A')) }
            }
        }

    val phoneCodeWithPlus: String
        get() = "+$phoneCode"

    val dialPrefix: String
        get() = phoneCode + areaCode

    fun matches(query: String): Boolean {
        val digits = query.trim().removePrefix("+").removePrefix("00")
        if (digits.isNotEmpty() && digits.all(Char::isDigit)) {
            return dialPrefix.startsWith(digits) || digits.startsWith(dialPrefix)
        }
        val normalized = query.normalizeForSearch()
        if (normalized.isEmpty()) return true
        return name.normalizeForSearch().contains(normalized) ||
            englishName.normalizeForSearch().contains(normalized) ||
            iso.equals(normalized, ignoreCase = true)
    }

    private companion object {
        const val REGIONAL_INDICATOR_A = 0x1F1E6
        val MARKS = Regex("\\p{Mn}+")
        val SEPARATORS = Regex("[\\s'’.,()-]+")

        fun String.normalizeForSearch(): String =
            Normalizer.normalize(trim(), Normalizer.Form.NFD)
                .replace(MARKS, "")
                .replace(SEPARATORS, " ")
                .lowercase(Locale.ROOT)
    }
}
