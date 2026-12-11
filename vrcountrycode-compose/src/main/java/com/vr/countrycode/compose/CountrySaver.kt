package com.vr.countrycode.compose

import androidx.compose.runtime.saveable.Saver
import com.vr.countrycode.model.Country

val CountrySaver: Saver<Country, List<String>> = Saver(
    save = { listOf(it.iso, it.phoneCode, it.name, it.min, it.max, it.areaCode, it.englishName) },
    restore = { Country(it[0], it[1], it[2], it[3], it[4], it[5], it[6]) },
)
