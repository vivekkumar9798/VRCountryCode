package com.vr.countrycode

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.vr.countrycode.util.CountryUtils
import com.vr.countrycode.util.PhoneNumberHelper
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CountryDataTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val regionsWithoutNumbering = setOf("AQ", "PN", "GS")

    @Test
    fun everyCountryCodeMatchesLibphonenumber() {
        val util = PhoneNumberHelper.util(context)
        val problems = CountryUtils.getAllCountries(context)
            .filter { it.isoUpper !in regionsWithoutNumbering }
            .mapNotNull { country ->
                val expected = util.getCountryCodeForRegion(country.isoUpper)
                if (country.phoneCode != expected.toString()) {
                    "${country.isoUpper} has ${country.phoneCode}, expected $expected"
                } else {
                    null
                }
            }
        assertTrue(problems.joinToString("\n", prefix = "\n"), problems.isEmpty())
    }

    @Test
    fun nanpAreaCodesMatchLibphonenumber() {
        val util = PhoneNumberHelper.util(context)
        val problems = CountryUtils.getAllCountries(context)
            .filter { it.areaCode.isNotEmpty() }
            .mapNotNull { country ->
                val example = util.getExampleNumber(country.isoUpper) ?: return@mapNotNull "${country.isoUpper} no example"
                val region = util.getRegionCodeForNumber(
                    util.parse("+1" + country.areaCode + example.nationalNumber.toString().drop(3), null),
                )
                if (region != country.isoUpper) "${country.isoUpper} area ${country.areaCode} maps to $region" else null
            }
        assertTrue(problems.joinToString("\n", prefix = "\n"), problems.isEmpty())
    }

    @Test
    fun everyCountryHasAnEmojiFlag() {
        val missing = CountryUtils.getAllCountries(context).filter { it.flag.isEmpty() }.map { it.isoUpper }
        assertTrue("$missing", missing.isEmpty())
    }
}
