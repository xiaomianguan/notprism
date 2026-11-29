package notprism.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * A type ramp after the sizes of Apple's Dynamic Type scale at its default
 * setting, one sp per point. Each step has a regular and an emphasized weight.
 */
@Immutable
class NpTypography(val fontFamily: FontFamily? = null) {
    val largeTitle = style(34, 41)
    val title1 = style(28, 34)
    /** An app bar's title. */
    val pageTitle = style(20, 25)
    val title2 = style(22, 28)
    val title3 = style(20, 25)
    val headline = style(17, 22, FontWeight.SemiBold)
    val body = style(17, 22)
    val callout = style(16, 21)
    val subheadline = style(15, 20)
    val footnote = style(13, 18)
    val caption1 = style(12, 16)
    val caption2 = style(11, 13)

    val all: List<Pair<String, TextStyle>>
        get() = listOf(
            "largeTitle" to largeTitle, "title1" to title1, "pageTitle" to pageTitle, "title2" to title2,
            "title3" to title3, "headline" to headline, "body" to body, "callout" to callout,
            "subheadline" to subheadline, "footnote" to footnote, "caption1" to caption1, "caption2" to caption2,
        )

    private fun style(size: Int, leading: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = fontFamily,
        fontSize = size.sp,
        lineHeight = (leading.toFloat() / size).em,
        fontWeight = weight,
        letterSpacing = 0.sp,
    )
}

/** The bolder cut of a style: semibold for text, bold for titles. */
val TextStyle.emphasized: TextStyle
    get() = copy(fontWeight = if ((fontSize.value) >= 20f) FontWeight.Bold else FontWeight.SemiBold)

/** Figures of equal width, for numbers that change in place. */
val TextStyle.tabular: TextStyle get() = copy(fontFeatureSettings = "tnum")
