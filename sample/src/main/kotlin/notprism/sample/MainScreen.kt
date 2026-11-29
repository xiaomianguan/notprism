package notprism.sample

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import notprism.BottomBar
import notprism.ChromeOver
import notprism.FloatingDock
import notprism.LocalBottomInset
import notprism.NavItem
import notprism.Sidebar
import notprism.Text
import notprism.dockInset
import notprism.icons.MingCute
import notprism.theme.NpTheme
import notprism.theme.emphasized
import kotlin.math.abs

private class Tab(val item: NavItem, val page: @Composable () -> Unit)

private val tabs = listOf(
    Tab(NavItem("Home", MingCute.Regular.Home3, MingCute.Filled.Home3)) { HomeTab() },
    Tab(NavItem("Icons", MingCute.Regular.Grid2, MingCute.Filled.Grid2)) { IconsTab() },
    Tab(NavItem("Colors", MingCute.Regular.Palette, MingCute.Filled.Palette)) { ColorsTab() },
    Tab(NavItem("Type", MingCute.Regular.Font, MingCute.Filled.Font)) { TypeTab() },
    Tab(NavItem("Settings", MingCute.Regular.Settings3, MingCute.Filled.Settings3)) { SettingsTab() },
)

/**
 * The sample's home: a page per tab, switched by the floating dock or docked
 * bar on a phone and a sidebar on a wide window. Tabs slide across, or cross
 * fade in place, as the theme settings choose.
 */
@Composable
fun MainScreen() {
    val s = LocalSettings.current
    val wide = LocalConfiguration.current.screenWidthDp >= 720
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val pager = rememberPagerState(selected) { tabs.size }
    val scope = rememberCoroutineScope()
    val fade = s.tabMotion == TabMotion.Fade

    fun go(i: Int) {
        if (i == selected) return
        selected = i
        scope.launch {
            if (wide || abs(i - pager.currentPage) > 1 && fade) pager.scrollToPage(i)
            else pager.animateScrollToPage(i, animationSpec = tween(if (fade) 220 else 320, easing = FastOutSlowInEasing))
        }
    }

    val pages: @Composable () -> Unit = {
        // Every tab stays composed, so switching never stalls to build one mid-animation.
        HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = false, beyondViewportPageCount = tabs.size - 1) { i ->
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    if (fade) {
                        // Hold the page in place and fade it instead of sliding.
                        val offset = (pager.currentPage - i) + pager.currentPageOffsetFraction
                        translationX = offset * size.width
                        alpha = 1f - abs(offset).coerceIn(0f, 1f)
                    }
                },
            ) { tabs[i].page() }
        }
    }

    if (wide) {
        Row(Modifier.fillMaxSize()) {
            Sidebar(tabs.map { it.item }, selected, ::go, header = {
                Text("notprism", Modifier.padding(start = 14.dp, top = 12.dp, bottom = 16.dp), style = NpTheme.type.title2.emphasized)
            })
            Box(Modifier.weight(1f)) { pages() }
        }
        return
    }
    when (s.barStyle) {
        BarStyle.Floating -> ChromeOver(
            Modifier.fillMaxSize(),
            chrome = { FloatingDock(tabs.map { it.item }, selected, ::go, Modifier.align(Alignment.BottomCenter)) },
        ) {
            CompositionLocalProvider(LocalBottomInset provides dockInset) { pages() }
        }
        BarStyle.Docked -> Column(Modifier.fillMaxSize()) {
            // The bar takes the navigation bar's inset itself.
            Box(Modifier.weight(1f).fillMaxWidth()) {
                CompositionLocalProvider(LocalBottomInset provides 0.dp) { pages() }
            }
            BottomBar(tabs.map { it.item }, selected, ::go)
        }
    }
}
