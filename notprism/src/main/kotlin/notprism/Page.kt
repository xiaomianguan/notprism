package notprism

import androidx.compose.foundation.layout.ime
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
    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().keyboardViewport().verticalScroll(scrollState).padding(pagePadding(horizontalPadding)),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) { content() }
        PageBar(title, onBack, actions, scrolled)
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
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().keyboardViewport(),
            state = state,
            contentPadding = pagePadding(horizontalPadding),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
        PageBar(title, onBack, actions, scrolled)
    }
}

@Composable
private fun defaultBack(): (() -> Unit)? {
    val nav = LocalNavigator.current
    return if (LocalPageIndex.current > 0) ({ nav.pop() }) else null
}

/** A page's bar: back button, title and actions over a backdrop that shows as [scrolled] nears 1. */
@Composable
fun PageBar(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}, scrolled: Float = 0f) {
    val c = NpTheme.colors
    val d = LocalDensity.current
    val top = with(d) { WindowInsets.statusBars.getTop(this).toDp() }
    val bg = c.background
    Box(
        Modifier
            .fillMaxWidth()
            .height(top + PageBarHeight + 20.dp)
            .drawBehind {
                if (scrolled > 0f) {
                    // Solid behind the bar, fading out below it.
                    val solid = (top + PageBarHeight).toPx() / size.height
                    drawRect(
                        Brush.verticalGradient(
                            0f to bg.copy(alpha = scrolled),
                            solid to bg.copy(alpha = 0.92f * scrolled),
                            1f to bg.copy(alpha = 0f),
                        ),
                    )
                }
            },
    ) {
        Row(
            Modifier.padding(top = top).fillMaxWidth().height(PageBarHeight).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                Box(Modifier.padding(start = 4.dp, end = 16.dp)) {
                    IconButton(MingCute.Regular.ArrowLeft, onBack, contentDescription = "Back")
                }
            }
            Text(title, Modifier.weight(1f), style = NpTheme.type.pageTitle, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { actions() }
        }
    }
}
