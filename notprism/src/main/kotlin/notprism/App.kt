package notprism

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import notprism.theme.Glass
import notprism.theme.NpColors
import notprism.theme.NpTheme
import notprism.theme.NpTypography

/**
 * The root of an app: the theme, a [Navigator] whose first page is [home],
 * and the overlay layer for dialogs, sheets, menus and banners.
 *
 * Changing [colors] eases every color to its new value. [textScale] scales
 * all text; null follows the system's font size.
 */
@Composable
fun NpApp(
    colors: NpColors,
    typography: NpTypography = remember { NpTypography() },
    glass: Glass = Glass.Off,
    textScale: Float? = null,
    home: @Composable () -> Unit,
) {
    val current by rememberUpdatedState(home)
    val nav = remember { Navigator { current() } }
    val overlays = remember { Overlays() }
    val textMenu = remember(overlays) { NpTextMenu(overlays) }
    val haze = rememberHazeState()
    val backdrop = Backdrop(androidx.compose.ui.graphics.rememberGraphicsLayer()).let { b -> remember(b.layer) { b } }
    val shown = animateColors(colors)
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !colors.isDark
            isAppearanceLightNavigationBars = !colors.isDark
        }
    }
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides if (textScale == null) density else Density(density.density, textScale),
        LocalNavigator provides nav,
        LocalOverlays provides overlays,
        LocalHazeState provides haze,
        LocalBackdrop provides backdrop,
        androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider provides textMenu,
    ) {
        NpTheme(shown, typography, glass) {
            Box(Modifier.fillMaxSize().onGloballyPositioned { textMenu.root = it }) {
                NavigatorHost(nav, Modifier.hazeSource(haze).backdropHost(backdrop))
                OverlayHost(overlays)
            }
        }
    }
}

/** [target], with every role easing to its new color. */
@Composable
private fun animateColors(target: NpColors): NpColors {
    val spec = tween<Color>(350)
    @Composable fun a(c: Color) = animateColorAsState(c, spec, label = "color").value
    return NpColors(
        isDark = target.isDark,
        accent = a(target.accent),
        onAccent = a(target.onAccent),
        accentSoft = a(target.accentSoft),
        background = a(target.background),
        surface = a(target.surface),
        surfaceRaised = a(target.surfaceRaised),
        surfaceSunken = a(target.surfaceSunken),
        surfaceFloating = a(target.surfaceFloating),
        text = a(target.text),
        textSecondary = a(target.textSecondary),
        textVariant = a(target.textVariant),
        textTertiary = a(target.textTertiary),
        separator = a(target.separator),
        outline = a(target.outline),
        danger = a(target.danger),
        onDanger = a(target.onDanger),
        success = a(target.success),
        warning = a(target.warning),
        scrim = a(target.scrim),
        shadow = target.shadow,
    )
}
