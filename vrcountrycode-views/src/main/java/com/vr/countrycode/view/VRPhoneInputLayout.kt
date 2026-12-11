package com.vr.countrycode.view

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Parcel
import android.os.Parcelable
import android.util.AttributeSet
import android.util.SparseArray
import android.view.LayoutInflater
import android.view.ViewTreeObserver
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.getColorOrThrow
import androidx.core.content.withStyledAttributes
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.TextViewCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.color.MaterialColors
import com.vr.countrycode.core.R as CoreR
import com.vr.countrycode.hint.PhoneNumberHintLauncher
import com.vr.countrycode.model.Country
import com.vr.countrycode.model.PhoneNumberValidation
import com.vr.countrycode.util.PhoneNumberHelper
import com.vr.countrycode.util.ValidationMessages
import com.vr.countrycode.views.R
import com.vr.countrycode.views.databinding.VrccViewPhoneInputBinding

class VRPhoneInputLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    fun interface OnPhoneNumberChangeListener {
        fun onPhoneNumberChanged(layout: VRPhoneInputLayout, e164: String?, isValid: Boolean)
    }

    fun interface OnDoneListener {
        fun onDone(layout: VRPhoneInputLayout, e164: String)
    }

    private val binding = VrccViewPhoneInputBinding.inflate(LayoutInflater.from(context), this)
    private val boxBackground = GradientDrawable()

    private var changeListener: OnPhoneNumberChangeListener? = null
    private var doneListener: OnDoneListener? = null
    private var hintLauncher: PhoneNumberHintLauncher? = null
    private var hintRequested = false
    private var lastNotified: Pair<String?, Boolean>? = null
    private var lastImeBottom = -1
    private val revealRect = Rect()

    private val imeLayoutListener = ViewTreeObserver.OnGlobalLayoutListener {
        val imeBottom = ViewCompat.getRootWindowInsets(this)
            ?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: return@OnGlobalLayoutListener
        if (imeBottom != lastImeBottom) {
            lastImeBottom = imeBottom
            if (imeBottom > 0 && editText.hasFocus()) revealWholeInput()
        }
    }

    var isRevealOnKeyboardEnabled: Boolean = true

    val picker: VRCountryCodePicker
        get() = binding.vrccPicker

    val editText: EditText
        get() = binding.vrccPhoneEdt

    val country: Country?
        get() = picker.selectedCountry

    val number: String?
        get() = picker.number

    val isValid: Boolean
        get() = picker.isValid

    val validation: PhoneNumberValidation
        get() = picker.validation

    var excludedCountries: String?
        get() = picker.excludedCountries
        set(value) {
            picker.excludedCountries = value
        }

    var isExampleNumberShown: Boolean
        get() = picker.isExampleNumberShown
        set(value) {
            picker.isExampleNumberShown = value
        }

    var isMobileOnly: Boolean
        get() = picker.isMobileOnly
        set(value) {
            picker.isMobileOnly = value
        }

    var showStatus: Boolean = true
        set(value) {
            field = value
            binding.vrccStatusTv.isVisible = value
        }

    var isPhoneNumberHintEnabled: Boolean = false

    @ColorInt
    var strokeColor: Int = themeColor(com.google.android.material.R.attr.colorOutline, Color.GRAY)

    @ColorInt
    var focusedStrokeColor: Int = themeColor(androidx.appcompat.R.attr.colorPrimary, Color.BLUE)

    @ColorInt
    var errorColor: Int = themeColor(androidx.appcompat.R.attr.colorError, Color.RED)

    @ColorInt
    var validColor: Int = ContextCompat.getColor(context, CoreR.color.vrcc_valid)

    @ColorInt
    private val neutralColor: Int = themeColor(com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY)

    init {
        orientation = VERTICAL
        binding.vrccInputBox.background = boxBackground
        boxBackground.cornerRadius = resources.getDimension(R.dimen.vrcc_input_radius)
        boxBackground.setColor(Color.TRANSPARENT)

        context.withStyledAttributes(attrs, R.styleable.VRPhoneInputLayout, defStyleAttr) {
            getString(R.styleable.VRPhoneInputLayout_vrcc_defaultNameCode)?.let { iso ->
                picker.setDefaultCountryUsingNameCode(iso)
                picker.setCountryForNameCode(iso)
            }
            picker.countryPreference = getString(R.styleable.VRPhoneInputLayout_vrcc_countryPreference)
            picker.customMasterCountries = getString(R.styleable.VRPhoneInputLayout_vrcc_customMasterCountries)
            picker.excludedCountries = getString(R.styleable.VRPhoneInputLayout_vrcc_excludedCountries)
            picker.isMobileOnly = getBoolean(R.styleable.VRPhoneInputLayout_vrcc_mobileOnly, false)
            picker.isExampleNumberShown = getBoolean(R.styleable.VRPhoneInputLayout_vrcc_showExampleNumber, false)
            picker.isRecentCountriesEnabled = getBoolean(R.styleable.VRPhoneInputLayout_vrcc_showRecentCountries, true)
            picker.isKeyboardAutoPopOnSearch = getBoolean(R.styleable.VRPhoneInputLayout_vrcc_keyboardAutoPopOnSearch, true)
            showStatus = getBoolean(R.styleable.VRPhoneInputLayout_vrcc_showStatus, true)
            isPhoneNumberHintEnabled = getBoolean(R.styleable.VRPhoneInputLayout_vrcc_phoneNumberHintEnabled, false)
            getText(R.styleable.VRPhoneInputLayout_android_hint)?.let { editText.hint = it }
            getDimensionPixelSize(R.styleable.VRPhoneInputLayout_vrcc_inputHeight, 0).takeIf { it > 0 }?.let { height ->
                binding.vrccInputBox.updateLayoutParams<LayoutParams> { this.height = height }
            }
            getDimension(R.styleable.VRPhoneInputLayout_vrcc_cornerRadius, -1f).takeIf { it >= 0 }?.let {
                boxBackground.cornerRadius = it
            }
            if (hasValue(R.styleable.VRPhoneInputLayout_vrcc_strokeColor)) {
                strokeColor = getColorOrThrow(R.styleable.VRPhoneInputLayout_vrcc_strokeColor)
            }
            if (hasValue(R.styleable.VRPhoneInputLayout_vrcc_focusedStrokeColor)) {
                focusedStrokeColor = getColorOrThrow(R.styleable.VRPhoneInputLayout_vrcc_focusedStrokeColor)
            }
            if (hasValue(R.styleable.VRPhoneInputLayout_vrcc_errorColor)) {
                errorColor = getColorOrThrow(R.styleable.VRPhoneInputLayout_vrcc_errorColor)
            }
            if (hasValue(R.styleable.VRPhoneInputLayout_vrcc_validColor)) {
                validColor = getColorOrThrow(R.styleable.VRPhoneInputLayout_vrcc_validColor)
            }
            if (hasValue(R.styleable.VRPhoneInputLayout_vrcc_inputBackgroundColor)) {
                boxBackground.setColor(getColorOrThrow(R.styleable.VRPhoneInputLayout_vrcc_inputBackgroundColor))
            }
        }

        if (!isInEditMode) setupBehaviour()
        render()
    }

    private fun setupBehaviour() {
        if (!editText.hint.isNullOrEmpty()) picker.isHintEnabled = false
        picker.registerPhoneNumberTextView(editText)
        picker.setOnCountryChangeListener { render() }
        picker.setPhoneNumberValidityListener { _, _ -> render() }

        editText.doAfterTextChanged { render() }
        editText.setOnFocusChangeListener { _, hasFocus ->
            render()
            if (hasFocus) {
                revealWholeInput()
                maybeLaunchPhoneHint()
            }
        }
        editText.setOnEditorActionListener { _, actionId, _ ->
            val e164 = number
            if (actionId == EditorInfo.IME_ACTION_DONE && e164 != null) {
                doneListener?.onDone(this, e164)
                true
            } else {
                false
            }
        }
        binding.vrccClearBtn.setOnClickListener {
            editText.text = null
            editText.requestFocus()
        }
    }

    fun setOnPhoneNumberChangeListener(listener: OnPhoneNumberChangeListener?) {
        changeListener = listener
        lastNotified = null
        render()
    }

    fun setOnDoneListener(listener: OnDoneListener?) {
        doneListener = listener
    }

    fun setNumber(number: String) {
        editText.setText(number)
        editText.setSelection(editText.text.length)
    }

    fun clear() {
        editText.text = null
    }

    fun requestPhoneNumberHint() {
        ensureHintLauncher()?.launch()
    }

    private fun ensureHintLauncher(): PhoneNumberHintLauncher? {
        hintLauncher?.let { return it }
        val activity = PhoneNumberHintLauncher.findActivity(context) ?: return null
        val onResult: (String?) -> Unit = { result -> result?.let(::setNumber) }
        val launcher = if (id != NO_ID) {
            PhoneNumberHintLauncher(activity, "vrcc_phone_hint_$id", onResult)
        } else {
            PhoneNumberHintLauncher(activity, onResult = onResult)
        }
        hintLauncher = launcher
        return launcher
    }

    fun revealWholeInput() {
        if (!isRevealOnKeyboardEnabled) return
        post {
            if (!isAttachedToWindow) return@post
            revealRect.set(0, 0, width, height)
            requestRectangleOnScreen(revealRect, false)
        }
    }

    private fun maybeLaunchPhoneHint() {
        if (!isPhoneNumberHintEnabled || hintRequested || !editText.text.isNullOrEmpty()) return
        hintRequested = true
        requestPhoneNumberHint()
    }

    private fun render() {
        val digits = PhoneNumberHelper.digitsOf(editText.text).length
        val hasText = digits > 0
        val result = picker.validation
        val valid = result.isValid
        val focused = editText.hasFocus()
        val expectedLength = picker.selectedCountry?.max?.toIntOrNull() ?: Int.MAX_VALUE
        val showError = ValidationMessages.shouldShowError(result, focused, digits, expectedLength)

        binding.vrccClearBtn.isVisible = hasText && isEnabled

        val stroke = when {
            showError -> errorColor
            focused -> focusedStrokeColor
            else -> strokeColor
        }
        val strokeWidth = resources.getDimensionPixelSize(if (focused || showError) R.dimen.vrcc_stroke_focused else R.dimen.vrcc_stroke)
        boxBackground.setStroke(strokeWidth, stroke)

        when {
            valid -> setStatus(context.getString(CoreR.string.vrcc_status_valid), CoreR.drawable.vrcc_ic_check_circle, validColor)
            showError -> setStatus(
                ValidationMessages.errorMessage(context, result, picker.selectedCountry),
                CoreR.drawable.vrcc_ic_error,
                errorColor,
            )
            else -> setStatus(context.getString(CoreR.string.vrcc_status_empty), CoreR.drawable.vrcc_ic_info, neutralColor)
        }
        val current = number to valid
        if (current != lastNotified) {
            lastNotified = current
            changeListener?.onPhoneNumberChanged(this, current.first, current.second)
        }
    }

    private fun setStatus(text: String, @DrawableRes icon: Int, @ColorInt color: Int) = with(binding.vrccStatusTv) {
        this.text = text
        setTextColor(color)
        setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0)
        TextViewCompat.setCompoundDrawableTintList(this, ColorStateList.valueOf(color))
    }

    private fun themeColor(attr: Int, @ColorInt fallback: Int): Int = MaterialColors.getColor(context, attr, fallback)

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        picker.isPickerClickable = enabled
        editText.isEnabled = enabled
        render()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnGlobalLayoutListener(imeLayoutListener)
        if (isPhoneNumberHintEnabled && id != NO_ID && !isInEditMode) ensureHintLauncher()
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnGlobalLayoutListener(imeLayoutListener)
        lastImeBottom = -1
        val changingConfig = PhoneNumberHintLauncher.findActivity(context)?.isChangingConfigurations == true
        if (!changingConfig) hintLauncher?.unregister()
        hintLauncher = null
        super.onDetachedFromWindow()
    }

    override fun dispatchSaveInstanceState(container: SparseArray<Parcelable>) = dispatchFreezeSelfOnly(container)

    override fun dispatchRestoreInstanceState(container: SparseArray<Parcelable>) = dispatchThawSelfOnly(container)

    override fun onSaveInstanceState(): Parcelable =
        SavedState(super.onSaveInstanceState()).also { state ->
            state.hintRequested = hintRequested
            children.forEach { it.saveHierarchyState(state.childStates) }
        }

    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state !is SavedState) {
            super.onRestoreInstanceState(state)
            return
        }
        super.onRestoreInstanceState(state.superState)
        hintRequested = state.hintRequested
        children.forEach { it.restoreHierarchyState(state.childStates) }
        render()
    }

    internal class SavedState : BaseSavedState {
        var childStates = SparseArray<Parcelable>()
        var hintRequested = false

        constructor(superState: Parcelable?) : super(superState)

        private constructor(parcel: Parcel, loader: ClassLoader?) : super(parcel, loader) {
            @Suppress("DEPRECATION", "UNCHECKED_CAST")
            childStates = parcel.readSparseArray<Parcelable>(loader) as SparseArray<Parcelable>
            hintRequested = parcel.readInt() == 1
        }

        override fun writeToParcel(out: Parcel, flags: Int) {
            super.writeToParcel(out, flags)
            @Suppress("UNCHECKED_CAST")
            out.writeSparseArray(childStates as SparseArray<Any>)
            out.writeInt(if (hintRequested) 1 else 0)
        }

        companion object {
            @JvmField
            val CREATOR: Parcelable.ClassLoaderCreator<SavedState> = object : Parcelable.ClassLoaderCreator<SavedState> {
                override fun createFromParcel(source: Parcel, loader: ClassLoader?): SavedState = SavedState(source, loader)
                override fun createFromParcel(source: Parcel): SavedState = SavedState(source, null)
                override fun newArray(size: Int): Array<SavedState?> = arrayOfNulls(size)
            }
        }
    }
}
