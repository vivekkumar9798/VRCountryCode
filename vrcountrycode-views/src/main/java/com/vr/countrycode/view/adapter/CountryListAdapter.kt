package com.vr.countrycode.view.adapter

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.SectionIndexer
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import com.vr.countrycode.core.R as CoreR
import com.vr.countrycode.model.Country
import com.vr.countrycode.views.R
import com.vr.countrycode.views.databinding.VrccItemCountryBinding
import com.vr.countrycode.views.databinding.VrccItemHeaderBinding
import java.text.Normalizer
import java.util.Locale

internal sealed interface CountryListItem {
    data class Item(val country: Country) : CountryListItem
    data class Header(@param:StringRes val titleRes: Int) : CountryListItem
}

internal class CountryListAdapter(
    private val showPhoneCode: Boolean,
    private val selectedIso: String?,
    private val typeface: Typeface?,
    private val textColor: Int?,
) : BaseAdapter(), SectionIndexer {

    private var items: List<CountryListItem> = emptyList()
    private var sections: Array<String> = emptyArray()
    private var sectionStarts: IntArray = IntArray(0)

    fun submit(newItems: List<CountryListItem>) {
        items = newItems
        buildSections()
        notifyDataSetChanged()
    }

    private fun buildSections() {
        val lastHeader = items.indexOfLast { it is CountryListItem.Header }
        val letters = ArrayList<String>()
        val starts = ArrayList<Int>()
        items.forEachIndexed { index, item ->
            if (index <= lastHeader || item !is CountryListItem.Item) return@forEachIndexed
            val letter = indexLetter(item.country.name)
            if (letters.lastOrNull() != letter) {
                letters += letter
                starts += index
            }
        }
        sections = letters.toTypedArray()
        sectionStarts = starts.toIntArray()
    }

    private fun indexLetter(name: String): String {
        val first = name.trim().firstOrNull() ?: return "#"
        val plain = Normalizer.normalize(first.toString(), Normalizer.Form.NFD).firstOrNull() ?: first
        return if (plain.isLetter()) plain.toString().uppercase(Locale.getDefault()) else "#"
    }

    override fun getSections(): Array<String> = sections

    override fun getPositionForSection(sectionIndex: Int): Int =
        sectionStarts.getOrElse(sectionIndex.coerceIn(0, (sectionStarts.size - 1).coerceAtLeast(0))) { 0 }

    override fun getSectionForPosition(position: Int): Int {
        val index = sectionStarts.indexOfLast { it <= position }
        return index.coerceAtLeast(0)
    }

    override fun getCount(): Int = items.size

    override fun getItem(position: Int): CountryListItem = items[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getViewTypeCount(): Int = 2

    override fun getItemViewType(position: Int): Int = when (items[position]) {
        is CountryListItem.Item -> TYPE_COUNTRY
        is CountryListItem.Header -> TYPE_HEADER
    }

    override fun isEnabled(position: Int): Boolean = items[position] is CountryListItem.Item

    override fun areAllItemsEnabled(): Boolean = false

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
        when (val item = items[position]) {
            is CountryListItem.Header -> {
                val binding = (convertView?.tag as? VrccItemHeaderBinding)
                    ?: VrccItemHeaderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
                        .also { it.root.tag = it }
                binding.vrccHeaderTv.setText(item.titleRes)
                typeface?.let { binding.vrccHeaderTv.typeface = it }
                binding.root
            }
            is CountryListItem.Item -> {
                val binding = (convertView?.tag as? VrccItemCountryBinding)
                    ?: VrccItemCountryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
                        .also { it.root.tag = it }
                bind(binding, item.country)
                binding.root
            }
        }

    private fun bind(binding: VrccItemCountryBinding, country: Country) = with(binding) {
        val context = root.context
        val selected = country.iso == selectedIso
        vrccFlagTv.text = country.flag
        vrccFlagTv.isVisible = country.flag.isNotEmpty()
        vrccCountryNameTv.text = context.getString(CoreR.string.vrcc_country_name_and_code, country.name, country.isoUpper)
        vrccCodeTv.isVisible = showPhoneCode
        vrccCodeTv.text = context.getString(CoreR.string.vrcc_phone_code, country.dialPrefix)
        vrccCheckImv.isVisible = selected
        root.isActivated = selected
        typeface?.let {
            vrccCountryNameTv.typeface = it
            vrccCodeTv.typeface = it
        }
        textColor?.let {
            vrccCountryNameTv.setTextColor(it)
            vrccCodeTv.setTextColor(it)
        }
    }

    private companion object {
        const val TYPE_COUNTRY = 0
        const val TYPE_HEADER = 1
    }
}
