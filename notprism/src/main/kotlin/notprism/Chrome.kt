package notprism

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.core.animateFloatAsState
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.hazeSource
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import notprism.theme.Glass
import notprism.theme.LocalGlass
import notprism.theme.NpTheme
import notprism.theme.Shapes
import notprism.theme.emphasized

/** The blurred backdrop glass chrome reads; set by [NpApp]. */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * How much of the foot of the screen is covered, for content to scroll clear
 * of: the system bar and any floating chrome. Null takes the system bar alone.
 */
val LocalBottomInset = compositionLocalOf<Dp?> { null }

/**
 * Fills this with [color] in [shape], or, with glass on, with a frosted blur
 * of the content behind tinted by [color].
 */
fun Modifier.chrome(shape: Shape, color: Color, refract: Boolean = true): Modifier = composed {
    val glass = LocalGlass.current
    val haze = LocalHazeState.current
    if (glass == Glass.Off || haze == null) return@composed clip(shape).background(color, shape)
    val c = NpTheme.colors
    val ultra = glass == Glass.Ultra
    // Clear glass bends what's behind it where the device can.
    if (ultra && refract && glassRefracts && LocalBackdrop.current != null) {
        return@composed liquidGlass(shape, color.copy(alpha = if (c.isDark) 0.3f else 0.35f))
    }
    val tint = color.copy(alpha = if (ultra) (if (c.isDark) 0.35f else 0.45f) else (if (c.isDark) 0.6f else 0.7f))
    val background = c.background
    val style = remember(background, tint, color, ultra) {
        HazeBlurStyle {
            backgroundColor(background)
            colorEffects(listOf(HazeColorEffect.tint(tint)))
            blurRadius(if (ultra) 16.dp else 28.dp)
            noiseFactor(if (ultra) 0f else 0.05f)
            fallbackColorEffect(HazeColorEffect.tint(color.copy(alpha = 0.92f)))
        }
    }
    var m = clip(shape).hazeBlur(HazeInput.Sources(haze), style)
    if (ultra) {
        // A lit rim, brightest at the top left.
        m = m.border(
            1.dp,
            Brush.linearGradient(listOf(Color.White.copy(alpha = if (c.isDark) 0.35f else 0.8f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = if (c.isDark) 0.2f else 0.5f))),
            shape,
        )
    }
    m
}

/**
 * Lays [chrome] (a [FloatingDock], say) over [content], with the chrome's
 * frosted glass blurring the content. Glass can't blur anything it is itself
 * part of, so floating chrome that sits inside a page or a tab's screen needs
 * this to have something to frost.
 */
@Composable
fun ChromeOver(
    modifier: Modifier = Modifier,
    chrome: @Composable BoxScope.() -> Unit,
    content: @Composable () -> Unit,
) {
    val haze = rememberHazeState()
    Box(modifier) {
        Box(Modifier.matchParentSize().hazeSource(haze)) { content() }
        CompositionLocalProvider(LocalHazeState provides haze) { chrome() }
    }
}

/** A destination of a [FloatingDock], [BottomBar] or [Sidebar]. */
class NavItem(val label: String, val icon: ImageVector, val selectedIcon: ImageVector = icon)

/** The height of the [FloatingDock]. */
val DockHeight = 62.dp

/** How much of the screen's foot a [FloatingDock] covers, its margin and the system bar included. */
val dockInset: Dp
    @Composable get() = DockHeight + dockBottomMargin + 8.dp

/** The dock's gap from the foot of the screen: the system bar's inset, and at least 12dp. */
private val dockBottomMargin: Dp
    @Composable get() = maxOf(12.dp, with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() })

/**
 * A floating pill of destinations over the foot of the screen. The chosen one
 * sits on a sliding indicator, its icon filled and tinted.
 */
@Composable
fun FloatingDock(items: List<NavItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = NpTheme.colors
    val glass = LocalGlass.current != Glass.Off
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = dockBottomMargin),
        contentAlignment = Alignment.BottomCenter,
    ) {
        BoxWithConstraints(
            Modifier
                .widthIn(max = (items.size * 96).dp)
                .fillMaxWidth()
                .height(DockHeight)
                .shadow(if (glass) 8.dp else 14.dp, Shapes.pill, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.18f))
                .chrome(Shapes.pill, if (c.isDark) c.surfaceRaised else c.surface),
        ) {
            val inset = 4.dp
            val cell = (maxWidth - inset * 2) / items.size
            val x by animateDpAsState(inset + cell * selected, spring(dampingRatio = 0.75f, stiffness = 420f), label = "indicator")
            Box(
                Modifier
                    .offset(x = x)
                    .padding(vertical = inset)
                    .width(cell)
                    .fillMaxHeight()
                    .background(
                        when {
                            glass -> c.text.copy(alpha = 0.08f)
                            c.isDark -> androidx.compose.ui.graphics.lerp(c.surfaceSunken, c.accent, 0.18f)
                            else -> c.surfaceSunken.copy(alpha = 0.55f)
                        },
                        Shapes.pill,
                    ),
            )
            Row(Modifier.padding(horizontal = inset).fillMaxHeight()) {
                items.forEachIndexed { i, item ->
                    val on = i == selected
                    val ink by animateColorAsState(if (on) c.accent else c.textVariant, tween(200), label = "ink")
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pressable({ onSelect(i) }, PressStyle.Shrink, role = Role.Tab),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(item.selectedIcon, size = 26.dp, tint = ink)
                        Text(item.label, style = NpTheme.type.caption2.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = ink, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** A bar of destinations docked to the foot of the screen. */
@Composable
fun BottomBar(items: List<NavItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = NpTheme.colors
    // Docked under the content, with nothing behind it to frost: a solid fill.
    Column(modifier.fillMaxWidth().background(c.surfaceFloating)) {
        Divider()
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(64.dp)) {
            items.forEachIndexed { i, item ->
                // One animation drives the colour, the pill and the icon's
                // change of shape, so nothing switches ahead of the rest.
                val t by animateFloatAsState(if (i == selected) 1f else 0f, tween(200), label = "tab")
                val ink = lerp(c.textSecondary, c.accent, t)
                Column(
                    Modifier.weight(1f).fillMaxHeight().pressable({ onSelect(i) }, PressStyle.Shrink, role = Role.Tab),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.size(56.dp, 30.dp).background(c.accentSoft.copy(alpha = c.accentSoft.alpha * t), Shapes.pill),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (item.selectedIcon === item.icon) Icon(item.icon, size = 24.dp, tint = ink)
                        else {
                            if (t < 1f) Icon(item.icon, Modifier.graphicsLayer { alpha = 1f - t }, size = 24.dp, tint = ink)
                            if (t > 0f) Icon(item.selectedIcon, Modifier.graphicsLayer { alpha = t }, size = 24.dp, tint = ink)
                        }
                    }
                    Text(item.label, Modifier.padding(top = 2.dp), style = NpTheme.type.caption2.emphasized, color = ink, maxLines = 1)
                }
            }
        }
    }
}

/** A column of destinations along the side, for wide windows. */
@Composable
fun Sidebar(items: List<NavItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, header: @Composable () -> Unit = {}) {
    val c = NpTheme.colors
    Column(
        modifier.width(240.dp).fillMaxHeight().background(c.surface).statusBarsPadding().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        header()
        items.forEachIndexed { i, item ->
            val on = i == selected
            val fill by animateColorAsState(if (on) c.accentSoft else Color.Transparent, tween(200), label = "fill")
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(Shapes.pill)
                    .background(fill)
                    .pressable({ onSelect(i) }, role = Role.Tab)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(if (on) item.selectedIcon else item.icon, size = 22.dp, tint = if (on) c.accent else c.text)
                Text(item.label, style = if (on) NpTheme.type.body.emphasized else NpTheme.type.body, color = if (on) c.accent else c.text)
            }
        }
    }
}
