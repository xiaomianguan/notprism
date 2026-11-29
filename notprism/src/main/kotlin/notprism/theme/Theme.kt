package notprism.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

val LocalColors = staticCompositionLocalOf { NpColors.fromSeed(Color(0xFF007AFF), dark = false) }
val LocalTypography = staticCompositionLocalOf { NpTypography() }

/** The color text and icons take when given none. */
val LocalContentColor = compositionLocalOf { Color.Black }

/** The style text takes when given none. */
val LocalTextStyle = compositionLocalOf { TextStyle.Default }

/** The fill of the surface content sits on, so controls on it can stand one step above. */
val LocalSurfaceColor = compositionLocalOf<Color?> { null }

/** How translucent chrome (docks, bars, menus) draws. */
enum class Glass {
    /** Solid fills. */
    Off,

    /** A frosted blur of what lies behind. */
    Standard,

    /** A clearer, brighter blur with a lit rim. */
    Ultra,
}

val LocalGlass = compositionLocalOf { Glass.Off }

/** Reads the current theme. */
object NpTheme {
    val colors: NpColors
        @Composable @ReadOnlyComposable get() = LocalColors.current
    val type: NpTypography
        @Composable @ReadOnlyComposable get() = LocalTypography.current
    val glass: Glass
        @Composable @ReadOnlyComposable get() = LocalGlass.current

    /** The surface below the current content. */
    val surface: Color
        @Composable @ReadOnlyComposable get() = LocalSurfaceColor.current ?: LocalColors.current.background

    /** The fill for a control set on the current surface. */
    val raised: Color
        @Composable @ReadOnlyComposable get() = LocalColors.current.raisedOver(surface)
}

/** Provides [colors] and [typography] to [content]. */
@Composable
fun NpTheme(
    colors: NpColors,
    typography: NpTypography = NpTypography(),
    glass: Glass = Glass.Off,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalColors provides colors,
        LocalTypography provides typography,
        LocalGlass provides glass,
        LocalContentColor provides colors.text,
        LocalTextStyle provides typography.body,
        LocalSurfaceColor provides colors.background,
        content = content,
    )
}
