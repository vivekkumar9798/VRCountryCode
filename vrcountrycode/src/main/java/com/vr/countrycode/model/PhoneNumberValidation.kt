package com.vr.countrycode.model

enum class PhoneNumberStatus {
    EMPTY,
    TOO_SHORT,
    TOO_LONG,
    INVALID,
    WRONG_COUNTRY,
    NOT_MOBILE,
    VALID,
}

enum class PhoneNumberKind {
    MOBILE,
    FIXED_LINE,
    FIXED_LINE_OR_MOBILE,
    TOLL_FREE,
    PREMIUM_RATE,
    SHARED_COST,
    VOIP,
    PERSONAL_NUMBER,
    PAGER,
    UAN,
    VOICEMAIL,
    UNKNOWN,
}

data class PhoneNumberValidation(
    val status: PhoneNumberStatus,
    val kind: PhoneNumberKind = PhoneNumberKind.UNKNOWN,
    val e164: String? = null,
    val detectedIso: String? = null,
) {
    val isValid: Boolean
        get() = status == PhoneNumberStatus.VALID

    val isDefinitelyWrong: Boolean
        get() = status == PhoneNumberStatus.TOO_LONG ||
            status == PhoneNumberStatus.WRONG_COUNTRY ||
            status == PhoneNumberStatus.NOT_MOBILE

    companion object {
        @JvmField
        val EMPTY = PhoneNumberValidation(PhoneNumberStatus.EMPTY)
    }
}
