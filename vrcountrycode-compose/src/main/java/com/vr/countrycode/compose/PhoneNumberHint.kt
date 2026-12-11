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
import com.vr.countrycode.hint.PhoneNumberHintProvider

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
        val provider = PhoneNumberHintProvider.current() ?: return@rememberLauncherForActivityResult
        runCatching { provider.readResult(context, result.data) }
            .getOrNull()
            ?.let { currentOnResult.value(it) }
    }
    return remember(context, launcher) {
        {
            val provider = PhoneNumberHintProvider.current()
            if (provider == null) {
                currentOnUnavailable.value()
            } else {
                provider.requestHint(
                    context,
                    onReady = { sender ->
                        runCatching { launcher.launch(IntentSenderRequest.Builder(sender).build()) }
                            .onFailure {
                                Log.w("PhoneNumberHint", "Phone number hint could not start", it)
                                currentOnUnavailable.value()
                            }
                    },
                    onUnavailable = { currentOnUnavailable.value() },
                )
            }
        }
    }
}
