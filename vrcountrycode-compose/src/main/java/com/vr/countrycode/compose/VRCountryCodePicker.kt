package com.vr.countrycode.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vr.countrycode.core.R
import com.vr.countrycode.model.Country
import com.vr.countrycode.util.CountryUtils
import kotlinx.coroutines.launch

@Composable
fun rememberCountries(): List<Country> {
    val context = LocalContext.current
    val locales = LocalConfiguration.current.locales
    return remember(locales) { CountryUtils.getAllCountries(context) }
}

@Composable
fun rememberDetectedCountry(defaultIso: String? = null): Country {
    val context = LocalContext.current
    return remember(defaultIso) {
        CountryUtils.getByIso(context, defaultIso) ?: CountryUtils.detectCountry(context)
    }
}

@Composable
fun VRCountryCodePicker(
    selectedCountry: Country,
    onCountrySelected: (Country) -> Unit,
    modifier: Modifier = Modifier,
    preferredIsos: List<String> = emptyList(),
    showFlag: Boolean = true,
    showNameCode: Boolean = false,
    showPhoneCode: Boolean = true,
    showArrow: Boolean = true,
    showRecent: Boolean = true,
    enabled: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    onlyIsos: List<String> = emptyList(),
    excludedIsos: List<String> = emptyList(),
    colors: VRCountryCodeColors = VRCountryCodeDefaults.colors(),
) {
    var showSheet by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(R.string.vrcc_cd_picker, selectedCountry.name, selectedCountry.phoneCodeWithPlus)

    Row(
        modifier = modifier
            .clickable(enabled = enabled, role = Role.Button) { showSheet = true }
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (showFlag && selectedCountry.flag.isNotEmpty()) {
            Text(text = selectedCountry.flag, style = textStyle)
        }
        val label = listOfNotNull(
            selectedCountry.isoUpper.takeIf { showNameCode },
            selectedCountry.phoneCodeWithPlus.takeIf { showPhoneCode },
        ).joinToString(" ")
        if (label.isNotEmpty()) {
            Text(text = label, style = textStyle.copy(textDirection = TextDirection.Ltr), color = colors.textColor.takeOrElse { textStyle.color })
        }
        if (showArrow) {
            Icon(painter = painterResource(R.drawable.vrcc_ic_arrow_drop_down), contentDescription = null, tint = colors.arrowColor.takeOrElse { LocalContentColor.current })
        }
    }

    if (showSheet) {
        CountryPickerBottomSheet(
            onDismissRequest = { showSheet = false },
            onCountrySelected = {
                onCountrySelected(it)
                showSheet = false
            },
            preferredIsos = preferredIsos,
            onlyIsos = onlyIsos,
            excludedIsos = excludedIsos,
            selectedIso = selectedCountry.iso,
            showPhoneCode = showPhoneCode,
            showRecent = showRecent,
            colors = colors,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountryPickerBottomSheet(
    onDismissRequest: () -> Unit,
    onCountrySelected: (Country) -> Unit,
    modifier: Modifier = Modifier,
    preferredIsos: List<String> = emptyList(),
    selectedIso: String? = null,
    countries: List<Country> = rememberCountries(),
    showPhoneCode: Boolean = true,
    showRecent: Boolean = true,
    onlyIsos: List<String> = emptyList(),
    excludedIsos: List<String> = emptyList(),
    colors: VRCountryCodeColors = VRCountryCodeDefaults.colors(),
) {
    val context = LocalContext.current
    val sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }

    val available = remember(countries, onlyIsos, excludedIsos) {
        CountryUtils.filterCountries(countries, onlyIsos, excludedIsos)
    }
    val recent = remember(showRecent, available) {
        if (showRecent) {
            val allowed = available.mapTo(HashSet()) { it.iso }
            CountryUtils.getRecentCountries(context).filter { it.iso in allowed }
        } else {
            emptyList()
        }
    }
    val preferred = remember(available, preferredIsos) {
        preferredIsos.mapNotNull { iso -> available.firstOrNull { it.iso.equals(iso, ignoreCase = true) } }
            .distinctBy { it.iso }
    }
    val filteredRecent = remember(recent, query) { recent.filter { it.matches(query) } }
    val filteredPreferred = remember(preferred, filteredRecent, query) {
        val shown = filteredRecent.mapTo(HashSet()) { it.iso }
        preferred.filter { it.iso !in shown && it.matches(query) }
    }
    val filteredAll = remember(available, query) { available.filter { it.matches(query) } }

    val select: (Country) -> Unit = { country ->
        if (showRecent) CountryUtils.addRecentCountry(context, country)
        scope.launch { sheetState.hide() }.invokeOnCompletion { onCountrySelected(country) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = colors.sheetContainerColor,
        contentColor = colors.sheetContentColor,
    ) {
        Text(
            text = stringResource(R.string.vrcc_select_country),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text(stringResource(R.string.vrcc_search_hint)) },
            leadingIcon = { Icon(painterResource(R.drawable.vrcc_ic_search), contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(painterResource(R.drawable.vrcc_ic_clear), contentDescription = stringResource(R.string.vrcc_cd_clear))
                    }
                }
            },
            singleLine = true,
        )

        if (filteredRecent.isEmpty() && filteredPreferred.isEmpty() && filteredAll.isEmpty()) {
            Text(
                text = stringResource(R.string.vrcc_no_result_found),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            )
        }

        LazyColumn(modifier = Modifier.fillMaxHeight(0.85f)) {
            section("recent", R.string.vrcc_section_recent, filteredRecent, selectedIso, showPhoneCode, colors, select)
            section("suggested", R.string.vrcc_section_suggested, filteredPreferred, selectedIso, showPhoneCode, colors, select)
            val hasTopSections = filteredRecent.isNotEmpty() || filteredPreferred.isNotEmpty()
            section(
                key = "all",
                titleRes = if (hasTopSections) R.string.vrcc_section_all else null,
                countries = filteredAll,
                selectedIso = selectedIso,
                showPhoneCode = showPhoneCode,
                colors = colors,
                onClick = select,
            )
        }
    }
}

private fun LazyListScope.section(
    key: String,
    titleRes: Int?,
    countries: List<Country>,
    selectedIso: String?,
    showPhoneCode: Boolean,
    colors: VRCountryCodeColors,
    onClick: (Country) -> Unit,
) {
    if (countries.isEmpty()) return
    if (titleRes != null) {
        stickyHeader(key = "header_$key") {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.labelLarge,
                color = colors.sectionHeaderColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.sectionHeaderContainerColor)
                    .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 4.dp)
                    .semantics { heading() },
            )
        }
    }
    items(countries, key = { "${key}_${it.iso}" }) { country ->
        CountryRow(country, country.iso == selectedIso, showPhoneCode, colors) { onClick(country) }
    }
}

@Composable
private fun CountryRow(country: Country, selected: Boolean, showPhoneCode: Boolean, colors: VRCountryCodeColors, onClick: () -> Unit) {
    ListItem(
        onClick = onClick,
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
            headlineColor = colors.sheetContentColor,
            trailingIconColor = colors.sheetContentColor,
        ),
        leadingContent = {
            Text(text = country.flag, style = MaterialTheme.typography.headlineSmall)
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showPhoneCode) {
                    Text(
                        text = "+" + country.dialPrefix,
                        style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                    )
                }
                if (selected) {
                    Icon(
                        painter = painterResource(R.drawable.vrcc_ic_check),
                        contentDescription = stringResource(R.string.vrcc_cd_selected),
                        tint = colors.selectedIconColor,
                    )
                }
            }
        },
    ) {
        Text(
            text = stringResource(R.string.vrcc_country_name_and_code, country.name, country.isoUpper),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
