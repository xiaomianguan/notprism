package notprism.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * A rectangle with continuous ("squircle") corners: each corner eases out of
 * its straight edges along a curve before meeting a shorter circular arc,
 * instead of joining a quarter circle abruptly. [smoothing] runs from 0 (plain
 * rounded corners) to 1; around 0.6 gives the soft corners of iOS.
 *
 * A radius larger than the box allows becomes a stadium.
 */
@Immutable
data class SmoothShape(
    val topStart: Dp,
    val topEnd: Dp = topStart,
    val bottomEnd: Dp = topStart,
    val bottomStart: Dp = topStart,
    val smoothing: Float = 0.6f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val rtl = layoutDirection == LayoutDirection.Rtl
        val px = with(density) {
            floatArrayOf(topStart.toPx(), topEnd.toPx(), bottomEnd.toPx(), bottomStart.toPx())
        }
        // Clockwise from the top left: top-left, top-right, bottom-right, bottom-left.
        val r = if (rtl) floatArrayOf(px[1], px[0], px[3], px[2]) else floatArrayOf(px[0], px[1], px[2], px[3])
        return Outline.Generic(smoothRectPath(Rect(Offset.Zero, size), r, smoothing))
    }
}

/** A path around [rect] with smooth corners [radii] (top-left, top-right, bottom-right, bottom-left), in px. */
fun smoothRectPath(rect: Rect, radii: FloatArray, smoothing: Float = 0.6f): Path {
    val path = Path()
    val w = rect.width
    val h = rect.height
    val half = min(w, h) / 2
    val l = rect.left
    val t = rect.top
    // Each corner, walked clockwise: a point u along the edge coming in and v
    // inward from it, and the same for the edge going out.
    val corners = listOf<Pair<(Float, Float) -> Offset, (Float, Float) -> Offset>>(
        { u: Float, v: Float -> Offset(l + v, t + u) } to { u: Float, v: Float -> Offset(l + u, t + v) }, // top left
        { u: Float, v: Float -> Offset(l + w - u, t + v) } to { u: Float, v: Float -> Offset(l + w - v, t + u) }, // top right
        { u: Float, v: Float -> Offset(l + w - v, t + h - u) } to { u: Float, v: Float -> Offset(l + w - u, t + h - v) }, // bottom right
        { u: Float, v: Float -> Offset(l + u, t + h - v) } to { u: Float, v: Float -> Offset(l + v, t + h - u) }, // bottom left
    )
    // The top-left corner's incoming edge is the left edge going up, so the
    // walk starts on the left edge.
    var started = false
    for (i in 0 until 4) {
        val (into, outOf) = corners[i]
        val g = CornerGeometry.of(radii[i], smoothing, half)
        val start = into(g.extent, 0f)
        if (!started) { path.moveTo(start.x, start.y); started = true } else path.lineTo(start.x, start.y)
        if (g.radius <= 0f) {
            val c = into(0f, 0f)
            path.lineTo(c.x, c.y)
            continue
        }
        val p1 = into(g.extent - g.a, 0f)
        val p2 = into(g.extent - g.a - g.b, 0f)
        val p3 = into(g.extent - g.a - g.b - g.c, g.d)
        path.cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
        // The circular middle of the corner.
        val center = into(g.radius, g.radius)
        val end = outOf(g.extent - g.a - g.b - g.c, g.d)
        val startAngle = atan2(p3.y - center.y, p3.x - center.x)
        val endAngle = atan2(end.y - center.y, end.x - center.x)
        var sweep = endAngle - startAngle
        while (sweep < 0) sweep += (2 * PI).toFloat()
        if (sweep > 1e-4f) {
            path.arcTo(
                Rect(center, g.radius),
                Math.toDegrees(startAngle.toDouble()).toFloat(),
                Math.toDegrees(sweep.toDouble()).toFloat(),
                false,
            )
        }
        val q1 = outOf(g.extent - g.a - g.b, 0f)
        val q2 = outOf(g.extent - g.a, 0f)
        val q3 = outOf(g.extent, 0f)
        path.cubicTo(q1.x, q1.y, q2.x, q2.y, q3.x, q3.y)
    }
    path.close()
    return path
}

/** The lengths one smooth corner is drawn from, after the published squircle construction. */
private class CornerGeometry(
    val radius: Float,
    /** How far along each edge the corner starts. */
    val extent: Float,
    val a: Float,
    val b: Float,
    val c: Float,
    val d: Float,
) {
    companion object {
        fun of(radiusIn: Float, smoothingIn: Float, limit: Float): CornerGeometry {
            var radius = min(radiusIn, limit).coerceAtLeast(0f)
            var smoothing = smoothingIn.coerceIn(0f, 1f)
            // Smoothing lengthens the corner; give it up before the corner outgrows the side.
            if ((1 + smoothing) * radius > limit) smoothing = (limit / radius - 1).coerceIn(0f, smoothing)
            if (radius <= 0f) return CornerGeometry(0f, 0f, 0f, 0f, 0f, 0f)
            val extent = (1 + smoothing) * radius
            val arcDegrees = 90 * (1 - smoothing)
            val arcChord = sin(rad(arcDegrees / 2)) * radius * sqrt(2f)
            val alpha = (90 - arcDegrees) / 2
            val p3p4 = radius * tan(rad(alpha / 2))
            val beta = 45 * smoothing
            val c = p3p4 * cos(rad(beta))
            val d = c * tan(rad(beta))
            val b = (extent - arcChord - c - d) / 3
            val a = 2 * b
            return CornerGeometry(radius, extent, a, b, c, d)
        }

        private fun rad(deg: Float) = (deg * PI / 180).toFloat()
    }
}

/** Corner sizes, smallest to largest. */
object Corners {
    val xs = 4.dp
    val sm = 8.dp
    val md = 14.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 28.dp
    /** A grouped list's corners. */
    val group = 26.dp
    /** An alert's corners. */
    val dialog = 34.dp

    /** The largest corner that suits a box whose short side is [side]. */
    fun fit(side: Dp): Dp = listOf(xxl, xl, lg, md, sm, xs).firstOrNull { it <= side / 3 } ?: 0.dp
}

/** The shapes components use. */
object Shapes {
    val xs = SmoothShape(Corners.xs)
    val sm = SmoothShape(Corners.sm)
    val md = SmoothShape(Corners.md)
    val lg = SmoothShape(Corners.lg)
    val xl = SmoothShape(Corners.xl)
    val xxl = SmoothShape(Corners.xxl)
    val group = SmoothShape(Corners.group)
    val dialog = SmoothShape(Corners.dialog)
    /** Fully rounded ends. */
    val pill = SmoothShape(1000.dp, smoothing = 0f)
    val circle = CircleShape
}
