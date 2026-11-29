package notprism

import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.composed
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import notprism.theme.LocalContentColor
import notprism.theme.LocalSurfaceColor
import notprism.theme.LocalTextStyle

/** Text in the current style and content color. */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle? = null,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textAlign: TextAlign? = null,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    val base = LocalTextStyle.current.merge(style)
    val c = when {
        color.isSpecified -> color
        base.color.isSpecified -> base.color
        else -> LocalContentColor.current
    }
    BasicText(
        text,
        modifier,
        style = base.copy(color = c, textAlign = textAlign ?: base.textAlign),
        maxLines = maxLines,
        overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else overflow,
        onTextLayout = onTextLayout,
    )
}

/** The size icons take when given none. */
val LocalIconSize = androidx.compose.runtime.compositionLocalOf { 24.dp }

/** A vector icon, [LocalIconSize] (24dp) by default, tinted with [tint], the content color by default. */
@Composable
fun Icon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = LocalIconSize.current,
    tint: Color = Color.Unspecified,
    contentDescription: String? = null,
) {
    val c = if (tint.isSpecified) tint else LocalContentColor.current
    Image(icon, contentDescription, modifier.size(size), colorFilter = ColorFilter.tint(c))
}

/** Sets the default text style and content color for [content]. */
@Composable
fun ProvideContent(color: Color = Color.Unspecified, style: TextStyle? = null, content: @Composable () -> Unit) {
    val c = if (color.isSpecified) color else LocalContentColor.current
    CompositionLocalProvider(
        LocalContentColor provides c,
        LocalTextStyle provides LocalTextStyle.current.merge(style),
        content = content,
    )
}

/**
 * A filled shape that content sits on. Content below takes [contentColor],
 * and controls inside it read [color] as the surface they stand on.
 */
@Composable
fun Surface(
    modifier: Modifier = Modifier,
    color: Color,
    shape: Shape = notprism.theme.Shapes.xs.copy(topStart = 0.dp, topEnd = 0.dp, bottomEnd = 0.dp, bottomStart = 0.dp),
    contentColor: Color = Color.Unspecified,
    shadowElevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    var m = modifier
    if (shadowElevation > 0.dp) m = m.shadow(shadowElevation, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
    Box(m.clip(shape).background(color, shape), propagateMinConstraints = true) {
        CompositionLocalProvider(LocalSurfaceColor provides color) {
            ProvideContent(contentColor, content = content)
        }
    }
}

/** How a pressable thing answers a press. */
enum class PressStyle {
    /** A darkening wash over it, as list rows do. */
    Highlight,

    /** A slight shrink, as buttons do. */
    Shrink,

    /** Both. */
    Both,
}

/**
 * Makes this clickable with the library's press feedback instead of a ripple:
 * a darkening wash, a slight shrink, or both, as [style] says.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.pressable(
    onClick: (() -> Unit)?,
    style: PressStyle = PressStyle.Highlight,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onLongClick: (() -> Unit)? = null,
    shape: Shape = RectangleShape,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // Quick to darken, slower to clear, so even a tap shows.
    val highlight by animateFloatAsState(if (pressed) 1f else 0f, if (pressed) tween(60) else tween(260), label = "press")
    val scale by animateFloatAsState(
        if (pressed && style != PressStyle.Highlight) 0.95f else 1f,
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "scale",
    )
    val ink = LocalContentColor.current
    var m: Modifier = Modifier
    if (style != PressStyle.Highlight) m = m.graphicsLayer { scaleX = scale; scaleY = scale }
    if (onClick != null || onLongClick != null) {
        m = m.combinedClickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = role,
            onLongClick = onLongClick,
            onClick = onClick ?: {},
        )
    }
    if (style != PressStyle.Shrink) m = m.drawWithContent {
        drawContent()
        if (highlight > 0f) {
            val wash = ink.copy(alpha = 0.08f * highlight)
            if (shape === RectangleShape) drawRect(wash)
            else drawOutline(shape.createOutline(size, layoutDirection, this), wash)
        }
    }
    m
}
