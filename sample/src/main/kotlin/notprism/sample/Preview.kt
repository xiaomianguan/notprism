package notprism.sample

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import notprism.theme.Glass
import notprism.theme.NpColors
import notprism.theme.Shapes

/** How many destinations a [PhonePreview]'s bar has. */
const val PREVIEW_TABS = 4

/**
 * A sketch of an app in [colors]: a page of cards and rows over a floating or
 * docked bar. While [previous] is set, the sketch is [progress] of the way
 * through switching to [page] from it, by [motion]. Tapping the bar calls
 * [onSelect] with the destination tapped.
 */
@Composable
fun PhonePreview(
    colors: NpColors,
    bar: BarStyle,
    modifier: Modifier = Modifier,
    glass: Glass = Glass.Off,
    page: Int = 0,
    previous: Int? = null,
    progress: Float = 1f,
    motion: TabMotion = TabMotion.Slide,
    onSelect: ((Int) -> Unit)? = null,
) {
    var m = modifier.fillMaxSize()
    if (onSelect != null) {
        m = m.pointerInput(bar) {
            detectTapGestures { p ->
                val g = Geometry(size.width.toFloat(), size.height.toFloat(), bar)
                if (p.y >= g.barTop && p.y <= g.barTop + g.barHeight) {
                    onSelect(((p.x - g.barLeft) / g.barWidth * PREVIEW_TABS).toInt().coerceIn(0, PREVIEW_TABS - 1))
                }
            }
        }
    }
    Canvas(m) { drawPreview(colors, bar, glass, page, previous, progress, motion) }
}

/** The foot of a [PhonePreview], small enough to lead a list row. */
@Composable
fun PreviewThumb(content: @Composable () -> Unit) {
    val w = 44.dp
    val c = notprism.theme.NpTheme.colors
    Box(Modifier.size(w, 30.dp).clip(Shapes.sm).border(0.5.dp, c.outline.copy(alpha = 0.6f), Shapes.sm)) {
        // The whole sketch, its foot lined up with the thumb's.
        Box(
            Modifier.layout { m, cons ->
                // Drawn larger than the thumb and cropped to its middle, so the bar reads.
                val wide = 64.dp.roundToPx()
                val full = (64.dp * 1.9f).roundToPx()
                val p = m.measure(androidx.compose.ui.unit.Constraints.fixed(wide, full))
                layout(cons.maxWidth, cons.maxHeight) { p.place((cons.maxWidth - wide) / 2, cons.maxHeight - full) }
            },
        ) { content() }
    }
}

private class Geometry(val w: Float, val h: Float, bar: BarStyle) {
    /** One unit is a sixteenth of the width. */
    val u = w / 16
    val floating = bar == BarStyle.Floating
    val barHeight = if (floating) u * 2.6f else u * 3f
    val barLeft = if (floating) u * 1.4f else 0f
    val barWidth = w - barLeft * 2
    val barTop = if (floating) h - u * 1.2f - barHeight else h - barHeight
    val pageBottom = if (floating) h else barTop
}

private fun DrawScope.drawPreview(
    c: NpColors, bar: BarStyle, glass: Glass, page: Int, previous: Int?, progress: Float, motion: TabMotion,
) {
    val g = Geometry(size.width, size.height, bar)
    drawRect(c.background)
    clipRect(0f, 0f, size.width, g.pageBottom) {
        if (previous == null) drawPage(c, g, page, 0f, 1f)
        else if (motion == TabMotion.Fade) {
            drawPage(c, g, previous, 0f, 1 - progress)
            drawPage(c, g, page, 0f, progress)
        } else {
            val dir = if (page > previous) 1 else -1
            drawPage(c, g, previous, -dir * size.width * progress, 1f)
            drawPage(c, g, page, dir * size.width * (1 - progress), 1f)
        }
    }
    drawBar(c, g, glass, page)
}

private fun DrawScope.drawBar(c: NpColors, g: Geometry, glass: Glass, page: Int) {
    val u = g.u
    val top = g.barTop
    val r = CornerRadius(g.barHeight / 2)
    if (g.floating) {
        // A soft shadow, then the pill.
        drawRoundRect(Color.Black.copy(alpha = 0.10f), Offset(g.barLeft, top + u * 0.25f), Size(g.barWidth, g.barHeight), r)
        val fill = if (c.isDark) c.surfaceRaised else c.surfaceFloating
        drawRoundRect(if (glass == Glass.Off) fill else fill.copy(alpha = 0.72f), Offset(g.barLeft, top), Size(g.barWidth, g.barHeight), r)
        if (glass == Glass.Ultra) {
            drawRoundRect(Color.White.copy(alpha = if (c.isDark) 0.3f else 0.85f), Offset(g.barLeft, top), Size(g.barWidth, g.barHeight), r, style = Stroke(u * 0.1f))
        }
    } else {
        drawRect(c.surfaceFloating, Offset(0f, top), Size(g.w, g.barHeight))
        drawRect(c.separator, Offset(0f, top), Size(g.w, u * 0.05f))
    }
    val cell = g.barWidth / PREVIEW_TABS
    for (i in 0 until PREVIEW_TABS) {
        val cx = g.barLeft + cell * (i + 0.5f)
        val cy = top + g.barHeight / 2
        val on = i == page
        if (on) {
            val iw = if (g.floating) cell - u * 0.5f else u * 2.4f
            val ih = if (g.floating) g.barHeight - u * 0.5f else u * 1.3f
            val icy = if (g.floating) cy else cy - u * 0.35f
            drawRoundRect(
                if (g.floating) c.surfaceSunken.copy(alpha = 0.7f) else c.accentSoft,
                Offset(cx - iw / 2, icy - ih / 2), Size(iw, ih), CornerRadius(ih / 2),
            )
        }
        val ink = if (on) c.accent else c.textTertiary
        drawRoundRect(ink, Offset(cx - u * 0.45f, cy - u * 0.75f), Size(u * 0.9f, u * 0.9f), CornerRadius(u * 0.25f))
        drawRoundRect(ink, Offset(cx - u * 0.7f, cy + u * 0.4f), Size(u * 1.4f, u * 0.28f), CornerRadius(u * 0.14f))
    }
}

/** One page of the sketch, [dx] to the side and drawn at [alpha]. */
private fun DrawScope.drawPage(c: NpColors, g: Geometry, page: Int, dx: Float, alpha: Float) {
    if (alpha <= 0f) return
    val u = g.u
    fun a(col: Color) = col.copy(alpha = col.alpha * alpha)
    fun box(x: Float, y: Float, w: Float, h: Float, col: Color, r: Float = u * 1.2f) =
        drawRoundRect(a(col), Offset(dx + x * u, y * u), Size(w * u, h * u), CornerRadius(r))
    fun line(x: Float, y: Float, w: Float, col: Color = c.textTertiary, h: Float = 0.5f) = box(x, y, w, h, col, u * h / 2)
    fun dot(x: Float, y: Float, r: Float, col: Color) = drawCircle(a(col), r * u, Offset(dx + x * u, y * u))

    val card = c.surface
    // A title, the same on every page.
    line(1.4f, 2.2f, 5.5f, c.text, 0.9f)
    when (page % PREVIEW_TABS) {
        0 -> {
            // A hero card with a button, three tiles, a short list.
            box(1.2f, 4f, 13.6f, 5.6f, card)
            dot(3.2f, 6.8f, 1.1f, c.accent)
            line(5f, 5.8f, 6f, c.text, 0.6f)
            line(5f, 7.1f, 4f)
            box(10.6f, 7.6f, 3.2f, 1.2f, c.accent, u * 0.6f)
            for (i in 0 until 3) {
                box(1.2f + i * 4.65f, 10.4f, 4.3f, 4.3f, card)
                dot(2.6f + i * 4.65f, 11.9f, 0.6f, if (i == 1) c.accent else c.surfaceSunken)
                line(2f + i * 4.65f, 13.3f, 2.6f)
            }
            box(1.2f, 15.5f, 13.6f, 15f, card)
            for (i in 0 until 6) {
                dot(2.7f, 16.9f + i * 2.4f + 0.25f, 0.55f, if (i == 1) c.accent else c.surfaceSunken)
                line(3.9f, 16.9f + i * 2.4f, 4.5f + (i % 3) * 1.5f, c.text, 0.55f)
                if (i < 5) box(3.9f, 18.1f + i * 2.4f, 9.7f, 0.06f, c.separator, 0f)
            }
        }
        1 -> {
            // A search field over a long list.
            box(1.2f, 4f, 13.6f, 1.8f, c.surfaceSunken, u * 0.9f)
            box(1.2f, 6.8f, 13.6f, 25f, card)
            for (i in 0 until 11) {
                val y = 8.1f + i * 2.25f
                dot(2.6f, y, 0.6f, if (i == 2) c.accent else c.surfaceSunken)
                line(3.8f, y - 0.3f, 4f + (i * 3 % 5), c.text, 0.55f)
                line(12.6f, y - 0.25f, 1.2f)
            }
        }
        2 -> {
            // A grid of tiles, one picked out.
            for (row in 0 until 6) for (col in 0 until 2) {
                val x = 1.2f + col * 6.95f
                val y = 4f + row * 4.9f
                box(x, y, 6.65f, 4.5f, if (row == 0 && col == 1) c.accentSoft else card)
                dot(x + 1.3f, y + 1.3f, 0.55f, if (row == 0 && col == 1) c.accent else c.surfaceSunken)
                line(x + 0.8f, y + 3f, 3.6f)
            }
        }
        else -> {
            // Settings: a profile card and switch rows.
            box(1.2f, 4f, 13.6f, 3.4f, card)
            dot(3f, 5.7f, 1.1f, c.surfaceSunken)
            line(4.8f, 5.3f, 5f, c.text, 0.6f)
            box(1.2f, 8.4f, 13.6f, 9.4f, card)
            for (i in 0 until 4) {
                val y = 9.7f + i * 2.25f
                line(2.4f, y - 0.25f, 4.5f + (i % 2) * 2, c.text, 0.55f)
                val on = i % 3 == 0
                box(11.4f, y - 0.6f, 2.2f, 1.2f, if (on) c.accent else c.surfaceSunken, u * 0.6f)
                dot(if (on) 13f else 12f, y, 0.45f, Color.White)
            }
            box(1.2f, 18.8f, 13.6f, 12f, card)
            for (i in 0 until 5) {
                val y = 20.1f + i * 2.25f
                dot(2.7f, y, 0.55f, c.surfaceSunken)
                line(3.9f, y - 0.25f, 4f + (i % 3) * 1.5f, c.text, 0.55f)
                line(12.6f, y - 0.25f, 1.2f)
            }
        }
    }
}
