package com.countrycodemodule.ui.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import com.vr.countrycode.compose.VRPhoneNumberField
import com.vr.countrycode.compose.rememberPhoneNumberState

@Composable
fun PhoneNumberInput(
    onNumberChanged: (String?) -> Unit,
    onDone: () -> Unit,
) {
    val state = rememberPhoneNumberState(defaultIso = "IN", mobileOnly = true)

    LaunchedEffect(state) {
        snapshotFlow { state.e164 }.collect(onNumberChanged)
    }

    VRPhoneNumberField(
        state = state,
        preferredIsos = listOf("IN", "US", "CA", "GB", "AE"),
        enablePhoneNumberHint = true,
        onDone = onDone,
    )
}
