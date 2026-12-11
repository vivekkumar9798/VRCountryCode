package com.vr.countrycode.util

import android.content.Context
import com.vr.countrycode.core.R
import com.vr.countrycode.model.Country
import com.vr.countrycode.model.PhoneNumberStatus
import com.vr.countrycode.model.PhoneNumberValidation

object ValidationMessages {

    @JvmStatic
    fun errorMessage(context: Context, validation: PhoneNumberValidation, selected: Country?): String {
        val countryName = selected?.name.orEmpty()
        return when (validation.status) {
            PhoneNumberStatus.TOO_SHORT -> context.getString(R.string.vrcc_status_too_short)
            PhoneNumberStatus.TOO_LONG -> context.getString(R.string.vrcc_status_too_long)
            PhoneNumberStatus.NOT_MOBILE -> context.getString(R.string.vrcc_status_not_mobile)
            PhoneNumberStatus.WRONG_COUNTRY -> {
                val other = CountryUtils.getByIso(context, validation.detectedIso)?.name
                if (other != null) {
                    context.getString(R.string.vrcc_status_wrong_country, other)
                } else {
                    context.getString(R.string.vrcc_status_invalid, countryName)
                }
            }
            else -> context.getString(R.string.vrcc_status_invalid, countryName)
        }
    }

    @JvmStatic
    fun shouldShowError(validation: PhoneNumberValidation, focused: Boolean, digitCount: Int, expectedLength: Int): Boolean {
        if (validation.status == PhoneNumberStatus.EMPTY || validation.isValid) return false
        return !focused || validation.isDefinitelyWrong || digitCount >= expectedLength
    }
}
