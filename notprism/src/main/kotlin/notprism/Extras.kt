package notprism

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import notprism.icons.MingCute
import notprism.theme.NpTheme
import notprism.theme.Shapes
import notprism.theme.emphasized
import kotlin.math.roundToInt

// --- Tooltips ----------------------------------------------------------------

/** Shows [text] in a small bubble above this on a long press. */
fun Modifier.tooltip(text: String): Modifier = composed {
    val o = overlays
    var bounds by remember { mutableStateOf(Rect.Zero) }
    this
        .onGloballyPositioned { bounds = it.boundsInRoot() }
        .pointerInput(text) {
            // Watched in the first pass, so it sees the press even when the thing it labels handles it.
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                val lifted = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        val ch = e.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                    }
                }
                if (lifted == null) o.tooltip(text, bounds)
            }
        }
}

/** Shows [text] in a bubble by [anchor] (root coordinates) for a moment. */
fun Overlays.tooltip(text: String, anchor: Rect) = show {
    val c = NpTheme.colors
    val shown = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            shown.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 600f))
            delay(1500)
            dismiss()
        } else {
            shown.animateTo(0f, tween(120))
            remove()
        }
    }
    val density = LocalDensity.current
    Layout(
        content = {
            Surface(
                Modifier.graphicsLayer {
                    val s = 0.8f + 0.2f * shown.value
                    scaleX = s; scaleY = s; alpha = shown.value.coerceIn(0f, 1f)
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                },
                color = c.text.copy(alpha = 0.88f),
                shape = Shapes.pill,
                contentColor = c.background,
            ) {
                Text(text, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = NpTheme.type.footnote.emphasized, maxLines = 2)
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) { m, cons ->
        val p = m.first().measure(Constraints(maxWidth = (cons.maxWidth * 0.8f).toInt()))
        val gap = with(density) { 8.dp.roundToPx() }
        val margin = with(density) { 12.dp.roundToPx() }
        val x = (anchor.center.x - p.width / 2).roundToInt().coerceIn(margin, cons.maxWidth - p.width - margin)
        var y = (anchor.top - gap - p.height).roundToInt()
        if (y < margin) y = (anchor.bottom + gap).roundToInt()
        layout(cons.maxWidth, cons.maxHeight) { p.place(x, y) }
    }
}

// --- Collapsible sections ----------------------------------------------------

/**
 * A titled [ListGroup] whose header folds it open and shut, its chevron
 * turning as it does.
 */
@Composable
fun CollapsibleSection(
    title: String,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = true,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    content: ListScope.() -> Unit,
) {
    var own by remember { mutableStateOf(initiallyExpanded) }
    val open = expanded ?: own
    val turn by animateFloatAsState(if (open) 90f else 0f, spring(dampingRatio = 0.8f, stiffness = 500f), label = "chevron")
    val c = NpTheme.colors
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .pressable({ val next = !open; own = next; onExpandedChange?.invoke(next) }, PressStyle.Highlight)
                .padding(start = 21.dp, end = 20.dp, top = 20.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, Modifier.weight(1f), style = NpTheme.type.headline, color = c.textVariant)
            Icon(MingCute.Regular.Right, Modifier.rotate(turn), size = 18.dp, tint = c.textVariant)
        }
        AnimatedVisibility(open, enter = expandVertically(spring(dampingRatio = 0.9f, stiffness = 400f)) + fadeIn(), exit = shrinkVertically(spring(dampingRatio = 1f, stiffness = 500f)) + fadeOut()) {
            ListGroup(content = content)
        }
    }
}

// --- Reorderable lists -------------------------------------------------------

/**
 * A [ListGroup] whose rows are dragged into a new order by their handles,
 * or anywhere on the row after a long press. The dragged row lifts above
 * the others, which make way for it; [onMove] is called when it is dropped.
 */
@Composable
fun <T> ReorderableGroup(
    items: List<T>,
    key: (T) -> Any,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    row: @Composable (item: T, handle: Modifier) -> Unit,
) {
    val move by rememberUpdatedState(onMove)
    val current by rememberUpdatedState(items)
    var dragging by remember { mutableStateOf<Any?>(null) }
    var dragFrom by remember { mutableIntStateOf(-1) }
    var offset by remember { mutableFloatStateOf(0f) }
    var rowHeight by remember { mutableFloatStateOf(1f) }
    fun targetOf(from: Int) = if (from < 0) -1 else (from + (offset / rowHeight).roundToInt()).coerceIn(0, current.lastIndex)
    val target = targetOf(dragFrom)
    val scope = rememberCoroutineScope()
    val settle = remember { Animatable(0f) }

    fun end() {
        val from = dragFrom
        val to = targetOf(from)
        dragging = null
        dragFrom = -1
        offset = 0f
        if (from >= 0 && to != from) move(from, to)
    }

    Surface(modifier.fillMaxWidth(), color = NpTheme.raised, shape = Shapes.group) {
        Column {
            items.forEachIndexed { i, item ->
                val k = key(item)
                key(k) {
                    val isDragged = dragging == k
                    // Rows between the dragged row's place and where it hovers move a row's height out of its way.
                    val shift = when {
                        dragFrom < 0 || isDragged -> 0f
                        i in (dragFrom + 1)..target -> -rowHeight
                        i in target until dragFrom -> rowHeight
                        else -> 0f
                    }
                    val shown by animateFloatAsState(shift, spring(dampingRatio = 0.9f, stiffness = 600f), label = "shift")
                    val lift by animateFloatAsState(if (isDragged) 1f else 0f, tween(150), label = "lift")
                    val handle = Modifier.pointerInput(k) {
                        detectVerticalDragGestures(
                            onDragStart = { dragging = k; dragFrom = current.indexOfFirst { key(it) == k }; offset = 0f },
                            onDragEnd = { end() },
                            onDragCancel = { end() },
                        ) { ch, dy -> ch.consume(); offset += dy }
                    }
                    Box(
                        Modifier
                            .onSizeChanged { rowHeight = it.height.toFloat().coerceAtLeast(1f) }
                            .graphicsLayer {
                                translationY = if (isDragged) offset else shown
                                scaleX = 1f + 0.02f * lift
                                scaleY = 1f + 0.02f * lift
                                shadowElevation = 12.dp.toPx() * lift
                                shape = Shapes.lg
                                clip = lift > 0f
                            }
                            .background(if (lift > 0f) NpTheme.raised else Color.Transparent)
                            .pointerInput(k) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { dragging = k; dragFrom = current.indexOfFirst { key(it) == k }; offset = 0f },
                                    onDragEnd = { end() },
                                    onDragCancel = { end() },
                                ) { ch, d -> ch.consume(); offset += d.y }
                            },
                    ) {
                        CompositionLocalProvider(LocalRowIsLast provides (i == items.lastIndex || isDragged)) { row(item, handle) }
                    }
                }
            }
        }
    }
}

/** The grip a [ReorderableGroup] row is dragged by; pass it the row's handle modifier. */
@Composable
fun DragHandle(handle: Modifier) {
    Box(handle.size(36.dp), contentAlignment = Alignment.Center) {
        Icon(MingCute.Regular.Menu, size = 20.dp, tint = NpTheme.colors.textTertiary)
    }
}

// --- Charts ------------------------------------------------------------------

/**
 * A line through [values], smoothed between points, over a fade of its
 * [color]. Faint guides mark the quarters of the range.
 */
@Composable
fun LineChart(values: List<Float>, modifier: Modifier = Modifier, color: Color = NpTheme.colors.accent, height: Dp = 140.dp) {
    val c = NpTheme.colors
    val shown = remember(values) { Animatable(0f) }
    LaunchedEffect(values) { shown.animateTo(1f, tween(700)) }
    Canvas(modifier.fillMaxWidth().height(height)) {
        if (values.size < 2) return@Canvas
        val min = values.min()
        val max = values.max()
        val span = (max - min).takeIf { it > 0f } ?: 1f
        val pad = 6.dp.toPx()
        for (i in 0..4) {
            val y = pad + (size.height - pad * 2) * i / 4
            drawLine(c.separator, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        val pts = values.mapIndexed { i, v ->
            Offset(size.width * i / (values.size - 1), pad + (size.height - pad * 2) * (1 - (v - min) / span))
        }
        val line = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) {
                val a = pts[i - 1]
                val b = pts[i]
                val mx = (a.x + b.x) / 2
                cubicTo(mx, a.y, mx, b.y, b.x, b.y)
            }
        }
        val reveal = size.width * shown.value
        clipRect(right = reveal) {
            val area = Path().apply {
                addPath(line)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0f))))
            drawPath(line, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        val last = pts.last()
        if (shown.value >= 1f) {
            drawCircle(c.surface, 6.dp.toPx(), last)
            drawCircle(color, 4.dp.toPx(), last)
        }
    }
}

/** One part of a [ProportionBar]. */
class Proportion(val label: String, val value: Float, val color: Color)

/** A pill split in proportion to its [parts], with a legend below. */
@Composable
fun ProportionBar(parts: List<Proportion>, modifier: Modifier = Modifier, height: Dp = 14.dp) {
    val c = NpTheme.colors
    val total = parts.sumOf { it.value.toDouble() }.toFloat().takeIf { it > 0f } ?: 1f
    val shown = remember(parts) { Animatable(0f) }
    LaunchedEffect(parts) { shown.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 200f)) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val gap = 3.dp.toPx()
            val r = CornerRadius(size.height / 2)
            drawRoundRect(c.surfaceSunken, cornerRadius = r)
            var x = 0f
            val usable = (size.width - gap * (parts.size - 1)) * shown.value
            for (p in parts) {
                val w = usable * p.value / total
                if (w > 0f) drawRoundRect(p.color, Offset(x, 0f), Size(w, size.height), CornerRadius(minOf(r.x, w / 2)))
                x += w + gap * shown.value
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            for (p in parts) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(8.dp).background(p.color, Shapes.circle))
                    Text(p.label, style = NpTheme.type.footnote, color = c.textSecondary)
                    Text("${(p.value / total * 100).roundToInt()}%", style = NpTheme.type.footnote.emphasized)
                }
            }
        }
    }
}
