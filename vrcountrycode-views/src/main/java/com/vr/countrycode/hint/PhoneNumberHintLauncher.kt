package com.vr.countrycode.hint

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import java.util.concurrent.atomic.AtomicInteger

class PhoneNumberHintLauncher(
    private val activity: ComponentActivity,
    key: String = "vrcc_phone_hint_${counter.incrementAndGet()}",
    private val onResult: (String?) -> Unit,
) {

    private val launcher: ActivityResultLauncher<IntentSenderRequest> =
        activity.activityResultRegistry.register(key, ActivityResultContracts.StartIntentSenderForResult()) { result ->
            val provider = PhoneNumberHintProvider.current()
            val number = if (result.resultCode == Activity.RESULT_OK && provider != null) {
                runCatching { provider.readResult(activity, result.data) }.getOrNull()
            } else {
                null
            }
            onResult(number)
        }

    fun launch(onUnavailable: () -> Unit = {}) {
        val provider = PhoneNumberHintProvider.current()
        if (provider == null) {
            onUnavailable()
            return
        }
        provider.requestHint(
            activity,
            onReady = { sender ->
                runCatching { launcher.launch(IntentSenderRequest.Builder(sender).build()) }
                    .onFailure {
                        Log.w(TAG, "Phone number hint could not start", it)
                        onUnavailable()
                    }
            },
            onUnavailable = onUnavailable,
        )
    }

    fun unregister() = launcher.unregister()

    companion object {
        private const val TAG = "PhoneNumberHint"
        private val counter = AtomicInteger()

        @JvmStatic
        fun findActivity(context: Context): ComponentActivity? {
            var current: Context? = context
            while (current is ContextWrapper) {
                if (current is ComponentActivity) return current
                current = current.baseContext
            }
            return null
        }
    }
}
