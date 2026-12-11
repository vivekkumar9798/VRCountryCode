package com.vr.countrycode.util

import android.content.Context
import android.telephony.TelephonyManager
import androidx.core.content.edit
import androidx.core.content.getSystemService
import androidx.core.os.ConfigurationCompat
import com.vr.countrycode.core.R
import com.vr.countrycode.data.COUNTRY_TABLE
import com.vr.countrycode.model.Country
import java.text.Collator
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executors

object CountryUtils {

    private const val FALLBACK_ISO = "US"
    private const val PREFS_NAME = "vrcc_prefs"
    private const val KEY_RECENT = "recent_isos"
    private const val MAX_RECENT = 3

    private val preloadExecutor by lazy { Executors.newSingleThreadExecutor { Thread(it, "vrcc-preload") } }

    @Volatile
    private var cachedCountries: Pair<String, List<Country>>? = null

    @Volatile
    private var timeZoneIsos: Map<String, List<String>>? = null

    @JvmStatic
    fun preload(context: Context) {
        val appContext = context.applicationContext
        preloadExecutor.execute {
            getAllCountries(appContext)
            loadTimeZoneIsos(appContext)
            PhoneNumberHelper.exampleHint(appContext, currentLocale(appContext).country.ifEmpty { FALLBACK_ISO })
        }
    }

    @JvmStatic
    fun getAllCountries(context: Context): List<Country> {
        val localeTag = currentLocale(context).toLanguageTag()
        cachedCountries?.takeIf { it.first == localeTag }?.let { return it.second }
        return synchronized(this) {
            cachedCountries?.takeIf { it.first == localeTag }?.second
                ?: buildCountries(context).also { cachedCountries = localeTag to it }
        }
    }

    private fun buildCountries(context: Context): List<Country> {
        val locale = currentLocale(context)
        val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
        return COUNTRY_TABLE
            .map { info ->
                val fallback = context.getString(info.nameRes)
                Country(
                    iso = info.iso,
                    phoneCode = info.phoneCode,
                    name = systemCountryName(info.iso, locale) ?: fallback,
                    min = info.min,
                    max = info.max,
                    areaCode = info.areaCode,
                    englishName = systemCountryName(info.iso, Locale.ENGLISH) ?: fallback,
                )
            }
            .sortedWith { a, b -> collator.compare(a.name, b.name) }
    }

    private fun systemCountryName(iso: String, locale: Locale): String? = runCatching {
        Locale.Builder().setRegion(iso.uppercase(Locale.ROOT)).build().getDisplayCountry(locale)
    }.getOrNull()?.takeIf { it.isNotBlank() && !it.equals(iso, ignoreCase = true) }

    @JvmStatic
    @JvmOverloads
    fun filterCountries(
        countries: List<Country>,
        onlyIsos: Collection<String> = emptyList(),
        excludedIsos: Collection<String> = emptyList(),
    ): List<Country> {
        val only = onlyIsos.mapTo(HashSet()) { it.trim().lowercase(Locale.ROOT) }
        val excluded = excludedIsos.mapTo(HashSet()) { it.trim().lowercase(Locale.ROOT) }
        return countries.filter { (only.isEmpty() || it.iso in only) && it.iso !in excluded }
    }

    @JvmStatic
    fun getByIso(context: Context, iso: String?): Country? {
        if (iso.isNullOrBlank()) return null
        return getAllCountries(context).firstOrNull { it.iso.equals(iso.trim(), ignoreCase = true) }
    }

    @JvmStatic
    @JvmOverloads
    fun getByPhoneCode(context: Context, phoneCode: String, preferred: List<Country>? = null): Country? {
        val code = PhoneNumberHelper.digitsOf(phoneCode)
        if (code.isEmpty()) return null
        val all = getAllCountries(context)
        return preferred?.firstOrNull { it.dialPrefix == code }
            ?: getByIso(context, PhoneNumberHelper.util(context).getRegionCodeForCountryCode(code.toIntOrNull() ?: 0))
            ?: all.firstOrNull { it.dialPrefix == code }
            ?: all.firstOrNull { it.phoneCode == code }
    }

    @JvmStatic
    @JvmOverloads
    fun getByNumber(context: Context, fullNumber: String, preferred: List<Country>? = null): Country? {
        PhoneNumberHelper.regionForNumber(context, fullNumber)
            ?.let { getByIso(context, it) }
            ?.let { return it }
        val digits = PhoneNumberHelper.digitsOf(fullNumber)
        for (length in minOf(4, digits.length) downTo 1) {
            getByPhoneCode(context, digits.substring(0, length), preferred)?.let { return it }
        }
        return null
    }

    @JvmStatic
    fun parseIsoList(context: Context, isoList: String?): List<Country> =
        isoList.orEmpty()
            .split(',')
            .mapNotNull { getByIso(context, it) }
            .distinctBy { it.iso }

    @JvmStatic
    fun getCountryIsosByTimeZone(context: Context, timeZoneId: String): List<String> =
        loadTimeZoneIsos(context)[timeZoneId].orEmpty()

    @JvmStatic
    @JvmOverloads
    fun detectCountry(context: Context, useTimeZone: Boolean = true): Country {
        val telephony = context.getSystemService<TelephonyManager>()
        val candidates = buildList {
            runCatching { telephony?.simCountryIso }.getOrNull()?.let(::add)
            runCatching { telephony?.networkCountryIso }.getOrNull()?.let(::add)
            if (useTimeZone) addAll(getCountryIsosByTimeZone(context, TimeZone.getDefault().id))
            add(currentLocale(context).country)
            add(FALLBACK_ISO)
        }
        return candidates.firstNotNullOfOrNull { getByIso(context, it) }
            ?: getAllCountries(context).first()
    }

    @JvmStatic
    fun getRecentCountries(context: Context): List<Country> =
        prefs(context).getString(KEY_RECENT, null)
            ?.let { parseIsoList(context, it) }
            .orEmpty()

    @JvmStatic
    fun addRecentCountry(context: Context, country: Country) {
        val updated = (listOf(country.iso) + getRecentCountries(context).map { it.iso })
            .distinct()
            .take(MAX_RECENT)
        prefs(context).edit { putString(KEY_RECENT, updated.joinToString(",")) }
    }

    @JvmStatic
    fun clearRecentCountries(context: Context) {
        prefs(context).edit { remove(KEY_RECENT) }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun currentLocale(context: Context): Locale =
        ConfigurationCompat.getLocales(context.resources.configuration)[0] ?: Locale.getDefault()

    private fun loadTimeZoneIsos(context: Context): Map<String, List<String>> {
        timeZoneIsos?.let { return it }
        return synchronized(this) {
            timeZoneIsos ?: runCatching {
                context.resources.openRawResource(R.raw.vrcc_zone1970).bufferedReader().useLines { lines ->
                    lines
                        .filter { it.isNotBlank() && !it.startsWith("#") }
                        .map { it.split('\t') }
                        .filter { it.size >= 3 }
                        .associate { it[2] to it[0].split(',') }
                }
            }.getOrDefault(emptyMap()).also { timeZoneIsos = it }
        }
    }
}
