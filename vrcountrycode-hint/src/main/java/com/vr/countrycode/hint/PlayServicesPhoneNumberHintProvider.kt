package com.vr.countrycode.hint

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.util.Log
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest
import com.google.android.gms.auth.api.identity.Identity

class PlayServicesPhoneNumberHintProvider : PhoneNumberHintProvider {

    override fun requestHint(context: Context, onReady: (IntentSender) -> Unit, onUnavailable: () -> Unit) {
        Identity.getSignInClient(context)
            .getPhoneNumberHintIntent(GetPhoneNumberHintIntentRequest.builder().build())
            .addOnSuccessListener { pendingIntent -> onReady(pendingIntent.intentSender) }
            .addOnFailureListener {
                Log.w(TAG, "Phone number hint unavailable", it)
                onUnavailable()
            }
    }

    override fun readResult(context: Context, data: Intent?): String? =
        Identity.getSignInClient(context).getPhoneNumberFromIntent(data)

    private companion object {
        const val TAG = "PhoneNumberHint"
    }
}
