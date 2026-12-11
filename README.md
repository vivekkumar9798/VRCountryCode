<p align="center">
  <img src="docs/logo.svg" width="120" alt="VRCountryCode logo" />
</p>

<h1 align="center">VRCountryCode</h1>

<p align="center">
  A modern country code picker (CCP) and phone number input for Android, written in Kotlin,<br/>
  with ready-made components for both XML Views and Jetpack Compose.<br/>
  Country picker with search, dial codes and emoji flags, plus phone number validation and formatting for OTP login screens.
</p>

<p align="center">
  <a href="https://github.com/vivekkumar9798/VRCountryCode/actions/workflows/ci.yml"><img src="https://github.com/vivekkumar9798/VRCountryCode/actions/workflows/ci.yml/badge.svg" alt="CI" /></a>
  <a href="https://jitpack.io/#vivekkumar9798/VRCountryCode"><img src="https://jitpack.io/v/vivekkumar9798/VRCountryCode.svg" alt="JitPack" /></a>
  <img src="https://img.shields.io/badge/minSdk-24-0B57D0" alt="minSdk 24" />
  <img src="https://img.shields.io/badge/compileSdk-37.1-0B57D0" alt="compileSdk 37.1" />
  <img src="https://img.shields.io/badge/Kotlin-2.5-7F52FF" alt="Kotlin 2.5" />
  <img src="https://img.shields.io/badge/Compose-Material%203-4285F4" alt="Compose Material 3" />
  <img src="https://img.shields.io/badge/License-Apache%202.0-blue" alt="Apache 2.0" />
</p>

<p align="center">
  <img src="docs/screenshots/xml_view.png" width="240" alt="XML phone input" />
  &nbsp;
  <img src="docs/screenshots/country_sheet.png" width="240" alt="Country picker sheet" />
  &nbsp;
  <img src="docs/screenshots/compose_dark.png" width="240" alt="Compose field in dark mode" />
</p>

## Features

- **Two ready-made components**: `VRPhoneInputLayout` for XML and `VRPhoneNumberField` for Compose. Each one bundles the picker, the number field, a clear button and a live status line.
- **Material 3 bottom sheet** with search, plus Recent, Suggested and All countries sections. The selected country is marked with a tick. The XML sheet has an A to Z fast scroller and the Compose sheet has sticky section headers.
- **Formats as you type** for every country (powered by libphonenumber). Backspace over a space, dash or bracket deletes the digit before it, so the user never gets stuck.
- **Real validation with clear reasons**: a number must belong to the selected country, and the user is told why it is wrong (too short, too long, not a mobile number, or a number from another country). The optional mobile-only mode rejects landlines.
- **Number type detection**: mobile, landline, toll free, VoIP, premium rate and more.
- **Allow or block countries**: limit the list to the countries you serve, or hide the ones you do not. Recent, Suggested, paste detection and the default country all respect it.
- **Auto country switch**: when a user types or pastes `+44 20...` or `0081...`, the country changes to match and the national part stays in the field.
- **Google Phone Number Hint**: the user can fill in their own SIM number with one tap, no permissions needed.
- **NANP aware**: Jamaica, Puerto Rico, Bahamas and the other `+1` countries are told apart by area code (`+1 876`, `+1 787`, ...).
- **Localized names** from the system (CLDR), so every Android language works. Sorting follows the user's language, and search ignores accents and also matches English names (`germ` finds *Allemagne*).
- **Emoji flags**: no image assets, so the library stays light.
- **Smart default country** from the SIM, then the network, then the time zone, then the locale.
- **Survives rotation and process death**, including an open picker sheet and a pending phone hint.
- **Keyboard aware**: when the keyboard opens, the whole input including the status line scrolls into view.
- Dark mode, RTL (numbers stay left to right), TalkBack labels, R8 rules included.

## Requirements

| | |
|---|---|
| minSdk | 24 |
| compileSdk | 37.1 |
| Java | 17 |
| Android Gradle Plugin | 9.5+ |
| Kotlin | 2.5+ (the library is compiled with Kotlin 2.5) |

## Installation

### Option 1: JitPack (recommended)

[![JitPack](https://jitpack.io/v/vivekkumar9798/VRCountryCode.svg)](https://jitpack.io/#vivekkumar9798/VRCountryCode)

Add the JitPack repository:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

Add the dependency. The library comes in small modules, so you only ship what you use:

| Artifact | What it has | Use it when |
|---|---|---|
| `vrcountrycode` | All four modules below | You want everything (simplest) |
| `vrcountrycode-core` | Country list, validation, formatting (`PhoneNumberHelper`, `CountryUtils`) | You build your own UI |
| `vrcountrycode-views` | `VRCountryCodePicker` and `VRPhoneInputLayout` for XML | Your app uses XML layouts |
| `vrcountrycode-compose` | `VRCountryCodePicker`, `VRPhoneNumberField`, `rememberPhoneNumberState` | Your app uses Jetpack Compose |
| `vrcountrycode-hint` | Google Phone Number Hint (adds Play Services) | You want the "pick your number" sheet |

`views` and `compose` include `core`. The phone number hint turns on by itself when `vrcountrycode-hint` is on the classpath, so leave it out if you do not want Play Services in your app.

```kotlin
// app/build.gradle.kts
dependencies {
    // everything
    implementation("com.github.vivekkumar9798.VRCountryCode:vrcountrycode:2.0.0")

    // or only what you need, for example a Compose app with the number hint:
    // implementation("com.github.vivekkumar9798.VRCountryCode:vrcountrycode-compose:2.0.0")
    // implementation("com.github.vivekkumar9798.VRCountryCode:vrcountrycode-hint:2.0.0")
}
```

Or with a version catalog:

```toml
[versions]
vrcountrycode = "2.0.0"

[libraries]
vrcountrycode = { module = "com.github.vivekkumar9798.VRCountryCode:vrcountrycode", version.ref = "vrcountrycode" }
vrcountrycode-core = { module = "com.github.vivekkumar9798.VRCountryCode:vrcountrycode-core", version.ref = "vrcountrycode" }
vrcountrycode-views = { module = "com.github.vivekkumar9798.VRCountryCode:vrcountrycode-views", version.ref = "vrcountrycode" }
vrcountrycode-compose = { module = "com.github.vivekkumar9798.VRCountryCode:vrcountrycode-compose", version.ref = "vrcountrycode" }
vrcountrycode-hint = { module = "com.github.vivekkumar9798.VRCountryCode:vrcountrycode-hint", version.ref = "vrcountrycode" }
```

Upgrading from 1.x: change the dependency to `com.github.vivekkumar9798.VRCountryCode:vrcountrycode:2.0.0`. Package names and APIs are the same. Two visible changes: the empty number field now shows "Enter mobile number" instead of an example number (turn the old look back on with `vrcc_showExampleNumber` / `showExampleNumber = true`), and `VRPhoneNumberField` has no label by default (pass `label = ...` to add one).

### Option 2: download from GitHub Releases

Every [release](https://github.com/vivekkumar9798/VRCountryCode/releases) has the `.aar` files of each module, sources jars and a demo app `.apk`.
If you add the `.aar` files by hand, you also need their dependencies (libphonenumber-android, Material, Compose Material 3, play-services-auth). JitPack adds them for you.

### Option 3: as a module

Copy the `vrcountrycode*` folders and `gradle/vrcc-publish.gradle.kts`, `gradle/vrcc-api.gradle.kts` into your project, then:

```kotlin
// settings.gradle.kts
include(":vrcountrycode", ":vrcountrycode-core", ":vrcountrycode-views", ":vrcountrycode-compose", ":vrcountrycode-hint")

// app/build.gradle.kts
dependencies {
    implementation(project(":vrcountrycode"))
}
```

### Option 4: from Maven Local

```bash
./gradlew publishToMavenLocal
```

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        mavenLocal()
        google()
        mavenCentral()
    }
}

// app/build.gradle.kts
dependencies {
    implementation("com.vr:vrcountrycode:2.0.0")
}
```

Your app theme should extend a `Theme.Material3.*` theme.

## Quick start: XML

```xml
<com.vr.countrycode.view.VRPhoneInputLayout
    android:id="@+id/phone_input"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    app:vrcc_defaultNameCode="IN"
    app:vrcc_countryPreference="IN,US,GB,AE"
    app:vrcc_mobileOnly="true"
    app:vrcc_phoneNumberHintEnabled="true" />
```

```kotlin
binding.phoneInput.setOnPhoneNumberChangeListener { _, e164, isValid ->
    continueButton.isEnabled = isValid
}

binding.phoneInput.setOnDoneListener { _, e164 ->
    sendOtp(e164)
}

val number: String? = binding.phoneInput.number
```

`number` is in E.164 format (`+919876543210`), and it is `null` until the input is valid.

To hide countries you do not serve:

```xml
<com.vr.countrycode.view.VRPhoneInputLayout
    ...
    app:vrcc_excludedCountries="KP,IR,SY" />
```

## Quick start: Compose

```kotlin
@Composable
fun LoginScreen() {
    val state = rememberPhoneNumberState(defaultIso = "IN", mobileOnly = true)

    VRPhoneNumberField(
        state = state,
        preferredIsos = listOf("IN", "US", "GB", "AE"),
        enablePhoneNumberHint = true,
        placeholder = "Enter mobile number",
        showExampleNumber = false,
        onDone = { state.e164?.let(::sendOtp) },
    )

    Button(onClick = { state.e164?.let(::sendOtp) }, enabled = state.isValid) {
        Text("Continue")
    }
}
```

`PhoneNumberState` exposes `country`, `text`, `validation`, `isValid`, `e164`, `selectCountry()`, `setNumber()` and `clear()`. It is saved with `rememberSaveable`.

To limit or hide countries:

```kotlin
val state = rememberPhoneNumberState(
    defaultIso = "US",
    onlyIsos = listOf("US", "CA", "MX"),
    excludedIsos = listOf("MX"),
)
```

To use just the picker:

```kotlin
var country by remember { mutableStateOf(CountryUtils.detectCountry(context)) }

VRCountryCodePicker(
    selectedCountry = country,
    onCountrySelected = { country = it },
    preferredIsos = listOf("IN", "US"),
)
```

To change colors (same options as the XML `vrcc_textColor`, `vrcc_arrowColor` and dialog colors). Anything you leave out follows your `MaterialTheme`:

```kotlin
VRPhoneNumberField(
    state = state,
    pickerColors = VRCountryCodeDefaults.colors(
        textColor = MaterialTheme.colorScheme.primary,
        arrowColor = MaterialTheme.colorScheme.primary,
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sectionHeaderColor = MaterialTheme.colorScheme.tertiary,
        selectedIconColor = MaterialTheme.colorScheme.tertiary,
    ),
)
```

`VRCountryCodePicker` and `CountryPickerBottomSheet` take the same `colors` parameter.

## Picker only: XML

If you want your own text field layout, use `VRCountryCodePicker` with any `EditText`:

```xml
<com.vr.countrycode.view.VRCountryCodePicker
    android:id="@+id/picker"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    app:vrcc_defaultNameCode="US"
    app:vrcc_countryPreference="US,CA,GB" />
```

```kotlin
picker.registerPhoneNumberTextView(binding.phoneEdt)
picker.setOnCountryChangeListener { country -> /* ... */ }
picker.setPhoneNumberValidityListener { _, isValid -> /* ... */ }

picker.number          // "+14155552671" or null
picker.fullNumber      // "14155552671"
picker.nationalNumber  // "4155552671"
picker.isValid
```

## XML attributes

### `VRCountryCodePicker`

| Attribute | Type | Default | Description |
|---|---|---|---|
| `vrcc_defaultNameCode` | string | detected | ISO code of the starting country, for example `IN` |
| `vrcc_countryPreference` | string | | Comma separated ISO codes shown under "Suggested" |
| `vrcc_customMasterCountries` | string | all | Limit the list to these ISO codes |
| `vrcc_excludedCountries` | string | | Hide these ISO codes everywhere |
| `vrcc_mobileOnly` | boolean | `false` | Accept mobile numbers only |
| `vrcc_showRecentCountries` | boolean | `true` | Show the last 3 picked countries |
| `vrcc_setCountryByTimeZone` | boolean | `true` | Use the time zone when SIM and network are unknown |
| `vrcc_enableHint` | boolean | `true` | Show a placeholder in the empty number field ("Enter mobile number") |
| `vrcc_showExampleNumber` | boolean | `false` | Show an example number for the selected country as the placeholder instead |
| `vrcc_enablePhoneAutoFormatter` | boolean | `true` | Format while typing |
| `vrcc_keyboardAutoPopOnSearch` | boolean | `false` | Open the keyboard when the sheet opens |
| `vrcc_selectionDialogShowSearch` | boolean | `true` | Show the search field in the sheet |
| `vrcc_hideNameCode` | boolean | `false` | Hide the ISO code next to the flag |
| `vrcc_hidePhoneCode` | boolean | `false` | Hide the `+code` |
| `vrcc_showFullName` | boolean | `false` | Show the full country name |
| `vrcc_showFlag` | boolean | `true` | Show the emoji flag |
| `vrcc_showArrow` | boolean | `true` | Show the drop down arrow |
| `vrcc_clickable` | boolean | `true` | Allow opening the sheet |
| `vrcc_textColor` | color | theme | Picker text color |
| `vrcc_textSize` | dimension | | Picker text size |
| `vrcc_textFont` | string | | Font asset path |
| `vrcc_flagSize` | dimension | | Flag size |
| `vrcc_arrowSize` | dimension | | Arrow size |
| `vrcc_arrowColor` | color | theme | Arrow tint |
| `vrcc_backgroundColor` | color | transparent | Picker background |
| `vrcc_dialogTextColor` | color | theme | Sheet text color |
| `vrcc_dialogBackgroundColor` | color | theme | Sheet background |

### `VRPhoneInputLayout`

It accepts `vrcc_defaultNameCode`, `vrcc_countryPreference`, `vrcc_customMasterCountries`, `vrcc_excludedCountries`, `vrcc_mobileOnly`, `vrcc_showExampleNumber`, `vrcc_showRecentCountries`, `vrcc_keyboardAutoPopOnSearch` and `android:hint`, plus:

| Attribute | Type | Default | Description |
|---|---|---|---|
| `vrcc_phoneNumberHintEnabled` | boolean | `false` | Offer the Google phone number hint on first focus |
| `vrcc_showStatus` | boolean | `true` | Show the status line under the input |
| `vrcc_inputHeight` | dimension | `60dp` | Height of the input box |
| `vrcc_cornerRadius` | dimension | `16dp` | Corner radius of the box |
| `vrcc_strokeColor` | color | `colorOutline` | Border color |
| `vrcc_focusedStrokeColor` | color | `colorPrimary` | Border color when focused |
| `vrcc_errorColor` | color | `colorError` | Border and status color for invalid numbers |
| `vrcc_validColor` | color | green | Status color for valid numbers |
| `vrcc_inputBackgroundColor` | color | transparent | Fill color of the box |

To give the phone number hint result to the right view after a rotation, set an `android:id` on `VRPhoneInputLayout`.

## Validation details

`validate()` tells you why a number is not accepted and what kind of number it is:

```kotlin
val result = PhoneNumberHelper.validate(context, "011 2345 6789", "IN", mobileOnly = true)

result.status       // NOT_MOBILE
result.kind         // FIXED_LINE
result.isValid      // false
result.e164         // null, set only when valid
result.detectedIso  // for WRONG_COUNTRY, the country the number really belongs to
```

| `status` | Meaning |
|---|---|
| `EMPTY` | Nothing typed yet |
| `TOO_SHORT` | Not enough digits |
| `TOO_LONG` | Too many digits |
| `NOT_MOBILE` | Valid, but not a mobile number in mobile-only mode |
| `WRONG_COUNTRY` | Valid for another country, see `detectedIso` |
| `INVALID` | Not a valid number |
| `VALID` | Good to use |

The same result is available as `VRPhoneInputLayout.validation`, `VRCountryCodePicker.validation` and `PhoneNumberState.validation`. The built-in status line already shows a translated message for each case, and it waits until the user has finished typing before it shows "too short".

## Helpers

```kotlin
CountryUtils.preload(context)                         // warm the cache, for example in Application.onCreate
CountryUtils.detectCountry(context)                   // SIM, network, time zone, locale
CountryUtils.getByIso(context, "jp")
CountryUtils.getByPhoneCode(context, "+1876")         // Jamaica
CountryUtils.getByNumber(context, "+447911123456")    // United Kingdom

PhoneNumberHelper.isValid(context, "9876543210", "IN", mobileOnly = true)
PhoneNumberHelper.formatE164(context, "090-1234-5678", "JP")   // +819012345678
PhoneNumberHelper.formatInternational(context, "+919876543210", null)
PhoneNumberHelper.exampleHint(context, "GB")
```

## Demo app

The `app` module is a sample login screen. It has an XML and a Compose version of the same flow:

```bash
./gradlew :app:installDebug
```

## Tests

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest   # needs a device or emulator
./gradlew apiCheck                    # fails if the public API changed
```

The instrumented tests check every country code and NANP area code against libphonenumber. They also cover formatting, cursor position, every validation status, mobile-only mode, country exclusion, state restore, international paste and backspace over separators. Compose UI tests drive the real `VRPhoneNumberField`.

CI runs the unit tests, lint, the API check and both builds on every push and pull request, and runs the device tests on Android 7.0 (API 24) and Android 15 (API 35) emulators.

The public API of each module is saved in its `api/` folder. If you change it on purpose, run `./gradlew apiDump` and commit the updated files.

## Built with

- [libphonenumber-android](https://github.com/MichaelRocks/libphonenumber-android) for parsing, validation and formatting
- [Material Components](https://github.com/material-components/material-components-android) and Jetpack Compose Material 3
- [Google Identity Services](https://developers.google.com/identity/phone-number-hint/android) for the phone number hint
- Time zone data from the [IANA tz database](https://www.iana.org/time-zones) (`zone1970.tab`)

## License

```
Copyright 2026 Vivek

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

VRCountryCode is a Kotlin rewrite inspired by the open source CountryCodePicker library (Apache 2.0).
