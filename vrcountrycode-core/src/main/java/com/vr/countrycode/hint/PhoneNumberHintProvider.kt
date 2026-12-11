package com.vr.countrycode.hint

import android.content.Context
import android.content.Intent
import android.content.IntentSender

interface PhoneNumberHintProvider {

    fun requestHint(context: Context, onReady: (IntentSender) -> Unit, onUnavailable: () -> Unit)

    fun readResult(context: Context, data: Intent?): String?

    companion object {
        private const val PLAY_SERVICES_PROVIDER = "com.vr.countrycode.hint.PlayServicesPhoneNumberHintProvider"

        @Volatile
        private var installed: PhoneNumberHintProvider? = null

        private val discovered: PhoneNumberHintProvider? by lazy {
            runCatching {
                Class.forName(PLAY_SERVICES_PROVIDER).getDeclaredConstructor().newInstance() as PhoneNumberHintProvider
            }.getOrNull()
        }

        @JvmStatic
        fun install(provider: PhoneNumberHintProvider?) {
            installed = provider
        }

        @JvmStatic
        fun current(): PhoneNumberHintProvider? = installed ?: discovered

        @JvmStatic
        val isAvailable: Boolean
            get() = current() != null
    }
}
