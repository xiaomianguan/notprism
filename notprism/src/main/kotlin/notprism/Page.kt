package notprism

import notprism.theme.emphasized
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.HazeState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import notprism.icons.MingCute
import notprism.theme.NpTheme

/** The index of the page on the navigator's stack, so the first shows no back button. */
internal val LocalPageIndex = compositionLocalOf { 0 }

/** The height of a [Page]'s bar, below the status bar. */
val PageBarHeight = 72.dp

/** Padding that clears a [Page]'s bar at the top and floating chrome at the foot. */
@Composable
fun pagePadding(horizontal: Dp = 0.dp, extraTop: Dp = 0.dp, extraBottom: Dp = 24.dp): PaddingValues {
    val d = LocalDensity.current
    val top = with(d) { WindowInsets.statusBars.getTop(this).toDp() } + PageBarHeight + extraTop
    val chrome = LocalBottomInset.current ?: with(d) { WindowInsets.navigationBars.getBottom(this).toDp() }
    // While the keyboard is up, the page's viewport already stops at it (see
    // [keyboardViewport]), so only what the keyboard doesn't cover is left.
    val bottom = (chrome - keyboardHeight()).coerceAtLeast(0.dp) + extraBottom
    return PaddingValues(start = horizontal, end = horizontal, top = top, bottom = bottom)
}

@Composable
private fun keyboardHeight(): Dp = with(LocalDensity.current) { WindowInsets.ime.getBottom(this).toDp() }

/**
 * Ends a page's scrolling viewport at the top of the keyboard, so a focused
 * field scrolls clear of it and the content can scroll all the way up.
 */
@Composable
private fun Modifier.keyboardViewport(): Modifier = padding(bottom = keyboardHeight())

/**
 * A page: a bar with a back button (on any page but the first), a title and
 * [actions], over scrolling [content]. The content runs under the bar, which
 * fades in a backdrop once it scrolls.
 */
@Composable
fun Page(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    onBack: (() -> Unit)? = defaultBack(),
    scrollState: ScrollState = rememberScrollState(),
    horizontalPadding: Dp = listMargin,
    spacing: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val d = LocalDensity.current
    val scrolled by remember(scrollState) { derivedStateOf { (scrollState.value / with(d) { 16.dp.toPx() }).coerceIn(0f, 1f) } }
    val backdrop = rememberPageBackdrop()
    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().keyboardViewport().pageBackdrop(backdrop).verticalScroll(scrollState).padding(pagePadding(horizontalPadding)),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) { content() }
        PageBar(title, onBack, actions, scrolled, backdrop)
    }
}

/** A [Page] whose content is a lazy list, for long or unbounded content. */
@Composable
fun LazyPage(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    onBack: (() -> Unit)? = defaultBack(),
    state: LazyListState = rememberLazyListState(),
    horizontalPadding: Dp = listMargin,
    spacing: Dp = 0.dp,
    content: LazyListScope.() -> Unit,
) {
    val scrolled by remember(state) {
        derivedStateOf { if (state.firstVisibleItemIndex > 0) 1f else (state.firstVisibleItemScrollOffset / 40f).coerceIn(0f, 1f) }
    }
    val backdrop = rememberPageBackdrop()
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().keyboardViewport().pageBackdrop(backdrop),
            state = state,
            contentPadding = pagePadding(horizontalPadding),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
        PageBar(title, onBack, actions, scrolled, backdrop)
    }
}

@Composable
private fun defaultBack(): (() -> Unit)? {
    val nav = LocalNavigator.current
    return if (LocalPageIndex.current > 0) ({ nav.pop() }) else null
}

/**
 * What a [PageBar] blurs: the page's content, marked with [pageBackdrop].
 * [Page] and [LazyPage] set this up themselves; a page built by hand creates
 * one with [rememberPageBackdrop].
 */
class PageBackdrop internal constructor(internal val haze: HazeState)

/** A [PageBackdrop] for a hand-built page. */
@Composable
fun rememberPageBackdrop(): PageBackdrop {
    val haze = rememberHazeState()
    return remember(haze) { PageBackdrop(haze) }
}

/** Marks this content as what the page's bar blurs as it scrolls under. */
fun Modifier.pageBackdrop(backdrop: PageBackdrop): Modifier = hazeSource(backdrop.haze)

/**
 * A page's bar: back button, title and actions, and an optional [header]
 * under them (a search field, say). As the content scrolls under it
 * ([scrolled] nears 1), a blur fades in behind it, strongest at the top and
 * easing off below the bar.
 *
 * A page with no back button is a top-level page, and gets a [large] title.
 * [navigationIcon] and [navigationLabel] change the back button (a close
 * button on a sheet-like page, say); [onBack] still decides whether it shows.
 */
@Composable
fun PageBar(
    title: String,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {},
    scrolled: Float = 0f,
    backdrop: PageBackdrop? = null,
    large: Boolean = onBack == null,
    navigationIcon: ImageVector = MingCute.Regular.ArrowLeft,
    navigationLabel: String = "Back",
    header: (@Composable () -> Unit)? = null,
) {
    val c = NpTheme.colors
    val d = LocalDensity.current
    val top = with(d) { WindowInsets.statusBars.getTop(this).toDp() }
    val bg = c.background
    val fade = 36.dp
    var headerHeight by remember { mutableIntStateOf(0) }
    val barBottomPx = with(d) { (top + PageBarHeight * 0.6f).toPx() } + headerHeight
    Box(
        Modifier
            .fillMaxWidth()
            .then(
                if (backdrop != null && glassBlurs) Modifier.hazeBlur(
                    HazeInput.Sources(backdrop.haze),
                    remember(scrolled, bg, c.isDark, barBottomPx) {
                        HazeBlurStyle {
                            alpha(scrolled)
                            blurEnabled(scrolled > 0f)
                            backgroundColor(bg)
                            blurRadius(24.dp)
                            noiseFactor(0f)
                            colorEffects(listOf(HazeColorEffect.tint(bg.copy(alpha = if (c.isDark) 0.72f else 0.68f))))
                            // Full strength through the status bar, most of the bar
                            // and the header, then easing to nothing below them.
                            progressive(HazeProgressive.verticalGradient(
                                easing = FastOutSlowInEasing,
                                startY = barBottomPx,
                                startIntensity = 1f,
                                endIntensity = 0f,
                            ))
                        }
                    },
                ) else Modifier.drawBehind {
                    if (scrolled > 0f) {
                        // No blur to be had: solid behind the bar, fading out below it.
                        val solid = (size.height - fade.toPx()) / size.height
                        drawRect(
                            Brush.verticalGradient(
                                0f to bg.copy(alpha = scrolled),
                                solid to bg.copy(alpha = 0.92f * scrolled),
                                1f to bg.copy(alpha = 0f),
                            ),
                        )
                    }
                },
            ),
    ) {
        Column(Modifier.padding(top = top).fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().height(PageBarHeight).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    Box(Modifier.padding(start = 4.dp, end = 16.dp)) {
                        IconButton(navigationIcon, onBack, contentDescription = navigationLabel)
                    }
                }
                Text(
                    title,
                    Modifier.weight(1f).padding(start = if (large && onBack == null) 4.dp else 0.dp),
                    style = if (large) NpTheme.type.title1.emphasized else NpTheme.type.pageTitle.emphasized,
                    maxLines = 1,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { actions() }
            }
            if (header != null) Box(Modifier.fillMaxWidth().onSizeChanged { headerHeight = it.height }) { header() }
            Spacer(Modifier.height(fade))
        }
    }
}

/** Whether the device can blur what's behind (API 31+). */
private val glassBlurs = android.os.Build.VERSION.SDK_INT >= 31
