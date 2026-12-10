package com.vr.countrycode.compose

import android.app.Activity
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest
import com.google.android.gms.auth.api.identity.Identity

@Composable
fun rememberPhoneNumberHintLauncher(
    onUnavailable: () -> Unit = {},
    onResult: (String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val currentOnResult = rememberUpdatedState(onResult)
    val currentOnUnavailable = rememberUpdatedState(onUnavailable)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        runCatching { Identity.getSignInClient(context).getPhoneNumberFromIntent(result.data) }
            .getOrNull()
            ?.let { currentOnResult.value(it) }
    }
    return remember(context, launcher) {
        {
            Identity.getSignInClient(context)
                .getPhoneNumberHintIntent(GetPhoneNumberHintIntentRequest.builder().build())
                .addOnSuccessListener { pendingIntent ->
                    runCatching { launcher.launch(IntentSenderRequest.Builder(pendingIntent).build()) }
                        .onFailure { currentOnUnavailable.value() }
                }
                .addOnFailureListener {
                    Log.w("PhoneNumberHint", "Phone number hint unavailable", it)
                    currentOnUnavailable.value()
                }
        }
    }
}
