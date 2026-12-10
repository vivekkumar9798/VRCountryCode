package com.vr.countrycode.hint

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest
import com.google.android.gms.auth.api.identity.Identity
import java.util.concurrent.atomic.AtomicInteger

class PhoneNumberHintLauncher(
    private val activity: ComponentActivity,
    key: String = "vrcc_phone_hint_${counter.incrementAndGet()}",
    private val onResult: (String?) -> Unit,
) {

    private val launcher: ActivityResultLauncher<IntentSenderRequest> =
        activity.activityResultRegistry.register(key, ActivityResultContracts.StartIntentSenderForResult()) { result ->
            val number = if (result.resultCode == Activity.RESULT_OK) {
                runCatching { Identity.getSignInClient(activity).getPhoneNumberFromIntent(result.data) }.getOrNull()
            } else {
                null
            }
            onResult(number)
        }

    fun launch(onUnavailable: () -> Unit = {}) {
        Identity.getSignInClient(activity)
            .getPhoneNumberHintIntent(GetPhoneNumberHintIntentRequest.builder().build())
            .addOnSuccessListener { pendingIntent ->
                runCatching { launcher.launch(IntentSenderRequest.Builder(pendingIntent).build()) }
                    .onFailure {
                        Log.w(TAG, "Phone number hint could not start", it)
                        onUnavailable()
                    }
            }
            .addOnFailureListener {
                Log.w(TAG, "Phone number hint unavailable", it)
                onUnavailable()
            }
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
