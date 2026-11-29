package notprism.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.hct.Hct

/** How strongly the seed color carries into the palette. */
enum class ColorStyle {
    /** The seed itself as the accent, over nearly neutral surfaces. */
    Vivid,

    /** The seed as the accent, with surfaces that lean toward it. */
    Tinted,

    /** A calmer, less saturated accent and gently tinted surfaces. */
    Soft,

    /** Shades of gray only. */
    Monochrome,
}

/**
 * The color roles every component draws with.
 *
 * Surfaces stack in depth: [background] is the page, [surface] a card on it,
 * [surfaceRaised] something set on a card, [surfaceSunken] a well or track.
 * [surfaceFloating] is for bars and menus that float over content.
 */
@Immutable
data class NpColors(
    val isDark: Boolean,
    val accent: Color,
    val onAccent: Color,
    /** A faint wash of the accent, for selected rows and tonal fills. */
    val accentSoft: Color,
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val surfaceSunken: Color,
    val surfaceFloating: Color,
    val text: Color,
    val textSecondary: Color,
    /** A firmer gray than [textSecondary], for list headers, chevrons and unselected icons. */
    val textVariant: Color,
    val textTertiary: Color,
    val separator: Color,
    val outline: Color,
    val danger: Color,
    val onDanger: Color,
    val success: Color,
    val warning: Color,
    val scrim: Color,
    val shadow: Color,
) {
    /** The surface one step above [color], for content set on it. */
    fun raisedOver(color: Color): Color = when (color) {
        background -> surface
        surface -> surfaceRaised
        surfaceRaised -> surfaceSunken
        else -> surfaceRaised
    }

    companion object {
        /** A full set of roles from one [seed] color. */
        fun fromSeed(
            seed: Color,
            dark: Boolean,
            style: ColorStyle = ColorStyle.Vivid,
            pureBlack: Boolean = false,
        ): NpColors = build(seed, dark, style, pureBlack)
    }
}

private fun tone(hue: Double, chroma: Double, tone: Double) = Color(Hct.from(hue, chroma, tone).toInt())

private fun contentOn(c: Color) = if (c.luminance() > 0.45f) Color(0xFF111111) else Color.White

private fun build(seed: Color, dark: Boolean, style: ColorStyle, pureBlack: Boolean): NpColors {
    val hct = Hct.fromInt(seed.toArgb())
    val hue = hct.hue
    // How much the seed's hue tints the neutral surfaces and text.
    val tint = when (style) {
        ColorStyle.Vivid -> 3.0
        ColorStyle.Tinted -> 10.0
        ColorStyle.Soft -> 6.0
        ColorStyle.Monochrome -> 0.0
    }
    fun n(t: Double, extra: Double = 1.0) = tone(hue, tint * extra, t)

    val accent = when (style) {
        ColorStyle.Vivid, ColorStyle.Tinted ->
            // The seed as given; a dark seed is lifted to read on a dark page.
            if (dark && hct.tone < 55) tone(hue, hct.chroma, 68.0) else seed
        ColorStyle.Soft -> tone(hue, minOf(hct.chroma, 40.0), if (dark) 78.0 else 48.0)
        ColorStyle.Monochrome -> n(if (dark) 92.0 else 18.0)
    }
    val onAccent = contentOn(accent)

    val background: Color
    val surface: Color
    val raised: Color
    val sunken: Color
    val floating: Color
    if (dark) {
        background = if (pureBlack) Color.Black else n(5.0)
        surface = if (pureBlack) n(9.0) else n(12.0)
        raised = n(19.0)
        sunken = n(25.0)
        floating = n(17.0)
    } else {
        background = n(94.5)
        surface = n(98.2)
        raised = n(95.5)
        sunken = n(90.0)
        floating = n(99.5)
    }
    val text = n(if (dark) 95.0 else 10.0)
    return NpColors(
        isDark = dark,
        accent = accent,
        onAccent = onAccent,
        accentSoft = lerp(surface, accent, if (dark) 0.22f else 0.12f),
        background = background,
        surface = surface,
        surfaceRaised = raised,
        surfaceSunken = sunken,
        surfaceFloating = floating,
        text = text,
        textSecondary = n(if (dark) 70.0 else 44.0, 2.7),
        textVariant = n(if (dark) 82.0 else 30.0, 3.0),
        textTertiary = n(if (dark) 52.0 else 62.0, 2.0),
        separator = n(if (dark) 24.0 else 88.0),
        outline = n(if (dark) 38.0 else 78.0),
        danger = if (dark) Color(0xFFFF6961) else Color(0xFFE5342B),
        onDanger = Color.White,
        success = if (dark) Color(0xFF4CD964) else Color(0xFF2FB24C),
        warning = if (dark) Color(0xFFFFB340) else Color(0xFFF29A0C),
        scrim = Color.Black.copy(alpha = if (dark) 0.5f else 0.3f),
        shadow = Color.Black,
    )
}

/** The color of [hue] (degrees), [chroma] and [tone] (0 black..100 white) in the HCT color space. */
fun hctColor(hue: Double, chroma: Double, tone: Double): Color = tone(hue, chroma, tone)

/** Black or white, whichever reads on [color]. */
fun contentColorFor(color: Color): Color = contentOn(color)
