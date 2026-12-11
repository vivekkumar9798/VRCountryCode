package com.vr.countrycode

import android.content.res.Configuration
import androidx.core.content.ContextCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.vr.countrycode.core.R
import com.vr.countrycode.util.CountryUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class CountryLocaleTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val appContext = instrumentation.targetContext

    @Test
    fun countryNamesFollowUserLanguageAndSortCorrectly() {
        val config = Configuration(appContext.resources.configuration).apply { setLocale(Locale.FRENCH) }
        val french = appContext.createConfigurationContext(config)
        val countries = CountryUtils.getAllCountries(french)
        assertEquals("Allemagne", countries.first { it.iso == "de" }.name)
        assertEquals("Germany", countries.first { it.iso == "de" }.englishName)
        val names = countries.map { it.name }
        val egypt = names.indexOf("Égypte")
        assertTrue(egypt > names.indexOf("Danemark"))
        assertTrue(egypt < names.indexOf("Espagne"))
        assertTrue(CountryUtils.getAllCountries(french).first { it.iso == "de" }.matches("germ"))
        assertEquals("Germany", CountryUtils.getAllCountries(appContext).first { it.iso == "de" }.name)
    }

    @Test
    fun everyCountryHasARealName() {
        CountryUtils.getAllCountries(appContext).forEach {
            assertTrue(it.iso, it.name.isNotBlank() && !it.name.equals(it.iso, ignoreCase = true))
        }
    }

    @Test
    fun validColorDiffersInDarkMode() {
        val night = Configuration(appContext.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
        }
        val day = Configuration(appContext.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
        }
        assertNotEquals(
            ContextCompat.getColor(appContext.createConfigurationContext(day), R.color.vrcc_valid),
            ContextCompat.getColor(appContext.createConfigurationContext(night), R.color.vrcc_valid),
        )
    }
}
