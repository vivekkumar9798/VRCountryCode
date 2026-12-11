package com.vr.countrycode.view

import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.view.ViewGroup
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doOnTextChanged
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.vr.countrycode.core.R as CoreR
import com.vr.countrycode.model.Country
import com.vr.countrycode.view.adapter.CountryListAdapter
import com.vr.countrycode.view.adapter.CountryListItem
import com.vr.countrycode.views.R
import com.vr.countrycode.views.databinding.VrccSheetCountryPickerBinding

internal data class CountryPickerConfig(
    val countries: List<Country>,
    val preferred: List<Country>,
    val recent: List<Country> = emptyList(),
    val selectedIso: String? = null,
    val showSearch: Boolean = true,
    val showPhoneCode: Boolean = true,
    val autoShowKeyboard: Boolean = false,
    val typeface: Typeface? = null,
    val textColor: Int? = null,
    val backgroundColor: Int? = null,
)

internal class CountryPickerBottomSheet(
    context: Context,
    private val config: CountryPickerConfig,
    private val onCountrySelected: (Country) -> Unit,
) : BottomSheetDialog(context, R.style.VrccCountryCode_BottomSheet) {

    private val binding = VrccSheetCountryPickerBinding.inflate(layoutInflater)
    private val adapter = CountryListAdapter(config.showPhoneCode, config.selectedIso, config.typeface, config.textColor)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupSheet()
        setupViews()
        applyFilter("")
    }

    private fun setupSheet() {
        val sheetHeight = (context.resources.displayMetrics.heightPixels * SHEET_HEIGHT_RATIO).toInt()
        binding.root.updateLayoutParams<ViewGroup.LayoutParams> { height = sheetHeight }
        behavior.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
            peekHeight = sheetHeight
        }
    }

    private fun setupViews() = with(binding) {
        config.typeface?.let {
            vrccTitleTv.typeface = it
            vrccSearchEdt.typeface = it
            vrccNoResultTv.typeface = it
        }
        config.textColor?.let {
            vrccTitleTv.setTextColor(it)
            vrccNoResultTv.setTextColor(it)
            vrccSearchEdt.setTextColor(it)
        }
        config.backgroundColor?.let { vrccSheetRoot.setBackgroundColor(it) }

        vrccCountryLv.adapter = adapter
        vrccCountryLv.setOnItemClickListener { _, _, position, _ ->
            val item = adapter.getItem(position) as? CountryListItem.Item ?: return@setOnItemClickListener
            hideKeyboard()
            onCountrySelected(item.country)
            dismiss()
        }

        vrccSearchTil.isVisible = config.showSearch
        vrccSearchEdt.doOnTextChanged { text, _, _, _ -> applyFilter(text?.toString().orEmpty()) }

        if (config.showSearch && config.autoShowKeyboard) {
            vrccSearchEdt.requestFocus()
            window?.let { WindowCompat.getInsetsController(it, vrccSearchEdt).show(WindowInsetsCompat.Type.ime()) }
        }
    }

    private fun applyFilter(query: String) {
        val recent = config.recent.filter { it.matches(query) }
        val shown = recent.mapTo(HashSet()) { it.iso }
        val preferred = config.preferred.filter { it.iso !in shown && it.matches(query) }
        val others = config.countries.filter { it.matches(query) }
        val items = buildList {
            if (recent.isNotEmpty()) {
                add(CountryListItem.Header(CoreR.string.vrcc_section_recent))
                recent.forEach { add(CountryListItem.Item(it)) }
            }
            if (preferred.isNotEmpty()) {
                add(CountryListItem.Header(CoreR.string.vrcc_section_suggested))
                preferred.forEach { add(CountryListItem.Item(it)) }
            }
            if (others.isNotEmpty()) {
                if (isNotEmpty()) add(CountryListItem.Header(CoreR.string.vrcc_section_all))
                others.forEach { add(CountryListItem.Item(it)) }
            }
        }
        adapter.submit(items)
        binding.vrccNoResultTv.isVisible = items.isEmpty()
        binding.vrccCountryLv.isVisible = items.isNotEmpty()
    }

    private fun hideKeyboard() {
        window?.let { WindowCompat.getInsetsController(it, binding.vrccSearchEdt).hide(WindowInsetsCompat.Type.ime()) }
    }

    private companion object {
        const val SHEET_HEIGHT_RATIO = 0.85f
    }
}
