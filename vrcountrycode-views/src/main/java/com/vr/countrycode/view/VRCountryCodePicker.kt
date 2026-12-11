package com.vr.countrycode.view

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.Parcel
import android.os.Parcelable
import android.text.Editable
import android.util.AttributeSet
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.content.res.getColorOrThrow
import androidx.core.content.withStyledAttributes
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.ImageViewCompat
import com.vr.countrycode.core.R as CoreR
import com.vr.countrycode.model.Country
import com.vr.countrycode.model.PhoneNumberValidation
import com.vr.countrycode.util.CountryUtils
import com.vr.countrycode.util.InternationalNumber
import com.vr.countrycode.util.PhoneNumberFormatWatcher
import com.vr.countrycode.util.PhoneNumberHelper
import com.vr.countrycode.views.R
import com.vr.countrycode.views.databinding.VrccViewPickerBinding
import io.michaelrocks.libphonenumber.android.PhoneNumberUtil
import io.michaelrocks.libphonenumber.android.Phonenumber
import java.util.Locale

class VRCountryCodePicker @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = R.attr.vrccStyle,
) : LinearLayout(context, attrs, defStyleAttr) {

    fun interface OnCountryChangeListener {
        fun onCountrySelected(country: Country)
    }

    fun interface PhoneNumberValidityListener {
        fun onValidityChanged(picker: VRCountryCodePicker, isValid: Boolean)
    }

    private val binding = VrccViewPickerBinding.inflate(LayoutInflater.from(context), this)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var countryChangeListener: OnCountryChangeListener? = null
    private var validityListener: PhoneNumberValidityListener? = null
    private var phoneWatcher: PhoneNumberFormatWatcher? = null
    private var pickerSheet: CountryPickerBottomSheet? = null
    private var lastValidity: Boolean? = null

    var selectedCountry: Country? = null
        private set

    var defaultCountry: Country? = null
        private set

    var preferredCountries: List<Country> = emptyList()
        private set

    var registeredPhoneNumberView: TextView? = null
        private set

    var countryPreference: String? = null
        set(value) {
            field = value
            preferredCountries = CountryUtils.parseIsoList(context, value)
        }

    var excludedCountries: String? = null
        set(value) {
            field = value
            excludedIsos = value.orEmpty().split(',').map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toSet()
            selectedCountry?.takeIf { !isCountryAllowed(it) }?.let { availableCountries().firstOrNull()?.let(::selectCountry) }
        }

    private var excludedIsos: Set<String> = emptySet()

    var customMasterCountries: String? = null

    var hideNameCode: Boolean = false
        set(value) {
            field = value
            renderSelectedCountry()
        }

    var hidePhoneCode: Boolean = false
        set(value) {
            field = value
            renderSelectedCountry()
        }

    var showFullName: Boolean = false
        set(value) {
            field = value
            renderSelectedCountry()
        }

    var showFlag: Boolean = true
        set(value) {
            field = value
            binding.vrccFlagTv.isVisible = value && !selectedCountry?.flag.isNullOrEmpty()
        }

    var showArrow: Boolean = true
        set(value) {
            field = value
            binding.vrccArrowImv.isVisible = value
        }

    @get:ColorInt
    var textColor: Int
        get() = binding.vrccSelectedCountryTv.currentTextColor
        set(@ColorInt value) {
            binding.vrccSelectedCountryTv.setTextColor(value)
        }

    @ColorInt
    var arrowColor: Int? = null
        set(value) {
            field = value
            ImageViewCompat.setImageTintList(binding.vrccArrowImv, value?.let(ColorStateList::valueOf))
        }

    @ColorInt
    var pickerBackgroundColor: Int = Color.TRANSPARENT
        set(value) {
            field = value
            setBackgroundColor(value)
        }

    @ColorInt
    var dialogTextColor: Int? = null

    @ColorInt
    var dialogBackgroundColor: Int? = null

    var typeFace: Typeface? = null
        set(value) {
            field = value
            binding.vrccSelectedCountryTv.typeface = value
        }

    var isKeyboardAutoPopOnSearch: Boolean = false

    var isSelectionDialogShowSearch: Boolean = true

    var isRecentCountriesEnabled: Boolean = true

    var isPickerClickable: Boolean = true
        set(value) {
            field = value
            isClickable = value
            isFocusable = value
        }

    var isHintEnabled: Boolean = true
        set(value) {
            field = value
            updatePhoneHint()
        }

    var isExampleNumberShown: Boolean = false
        set(value) {
            field = value
            updatePhoneHint()
        }

    var isPhoneAutoFormatterEnabled: Boolean = true
        set(value) {
            field = value
            refreshPhoneWatcher()
        }

    var isMobileOnly: Boolean = false
        set(value) {
            field = value
            notifyValidity()
        }

    var isCountryByTimeZoneEnabled: Boolean = true

    val selectedCountryCode: String
        get() = requireSelected().phoneCode

    val selectedCountryCodeWithPlus: String
        get() = requireSelected().phoneCodeWithPlus

    val selectedCountryCodeAsInt: Int
        get() = selectedCountry?.phoneCode?.toIntOrNull() ?: 0

    val selectedCountryName: String
        get() = requireSelected().name

    val selectedCountryNameCode: String
        get() = requireSelected().isoUpper

    val mobileMin: String
        get() = requireSelected().min

    val mobileMax: String
        get() = requireSelected().max

    val defaultCountryCode: String?
        get() = defaultCountry?.phoneCode

    val defaultCountryNameCode: String?
        get() = defaultCountry?.isoUpper

    val defaultCountryName: String?
        get() = defaultCountry?.name

    val nationalNumber: String
        get() {
            val text = registeredPhoneNumberView?.text?.toString().orEmpty()
            val parsed = phoneNumber
            return if (parsed != null) {
                PhoneNumberHelper.util(context).getNationalSignificantNumber(parsed)
            } else {
                PhoneNumberHelper.digitsOf(text)
            }
        }

    var fullNumber: String
        get() = requireSelected().phoneCode + nationalNumber
        set(value) {
            val country = CountryUtils.getByNumber(context, value, preferredCountries) ?: return
            selectCountry(country)
            val digits = PhoneNumberHelper.digitsOf(value)
            registeredPhoneNumberView?.text = digits.removePrefix(country.phoneCode)
        }

    val fullNumberWithPlus: String
        get() = "+$fullNumber"

    val phoneNumber: Phonenumber.PhoneNumber?
        get() {
            val number = registeredPhoneNumberView?.text?.toString() ?: return null
            val iso = selectedCountry?.iso ?: return null
            return PhoneNumberHelper.parse(context, number, iso)
        }

    val validation: PhoneNumberValidation
        get() {
            val text = registeredPhoneNumberView?.text ?: return PhoneNumberValidation.EMPTY
            val iso = selectedCountry?.iso ?: return PhoneNumberValidation.EMPTY
            return PhoneNumberHelper.validate(context, text, iso, isMobileOnly)
        }

    val isValid: Boolean
        get() {
            val parsed = phoneNumber ?: return false
            val iso = selectedCountry?.iso ?: return false
            return PhoneNumberHelper.isValid(context, parsed, iso, isMobileOnly)
        }

    val number: String?
        get() = phoneNumber
            ?.takeIf { isValid }
            ?.let { PhoneNumberHelper.util(context).format(it, PhoneNumberUtil.PhoneNumberFormat.E164) }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        isSaveEnabled = true
        setOnClickListener { if (isPickerClickable) showCountryPicker() }

        if (isInEditMode) {
            binding.vrccFlagTv.text = PREVIEW_FLAG
            binding.vrccSelectedCountryTv.text = PREVIEW_CODE
        } else {
            applyAttributes(attrs, defStyleAttr)
        }
    }

    private fun applyAttributes(attrs: AttributeSet?, defStyleAttr: Int) {
        var xmlDefaultIso: String? = null
        context.withStyledAttributes(attrs, R.styleable.VRCountryCodePicker, defStyleAttr) {
            xmlDefaultIso = getString(R.styleable.VRCountryCodePicker_vrcc_defaultNameCode)
            customMasterCountries = getString(R.styleable.VRCountryCodePicker_vrcc_customMasterCountries)
            excludedCountries = getString(R.styleable.VRCountryCodePicker_vrcc_excludedCountries)
            countryPreference = getString(R.styleable.VRCountryCodePicker_vrcc_countryPreference)

            hideNameCode = getBoolean(R.styleable.VRCountryCodePicker_vrcc_hideNameCode, false)
            hidePhoneCode = getBoolean(R.styleable.VRCountryCodePicker_vrcc_hidePhoneCode, false)
            showFullName = getBoolean(R.styleable.VRCountryCodePicker_vrcc_showFullName, false)
            showFlag = getBoolean(R.styleable.VRCountryCodePicker_vrcc_showFlag, true)
            showArrow = getBoolean(R.styleable.VRCountryCodePicker_vrcc_showArrow, true)
            isPickerClickable = getBoolean(R.styleable.VRCountryCodePicker_vrcc_clickable, true)
            isKeyboardAutoPopOnSearch = getBoolean(R.styleable.VRCountryCodePicker_vrcc_keyboardAutoPopOnSearch, false)
            isSelectionDialogShowSearch = getBoolean(R.styleable.VRCountryCodePicker_vrcc_selectionDialogShowSearch, true)
            isRecentCountriesEnabled = getBoolean(R.styleable.VRCountryCodePicker_vrcc_showRecentCountries, true)
            isHintEnabled = getBoolean(R.styleable.VRCountryCodePicker_vrcc_enableHint, true)
            isExampleNumberShown = getBoolean(R.styleable.VRCountryCodePicker_vrcc_showExampleNumber, false)
            isPhoneAutoFormatterEnabled = getBoolean(R.styleable.VRCountryCodePicker_vrcc_enablePhoneAutoFormatter, true)
            isMobileOnly = getBoolean(R.styleable.VRCountryCodePicker_vrcc_mobileOnly, false)
            isCountryByTimeZoneEnabled = getBoolean(R.styleable.VRCountryCodePicker_vrcc_setCountryByTimeZone, true)

            if (hasValue(R.styleable.VRCountryCodePicker_vrcc_textColor)) {
                textColor = getColorOrThrow(R.styleable.VRCountryCodePicker_vrcc_textColor)
            }
            if (hasValue(R.styleable.VRCountryCodePicker_vrcc_arrowColor)) {
                arrowColor = getColorOrThrow(R.styleable.VRCountryCodePicker_vrcc_arrowColor)
            }
            if (hasValue(R.styleable.VRCountryCodePicker_vrcc_backgroundColor)) {
                pickerBackgroundColor = getColorOrThrow(R.styleable.VRCountryCodePicker_vrcc_backgroundColor)
            }
            if (hasValue(R.styleable.VRCountryCodePicker_vrcc_dialogTextColor)) {
                dialogTextColor = getColorOrThrow(R.styleable.VRCountryCodePicker_vrcc_dialogTextColor)
            }
            if (hasValue(R.styleable.VRCountryCodePicker_vrcc_dialogBackgroundColor)) {
                dialogBackgroundColor = getColorOrThrow(R.styleable.VRCountryCodePicker_vrcc_dialogBackgroundColor)
            }

            getString(R.styleable.VRCountryCodePicker_vrcc_textFont)
                ?.takeIf { it.isNotBlank() }
                ?.let(::setTypeFace)

            getDimensionPixelSize(R.styleable.VRCountryCodePicker_vrcc_textSize, 0)
                .takeIf { it > 0 }
                ?.let(::setTextSizePx)
            getDimensionPixelSize(R.styleable.VRCountryCodePicker_vrcc_flagSize, 0)
                .takeIf { it > 0 }
                ?.let(::setFlagSizePx)
            getDimensionPixelSize(R.styleable.VRCountryCodePicker_vrcc_arrowSize, 0)
                .takeIf { it > 0 }
                ?.let(::setArrowSizePx)
        }

        val candidate = CountryUtils.getByIso(context, xmlDefaultIso)
            ?: CountryUtils.detectCountry(context, isCountryByTimeZoneEnabled)
        val initial = candidate.takeIf(::isCountryAllowed) ?: availableCountries().firstOrNull() ?: candidate
        defaultCountry = initial
        selectCountry(initial)
    }

    fun selectCountry(country: Country) {
        val changed = selectedCountry?.iso != country.iso
        selectedCountry = country
        renderSelectedCountry()
        refreshPhoneWatcher()
        updatePhoneHint()
        if (changed) countryChangeListener?.onCountrySelected(country)
        notifyValidity()
    }

    fun setCountryForNameCode(iso: String) {
        (CountryUtils.getByIso(context, iso)?.takeIf(::isCountryAllowed) ?: defaultCountry)?.let(::selectCountry)
    }

    fun isCountryAllowed(country: Country): Boolean {
        if (country.iso in excludedIsos) return false
        val master = customMasterCountries
        if (master.isNullOrBlank()) return true
        return CountryUtils.parseIsoList(context, master).any { it.iso == country.iso }
    }

    fun availableCountries(): List<Country> =
        CountryUtils.parseIsoList(context, customMasterCountries)
            .ifEmpty { CountryUtils.getAllCountries(context) }
            .filter { it.iso !in excludedIsos }

    fun setCountryForPhoneCode(phoneCode: Int) {
        (CountryUtils.getByPhoneCode(context, phoneCode.toString(), preferredCountries) ?: defaultCountry)
            ?.let(::selectCountry)
    }

    fun setDefaultCountryUsingNameCode(iso: String) {
        CountryUtils.getByIso(context, iso)?.let { defaultCountry = it }
    }

    fun resetToDefaultCountry() {
        defaultCountry?.let(::selectCountry)
    }

    fun setOnCountryChangeListener(listener: OnCountryChangeListener?) {
        countryChangeListener = listener
    }

    fun setPhoneNumberValidityListener(listener: PhoneNumberValidityListener?) {
        validityListener = listener
        lastValidity = null
        notifyValidity()
    }

    fun registerPhoneNumberTextView(textView: TextView) {
        phoneWatcher?.let { registeredPhoneNumberView?.removeTextChangedListener(it) }
        phoneWatcher = null
        registeredPhoneNumberView = textView
        textView.textDirection = View.TEXT_DIRECTION_LTR
        textView.textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        refreshPhoneWatcher()
        updatePhoneHint()
        notifyValidity()
    }

    fun showCountryPicker() {
        if (pickerSheet?.isShowing == true) return
        val config = CountryPickerConfig(
            countries = availableCountries(),
            preferred = preferredCountries.filter(::isCountryAllowed),
            recent = if (isRecentCountriesEnabled) CountryUtils.getRecentCountries(context).filter(::isCountryAllowed) else emptyList(),
            selectedIso = selectedCountry?.iso,
            showSearch = isSelectionDialogShowSearch,
            showPhoneCode = !hidePhoneCode,
            autoShowKeyboard = isKeyboardAutoPopOnSearch,
            typeface = typeFace,
            textColor = dialogTextColor,
            backgroundColor = dialogBackgroundColor,
        )
        pickerSheet = CountryPickerBottomSheet(context, config) { country ->
            if (isRecentCountriesEnabled) CountryUtils.addRecentCountry(context, country)
            selectCountry(country)
        }.apply {
            setOnDismissListener { pickerSheet = null }
            show()
        }
    }

    fun setTypeFace(fontAssetPath: String) {
        runCatching { Typeface.createFromAsset(context.assets, fontAssetPath) }
            .onSuccess { typeFace = it }
            .onFailure { Log.w(TAG, "Invalid font path: $fontAssetPath", it) }
    }

    fun setTextSizePx(sizePx: Int) {
        if (sizePx <= 0) return
        binding.vrccSelectedCountryTv.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx.toFloat())
    }

    fun setFlagSizePx(sizePx: Int) {
        if (sizePx <= 0) return
        binding.vrccFlagTv.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx.toFloat())
    }

    fun setArrowSizePx(sizePx: Int) {
        if (sizePx <= 0) return
        binding.vrccArrowImv.updateLayoutParams<LayoutParams> {
            width = sizePx
            height = sizePx
        }
    }

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    override fun onSaveInstanceState(): Parcelable =
        SavedState(super.onSaveInstanceState()).also {
            it.selectedIso = selectedCountry?.iso
            it.defaultIso = defaultCountry?.iso
            it.sheetOpen = pickerSheet?.isShowing == true
        }

    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state !is SavedState) {
            super.onRestoreInstanceState(state)
            return
        }
        super.onRestoreInstanceState(state.superState)
        CountryUtils.getByIso(context, state.defaultIso)?.let { defaultCountry = it }
        CountryUtils.getByIso(context, state.selectedIso)?.let(::selectCountry)
        if (state.sheetOpen) post { if (isAttachedToWindow) showCountryPicker() }
    }

    override fun onDetachedFromWindow() {
        pickerSheet?.setOnDismissListener(null)
        pickerSheet?.dismiss()
        pickerSheet = null
        super.onDetachedFromWindow()
    }

    private fun requireSelected(): Country =
        checkNotNull(selectedCountry) { "No country is selected in VRCountryCodePicker" }

    private fun renderSelectedCountry() {
        val country = selectedCountry ?: return
        binding.vrccFlagTv.text = country.flag
        binding.vrccFlagTv.isVisible = showFlag && country.flag.isNotEmpty()
        binding.vrccSelectedCountryTv.text = when {
            hideNameCode -> country.phoneCodeWithPlus
            showFullName && hidePhoneCode -> country.name
            showFullName -> context.getString(CoreR.string.vrcc_country_full_name_and_phone_code, country.name, country.phoneCode)
            hidePhoneCode -> country.isoUpper
            else -> context.getString(CoreR.string.vrcc_country_code_and_phone_code, country.isoUpper, country.phoneCode)
        }
        contentDescription = context.getString(CoreR.string.vrcc_cd_picker, country.name, country.phoneCodeWithPlus)
    }

    private fun refreshPhoneWatcher() {
        val view = registeredPhoneNumberView ?: return
        val iso = selectedCountry?.isoUpper ?: return
        val current = phoneWatcher
        if (current != null && current.iso == iso && current.formatEnabled == isPhoneAutoFormatterEnabled) return
        current?.let(view::removeTextChangedListener)
        val watcher = PhoneNumberFormatWatcher(
            context = context,
            iso = iso,
            formatEnabled = isPhoneAutoFormatterEnabled,
            onInternationalNumber = ::onInternationalNumber,
            onAfterChanged = ::notifyValidity,
        )
        phoneWatcher = watcher
        view.addTextChangedListener(watcher)
        (view.text as? Editable)?.takeIf { it.isNotEmpty() && isPhoneAutoFormatterEnabled }?.let(watcher::reformat)
    }

    private fun onInternationalNumber(number: InternationalNumber) {
        mainHandler.post {
            val country = CountryUtils.getByIso(context, number.iso) ?: return@post
            if (!isCountryAllowed(country)) return@post
            selectCountry(country)
            registeredPhoneNumberView?.let { view ->
                view.text = number.nationalNumber
                (view as? EditText)?.setSelection(view.text.length)
            }
        }
    }

    private fun updatePhoneHint() {
        val view = registeredPhoneNumberView ?: return
        val iso = selectedCountry?.iso ?: return
        if (!isHintEnabled) return
        view.hint = if (isExampleNumberShown) {
            PhoneNumberHelper.exampleHint(context, iso).orEmpty()
        } else {
            context.getString(CoreR.string.vrcc_phone_placeholder)
        }
    }

    private fun notifyValidity() {
        val listener = validityListener ?: return
        if (registeredPhoneNumberView == null) return
        val valid = isValid
        if (valid != lastValidity) {
            lastValidity = valid
            listener.onValidityChanged(this, valid)
        }
    }

    internal class SavedState : BaseSavedState {
        var selectedIso: String? = null
        var defaultIso: String? = null
        var sheetOpen: Boolean = false

        constructor(superState: Parcelable?) : super(superState)

        private constructor(parcel: Parcel) : super(parcel) {
            selectedIso = parcel.readString()
            defaultIso = parcel.readString()
            sheetOpen = parcel.readInt() == 1
        }

        override fun writeToParcel(out: Parcel, flags: Int) {
            super.writeToParcel(out, flags)
            out.writeString(selectedIso)
            out.writeString(defaultIso)
            out.writeInt(if (sheetOpen) 1 else 0)
        }

        companion object {
            @JvmField
            val CREATOR: Parcelable.Creator<SavedState> = object : Parcelable.Creator<SavedState> {
                override fun createFromParcel(source: Parcel): SavedState = SavedState(source)
                override fun newArray(size: Int): Array<SavedState?> = arrayOfNulls(size)
            }
        }
    }

    private companion object {
        const val TAG = "VRCountryCodePicker"
        const val PREVIEW_FLAG = "🇮🇳"
        const val PREVIEW_CODE = "(IN) +91"
    }
}
