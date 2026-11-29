package notprism

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import notprism.icons.MingCute
import notprism.theme.NpTheme
import notprism.theme.Shapes
import notprism.theme.emphasized

/** The side margin of grouped lists: wider on larger screens. */
val listMargin: Dp
    @Composable get() = 20.dp

/** Where a row sits in its group, so it knows whether to draw a separator. */
internal val LocalRowIsLast = compositionLocalOf { true }

/** Collects the rows of a [ListGroup] or [ListSection]. */
class ListScope internal constructor() {
    internal val rows = mutableListOf<@Composable () -> Unit>()

    /** Adds a row. */
    fun item(content: @Composable () -> Unit) { rows += content }

    /** Adds a row for each of [items]. */
    fun <T> items(items: List<T>, content: @Composable (T) -> Unit) {
        for (it in items) rows += { content(it) }
    }
}

/** Rows in one rounded card, separated by hairlines. */
@Composable
fun ListGroup(modifier: Modifier = Modifier, content: ListScope.() -> Unit) {
    val scope = ListScope().apply(content)
    if (scope.rows.isEmpty()) return
    Surface(modifier.fillMaxWidth(), color = NpTheme.raised, shape = Shapes.group) {
        Column {
            scope.rows.forEachIndexed { i, row ->
                CompositionLocalProvider(LocalRowIsLast provides (i == scope.rows.lastIndex)) { row() }
            }
        }
    }
}

/** A [ListGroup] under a [title] and over a [footer]. */
@Composable
fun ListSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    footer: String? = null,
    /** The first section of a page, set closer to the page's title. */
    atTop: Boolean = false,
    content: ListScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        if (title != null) ListHeader(title, atTop = atTop)
        else if (!atTop) Box(Modifier.height(24.dp))
        ListGroup(content = content)
        if (footer != null) ListFooter(footer)
    }
}

/** A section's title above its group. */
@Composable
fun ListHeader(text: String, modifier: Modifier = Modifier, atTop: Boolean = false) {
    Text(
        text,
        modifier.padding(start = 21.dp, end = 20.dp, top = if (atTop) 13.dp else 33.dp, bottom = 6.dp),
        style = NpTheme.type.headline,
        color = NpTheme.colors.textVariant,
    )
}

/** Small print below a group. */
@Composable
fun ListFooter(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
        style = NpTheme.type.footnote,
        color = NpTheme.colors.textSecondary,
    )
}

/**
 * A row of a list: an optional [leading] icon or picture, a [title] with an
 * optional [subtitle], and an optional [trailing] value, control or chevron.
 * The separator below it starts where the title does.
 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    titleColor: Color = Color.Unspecified,
) {
    val c = NpTheme.colors
    val last = LocalRowIsLast.current
    val separator = c.separator
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Where the title starts, which the separator below lines up with.
    var textStart by remember { mutableFloatStateOf(0f) }
    val fill by animateColorAsState(if (selected) c.accentSoft else Color.Transparent, tween(200), label = "selected")
    Row(
        modifier
            .fillMaxWidth()
            .background(fill)
            .pressable(onClick, PressStyle.Highlight, enabled && (onClick != null || onLongClick != null), onLongClick = onLongClick)
            .drawBehind {
                if (!last) {
                    // A whole number of pixels, so the line stays crisp.
                    val h = maxOf(1f, kotlin.math.round(0.75.dp.toPx()))
                    val y = size.height - h
                    val end = 20.dp.toPx()
                    val (x0, x1) = if (rtl) end to size.width - textStart else textStart to size.width - end
                    drawRect(separator, androidx.compose.ui.geometry.Offset(x0, y), androidx.compose.ui.geometry.Size(x1 - x0, h))
                }
            }
            .heightIn(min = if (subtitle != null) 64.dp else 53.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Box(Modifier.widthIn(min = 24.dp).heightIn(min = 24.dp), contentAlignment = Alignment.Center) {
                CompositionLocalProvider(LocalIconSize provides 20.dp) { ProvideContent(c.accent) { leading() } }
            }
            Box(Modifier.size(16.dp))
        }
        Column(
            Modifier.weight(1f).onPlaced { textStart = if (rtl) it.parentLayoutCoordinates!!.size.width - it.positionInParent().x - it.size.width else it.positionInParent().x },
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(title, color = if (enabled) titleColor else c.textTertiary, style = NpTheme.type.body)
            if (subtitle != null) Text(subtitle, style = NpTheme.type.subheadline, color = c.textSecondary)
        }
        if (trailing != null) {
            Row(
                Modifier.padding(start = 12.dp).widthIn(max = 220.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProvideContent(c.textVariant, NpTheme.type.body) { trailing() }
            }
        }
    }
}

/** The arrow at the end of a row that opens a page. */
@Composable
fun Chevron() = Icon(MingCute.Regular.Right, size = 20.dp, tint = NpTheme.colors.textVariant)

/** A header for a block of content: an icon and a label, with actions at the end. */
@Composable
fun SectionHeading(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = NpTheme.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = 16.dp, end = 20.dp).padding(top = 12.dp, bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, size = 24.dp, tint = c.textVariant)
            Box(Modifier.size(12.dp))
        }
        Text(text, Modifier.weight(1f), style = NpTheme.type.headline, color = c.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { actions() }
    }
}

/** A rounded card on the current surface. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier.pressable(onClick, PressStyle.Both, onClick != null, shape = Shapes.xl),
        color = NpTheme.raised,
        shape = Shapes.xl,
    ) {
        Box(Modifier.padding(padding)) { content() }
    }
}
