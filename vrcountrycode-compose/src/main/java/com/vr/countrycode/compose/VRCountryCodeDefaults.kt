package com.vr.countrycode.compose

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse

@Immutable
class VRCountryCodeColors(
    val textColor: Color,
    val arrowColor: Color,
    val sheetContainerColor: Color,
    val sheetContentColor: Color,
    val sectionHeaderColor: Color,
    val sectionHeaderContainerColor: Color,
    val selectedIconColor: Color,
) {

    fun copy(
        textColor: Color = this.textColor,
        arrowColor: Color = this.arrowColor,
        sheetContainerColor: Color = this.sheetContainerColor,
        sheetContentColor: Color = this.sheetContentColor,
        sectionHeaderColor: Color = this.sectionHeaderColor,
        sectionHeaderContainerColor: Color = this.sectionHeaderContainerColor,
        selectedIconColor: Color = this.selectedIconColor,
    ) = VRCountryCodeColors(
        textColor.takeOrElse { this.textColor },
        arrowColor.takeOrElse { this.arrowColor },
        sheetContainerColor.takeOrElse { this.sheetContainerColor },
        sheetContentColor.takeOrElse { this.sheetContentColor },
        sectionHeaderColor.takeOrElse { this.sectionHeaderColor },
        sectionHeaderContainerColor.takeOrElse { this.sectionHeaderContainerColor },
        selectedIconColor.takeOrElse { this.selectedIconColor },
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is VRCountryCodeColors) return false
        return textColor == other.textColor &&
            arrowColor == other.arrowColor &&
            sheetContainerColor == other.sheetContainerColor &&
            sheetContentColor == other.sheetContentColor &&
            sectionHeaderColor == other.sectionHeaderColor &&
            sectionHeaderContainerColor == other.sectionHeaderContainerColor &&
            selectedIconColor == other.selectedIconColor
    }

    override fun hashCode(): Int {
        var result = textColor.hashCode()
        result = 31 * result + arrowColor.hashCode()
        result = 31 * result + sheetContainerColor.hashCode()
        result = 31 * result + sheetContentColor.hashCode()
        result = 31 * result + sectionHeaderColor.hashCode()
        result = 31 * result + sectionHeaderContainerColor.hashCode()
        result = 31 * result + selectedIconColor.hashCode()
        return result
    }
}

object VRCountryCodeDefaults {

    @Composable
    fun colors(
        textColor: Color = Color.Unspecified,
        arrowColor: Color = Color.Unspecified,
        sheetContainerColor: Color = Color.Unspecified,
        sheetContentColor: Color = Color.Unspecified,
        sectionHeaderColor: Color = Color.Unspecified,
        sectionHeaderContainerColor: Color = Color.Unspecified,
        selectedIconColor: Color = Color.Unspecified,
    ): VRCountryCodeColors {
        val scheme = MaterialTheme.colorScheme
        return VRCountryCodeColors(
            textColor = textColor,
            arrowColor = arrowColor,
            sheetContainerColor = sheetContainerColor.takeOrElse { scheme.surfaceContainerLow },
            sheetContentColor = sheetContentColor.takeOrElse { scheme.onSurface },
            sectionHeaderColor = sectionHeaderColor.takeOrElse { scheme.primary },
            sectionHeaderContainerColor = sectionHeaderContainerColor.takeOrElse { sheetContainerColor.takeOrElse { scheme.surfaceContainerLow } },
            selectedIconColor = selectedIconColor.takeOrElse { scheme.primary },
        )
    }
}
