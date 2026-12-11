package com.vr.countrycode.compose

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.vr.countrycode.core.R
import com.vr.countrycode.util.PhoneNumberHelper
import com.vr.countrycode.util.ValidationMessages

@Composable
fun VRPhoneNumberField(
    state: PhoneNumberState,
    modifier: Modifier = Modifier,
    label: String? = null,
    preferredIsos: List<String> = emptyList(),
    showStatus: Boolean = true,
    enablePhoneNumberHint: Boolean = false,
    enabled: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(),
    onDone: () -> Unit = {},
    placeholder: String? = stringResource(R.string.vrcc_phone_placeholder),
    showExampleNumber: Boolean = false,
    pickerColors: VRCountryCodeColors = VRCountryCodeDefaults.colors(),
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    var hintRequested by rememberSaveable { mutableStateOf(false) }
    val launchHint = rememberPhoneNumberHintLauncher(onResult = state::setNumber)

    LaunchedEffect(focused) {
        if (enablePhoneNumberHint && focused && state.isEmpty && !hintRequested) {
            hintRequested = true
            launchHint()
        }
    }

    val example = remember(state.country, showExampleNumber) {
        if (showExampleNumber) PhoneNumberHelper.exampleHint(context, state.country.iso) else null
    }
    val placeholderText = example ?: placeholder
    val digitCount = PhoneNumberHelper.digitsOf(state.text).length
    val expectedLength = state.country.max.toIntOrNull() ?: Int.MAX_VALUE
    val validation = state.validation
    val showError = ValidationMessages.shouldShowError(validation, focused, digitCount, expectedLength)
    val errorText = if (showError) ValidationMessages.errorMessage(context, validation, state.country) else null

    OutlinedTextField(
        value = state.textFieldValue,
        onValueChange = state::onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = label?.let { { Text(it) } },
        placeholder = placeholderText?.let { { Text(it) } },
        leadingIcon = {
            VRCountryCodePicker(
                selectedCountry = state.country,
                onCountrySelected = state::selectCountry,
                modifier = Modifier.padding(start = 8.dp),
                preferredIsos = preferredIsos,
                onlyIsos = state.onlyIsos,
                excludedIsos = state.excludedIsos,
                enabled = enabled,
                colors = pickerColors,
            )
        },
        trailingIcon = {
            if (!state.isEmpty && enabled) {
                IconButton(onClick = state::clear) {
                    Icon(
                        painter = painterResource(R.drawable.vrcc_ic_clear),
                        contentDescription = stringResource(R.string.vrcc_cd_clear),
                    )
                }
            }
        },
        supportingText = if (showStatus) {
            {
                Text(
                    text = when {
                        state.isValid -> stringResource(R.string.vrcc_status_valid)
                        errorText != null -> errorText
                        else -> stringResource(R.string.vrcc_status_empty)
                    },
                    color = when {
                        state.isValid -> MaterialTheme.colorScheme.primary
                        showError -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        } else {
            null
        },
        isError = showError,
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = colors,
        textStyle = textStyle.copy(textDirection = TextDirection.Ltr),
        interactionSource = interactionSource,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (state.isValid) onDone() }),
    )
}
