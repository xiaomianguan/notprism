package notprism

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import notprism.icons.MingCute
import notprism.theme.NpTheme
import notprism.theme.Shapes
import notprism.theme.emphasized
import kotlin.math.roundToInt

enum class ButtonKind {
    /** The accent fill: the one main action. */
    Filled,

    /** A quiet fill one step above the surface. */
    Tonal,

    /** Accent text in a thin outline. */
    Outlined,

    /** Text in the accent color, no fill. */
    Plain,

    /** A red fill, for an action that destroys. */
    Destructive,
}

enum class ButtonSize(val height: Dp, val padding: Dp) {
    Large(48.dp, 24.dp),
    Regular(40.dp, 20.dp),
    Small(32.dp, 14.dp),
}

/** A pill-shaped button with a label and an optional leading icon. */
@Composable
fun Button(
    text: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Filled,
    size: ButtonSize = ButtonSize.Regular,
    icon: ImageVector? = null,
) {
    val c = NpTheme.colors
    val enabled = onClick != null
    val (fill, ink) = if (!enabled) when (kind) {
        // Disabled, a button goes gray rather than fading its color.
        ButtonKind.Filled, ButtonKind.Destructive, ButtonKind.Tonal -> c.surfaceSunken to c.textTertiary
        else -> Color.Transparent to c.textTertiary
    } else when (kind) {
        ButtonKind.Filled -> c.accent to c.onAccent
        ButtonKind.Tonal -> NpTheme.raised to c.text
        ButtonKind.Outlined -> Color.Transparent to c.accent
        ButtonKind.Plain -> Color.Transparent to c.accent
        ButtonKind.Destructive -> c.danger to c.onDanger
    }
    val style = when (size) {
        ButtonSize.Small -> NpTheme.type.footnote.emphasized
        ButtonSize.Regular -> NpTheme.type.callout.emphasized
        ButtonSize.Large -> NpTheme.type.headline
    }
    Surface(
        modifier
            .then(if (kind == ButtonKind.Outlined) Modifier.border(1.dp, if (enabled) c.textTertiary else c.outline, Shapes.pill) else Modifier)
            .pressable(onClick, PressStyle.Both, enabled, shape = Shapes.pill),
        color = fill,
        shape = Shapes.pill,
        contentColor = ink,
    ) {
        Row(
            Modifier.height(size.height).padding(horizontal = size.padding),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, size = if (size == ButtonSize.Small) 16.dp else 20.dp)
            Text(text, style = style, maxLines = 1)
        }
    }
}

enum class IconButtonKind { Tonal, Filled, Plain }

/** A round icon button; tonal ones sit in bars and headers. */
@Composable
fun IconButton(
    icon: ImageVector,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    kind: IconButtonKind = IconButtonKind.Tonal,
    size: Dp = 44.dp,
    contentDescription: String? = null,
    tint: Color = Color.Unspecified,
) {
    val c = NpTheme.colors
    val (fill, ink) = when (kind) {
        IconButtonKind.Tonal -> NpTheme.raised to c.text
        IconButtonKind.Filled -> c.accent to c.onAccent
        IconButtonKind.Plain -> Color.Transparent to c.text
    }
    Surface(
        modifier.size(size).pressable(onClick, PressStyle.Both, onClick != null, shape = Shapes.circle),
        color = fill,
        shape = Shapes.circle,
        contentColor = if (tint == Color.Unspecified) ink else tint,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, size = if (size >= 40.dp) 24.dp else 20.dp, contentDescription = contentDescription)
        }
    }
}

/**
 * An on/off switch. Off, a small gray thumb rests on a pale track; on, the
 * thumb grows white on the accent. It swells while pressed.
 */
@Composable
fun Switch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val c = NpTheme.colors
    val enabled = onCheckedChange != null
    val onChange by rememberUpdatedState(onCheckedChange)
    var pressed by remember { mutableStateOf(false) }
    val position by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.75f, stiffness = 500f), label = "switch")
    val press by animateFloatAsState(if (pressed) 1f else 0f, tween(120), label = "press")
    val track by animateColorAsState(if (checked) c.accent else c.surfaceSunken, tween(200), label = "track")
    val thumb by animateColorAsState(if (checked) Color.White else c.textVariant.copy(alpha = 0.8f), tween(200), label = "thumb")
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(
        modifier
            .size(52.dp, 32.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .semantics { stateDescription = if (checked) "On" else "Off" }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onChange?.invoke(!checked) },
                )
            },
    ) {
        val h = size.height
        drawRoundRect(track, cornerRadius = CornerRadius(h / 2))
        // 16dp off, 24dp on, 28dp held.
        val d = (16.dp.toPx() + 8.dp.toPx() * position) + (28.dp.toPx() - (16.dp.toPx() + 8.dp.toPx() * position)) * press
        val pad = h / 2
        val p = if (rtl) 1 - position else position
        val cx = pad + (size.width - pad * 2) * p
        if (checked || position > 0f) drawCircle(Color.Black.copy(alpha = 0.12f * position), d / 2, Offset(cx, h / 2 + 1.dp.toPx()))
        drawCircle(thumb, d / 2, Offset(cx, h / 2))
    }
}

/** A round checkbox: an outlined ring, or the accent with a check when [checked]. */
@Composable
fun Checkbox(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    val c = NpTheme.colors
    val fill by animateColorAsState(if (checked) c.accent else Color.Transparent, tween(150), label = "fill")
    val scale by animateFloatAsState(if (checked) 1f else 0.4f, spring(dampingRatio = 0.5f, stiffness = 600f), label = "check")
    Box(
        modifier
            .size(size)
            .pressable(onCheckedChange?.let { { it(!checked) } }, PressStyle.Shrink, role = Role.Checkbox)
            .semantics { stateDescription = if (checked) "Checked" else "Not checked" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            drawCircle(fill)
            if (!checked) drawCircle(c.outline, style = Stroke(1.5.dp.toPx()), radius = this.size.minDimension / 2 - 0.75.dp.toPx())
        }
        if (checked) Icon(MingCute.Filled.Check, size = size * 0.7f * scale, tint = c.onAccent)
    }
}

/** The accent check that marks the chosen row of a list. */
@Composable
fun SelectionCheck(modifier: Modifier = Modifier) = Icon(MingCute.Regular.Check, modifier, size = 22.dp, tint = NpTheme.colors.accent)

/**
 * A slider: a thick track split by a narrow upright handle, with dots at
 * each step when [steps] is set, and the value shown above the handle while
 * it is dragged.
 */
@Composable
fun Slider(
    value: Float,
    onValueChange: ((Float) -> Unit)?,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    label: ((Float) -> String)? = null,
) {
    val c = NpTheme.colors
    val enabled = onValueChange != null
    val change by rememberUpdatedState(onValueChange)
    val finish by rememberUpdatedState(onValueChangeFinished)
    var dragging by remember { mutableStateOf(false) }
    val grow by animateFloatAsState(if (dragging) 1f else 0f, tween(150), label = "grow")
    var width by remember { mutableFloatStateOf(1f) }
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val span = range.endInclusive - range.start
    val fraction = if (span == 0f) 0f else ((value - range.start) / span).coerceIn(0f, 1f)
    val handleW = with(density) { 4.dp.toPx() }
    val gap = with(density) { 6.dp.toPx() }

    fun valueAt(x: Float): Float {
        var f = ((x - handleW / 2) / (width - handleW)).coerceIn(0f, 1f)
        if (rtl) f = 1 - f
        if (steps > 0) f = (f * steps).roundToInt().toFloat() / steps
        return range.start + f * span
    }

    Box(modifier.fillMaxWidth().height(44.dp)) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .alpha(if (enabled) 1f else 0.4f)
                .onSizeChanged { width = it.width.toFloat() }
                .pointerInput(enabled, steps) {
                    if (!enabled) return@pointerInput
                    detectTapGestures(
                        onPress = { dragging = true; tryAwaitRelease(); dragging = false },
                        onTap = { change?.invoke(valueAt(it.x)); finish?.invoke() },
                    )
                }
                .pointerInput(enabled, steps) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true; change?.invoke(valueAt(it.x)) },
                        onDragEnd = { dragging = false; finish?.invoke() },
                        onDragCancel = { dragging = false; finish?.invoke() },
                    ) { ch, _ -> ch.consume(); change?.invoke(valueAt(ch.position.x)) }
                },
        ) {
            val trackH = 16.dp.toPx()
            val top = (size.height - trackH) / 2
            val f = if (rtl) 1 - fraction else fraction
            val hx = handleW / 2 + (size.width - handleW) * f
            val r = CornerRadius(trackH / 2)
            val inner = CornerRadius(2.dp.toPx())
            val active = c.accent
            val rest = c.accent.copy(alpha = 0.25f).compositeOverSurface(c.surfaceSunken)
            // The filled part, then the rest, each stopping short of the handle.
            val leftEnd = hx - handleW / 2 - gap
            val rightStart = hx + handleW / 2 + gap
            val (startColor, endColor) = if (rtl) rest to active else active to rest
            if (leftEnd > 0) drawPathRound(Offset(0f, top), Size(leftEnd, trackH), r, inner, startColor, roundStart = true)
            if (rightStart < size.width) drawPathRound(Offset(rightStart, top), Size(size.width - rightStart, trackH), inner, r, endColor, roundStart = false)
            if (steps > 0) {
                for (i in 0..steps) {
                    val x = handleW / 2 + (size.width - handleW) * i / steps
                    if (kotlin.math.abs(x - hx) < gap + handleW) continue
                    val onActive = if (rtl) x > hx else x < hx
                    drawCircle(if (onActive) c.onAccent else c.textSecondary, 2.dp.toPx(), Offset(x.coerceIn(trackH / 2, size.width - trackH / 2), size.height / 2))
                }
            }
            val handleH = 40.dp.toPx() + 4.dp.toPx() * grow
            drawRoundRect(active, Offset(hx - handleW / 2, (size.height - handleH) / 2), Size(handleW, handleH), CornerRadius(handleW / 2))
        }
        if (label != null && grow > 0f) {
            val f = if (rtl) 1 - fraction else fraction
            val x = with(density) { ((handleW / 2 + (width - handleW) * f)).toDp() }
            Box(
                Modifier
                    .offset { IntOffset((x.toPx() - 28.dp.toPx()).roundToInt(), (-34).dp.roundToPx()) }
                    .alpha(grow)
                    .width(56.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(color = c.text, shape = Shapes.pill, contentColor = c.background) {
                    Text(label(value), Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = NpTheme.type.footnote.emphasized)
                }
            }
        }
    }
}

private fun Color.compositeOverSurface(bg: Color): Color {
    val a = alpha
    return Color(red * a + bg.red * (1 - a), green * a + bg.green * (1 - a), blue * a + bg.blue * (1 - a), 1f)
}

/** A rectangle with [start] corners on its leading side and [end] corners on its trailing side. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPathRound(
    topLeft: Offset, size: Size, start: CornerRadius, end: CornerRadius, color: Color, roundStart: Boolean,
) {
    val rr = androidx.compose.ui.geometry.RoundRect(
        left = topLeft.x, top = topLeft.y, right = topLeft.x + size.width, bottom = topLeft.y + size.height,
        topLeftCornerRadius = start, bottomLeftCornerRadius = start,
        topRightCornerRadius = end, bottomRightCornerRadius = end,
    )
    drawPath(androidx.compose.ui.graphics.Path().apply { addRoundRect(rr) }, color)
}

/**
 * A row of choices in a pill, the chosen one under a sliding accent thumb.
 * Each segment takes an equal share of the width.
 */
@Composable
fun <T> SegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
) {
    val c = NpTheme.colors
    val index = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val fill = NpTheme.raised
    Surface(modifier.fillMaxWidth().height(height), color = fill, shape = Shapes.pill) {
        BoxWithConstraints(Modifier.padding(4.dp)) {
            val segment = maxWidth / options.size
            val x by animateDpAsState(segment * index, spring(dampingRatio = 0.8f, stiffness = 500f), label = "thumb")
            Box(
                Modifier
                    .offset(x = x)
                    .width(segment)
                    .fillMaxHeight()
                    .background(c.accent, Shapes.pill),
            )
            Row(Modifier.fillMaxWidth().fillMaxHeight()) {
                options.forEachIndexed { i, (value, label) ->
                    val on = i == index
                    val ink by animateColorAsState(if (on) c.onAccent else c.text, tween(200), label = "ink")
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pressable({ onSelect(value) }, PressStyle.Shrink, role = Role.Tab),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = if (on) NpTheme.type.subheadline.emphasized else NpTheme.type.subheadline,
                            color = ink,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** A small rounded label, tonal or filled. */
@Composable
fun Chip(text: String, modifier: Modifier = Modifier, selected: Boolean = false, icon: ImageVector? = null, onClick: (() -> Unit)? = null) {
    val c = NpTheme.colors
    Surface(
        modifier.pressable(onClick, PressStyle.Shrink, onClick != null),
        color = if (selected) c.accent else NpTheme.raised,
        shape = Shapes.pill,
        contentColor = if (selected) c.onAccent else c.text,
    ) {
        Row(
            Modifier.heightIn(min = 32.dp).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, size = 16.dp)
            Text(text, style = NpTheme.type.footnote.emphasized, maxLines = 1)
        }
    }
}

/** A hairline between pieces of content. */
@Composable
fun Divider(modifier: Modifier = Modifier, color: Color = NpTheme.colors.separator) {
    Box(modifier.fillMaxWidth().height(0.5.dp).background(color))
}

/** An empty gap of [height]. */
@Composable
fun Gap(height: Dp) = Box(Modifier.height(height))
