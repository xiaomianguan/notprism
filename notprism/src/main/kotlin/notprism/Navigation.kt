package notprism

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.input.pointer.pointerInput
import android.os.Build
import android.view.RoundedCorner
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import notprism.theme.NpTheme
import notprism.theme.smoothRectPath
import kotlin.math.abs
import kotlin.math.min

/** Going back: quick to start, easing out over most of the way. */
private val PopEasing = CubicBezierEasing(0f, 0f, 0.2f, 1f)

private val pushSpring = spring<Float>(dampingRatio = 1f, stiffness = 320f)

/** How far the page below moves back while one is pushed over it, as a share of the width. */
private const val BELOW_SHIFT = 0.3f

/**
 * A stack of pages. [push] slides a page in over the current one; [pop],
 * the system back button or the back gesture slides it away again.
 */
@Stable
class Navigator internal constructor(home: @Composable () -> Unit) {
    internal class Entry(
        val key: Int,
        val content: @Composable () -> Unit,
        shown: Boolean,
        /** For a page that zooms out of a tile: the tile's bounds in the window, and its corner radius in px. */
        val origin: Rect? = null,
        val originCorner: Float = 0f,
    ) {
        /** 1 at rest, 0 off screen to the side. */
        val progress = Animatable(if (shown) 1f else 0f)
        var leaving by mutableStateOf(false)
    }

    internal lateinit var scope: CoroutineScope
    private var nextKey = 1
    internal val entries = mutableStateListOf(Entry(0, home, shown = true))

    /** Whether there is a page to go back to. */
    val canPop: Boolean get() = entries.count { !it.leaving } > 1

    /** The number of pages on the stack. */
    val depth: Int get() = entries.size

    /** Slides [content] in as a new page. */
    fun push(content: @Composable () -> Unit) = push(null, 0f, content)

    /**
     * Opens [content] by growing it out of [origin] (window bounds, px), a tile
     * with corners of [originCorner] px; going back shrinks it into the tile.
     */
    fun push(origin: Rect?, originCorner: Float, content: @Composable () -> Unit) {
        val e = Entry(nextKey++, content, shown = false, origin = origin, originCorner = originCorner)
        entries += e
        scope.launch { e.progress.animateTo(1f, pushSpring) }
    }

    /** Slides the top page away. */
    fun pop() {
        val e = entries.lastOrNull { !it.leaving } ?: return
        if (entries.first() === e) return
        e.leaving = true
        scope.launch {
            // A long, gently slowing slide, shortened by however far a back
            // gesture already took the page.
            val left = e.progress.value
            e.progress.animateTo(0f, tween((450 * left).toInt().coerceAtLeast(180), easing = PopEasing))
            entries.remove(e)
        }
    }

    /** Pops back to the first page. */
    fun popToRoot() {
        while (canPop) pop()
    }
}

/** The navigator of the app; see [NpApp]. */
val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No NpApp above") }

/** The navigator of the app. */
val navigator: Navigator
    @Composable get() = LocalNavigator.current

/** The display's corner radius in px where the platform reports it, else [fallback]. */
@Composable
private fun displayCorner(fallback: Float): Float {
    if (Build.VERSION.SDK_INT < 31) return fallback
    val insets = LocalView.current.rootWindowInsets ?: return fallback
    return insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() ?: fallback
}

@Composable
internal fun NavigatorHost(nav: Navigator, modifier: Modifier = Modifier) {
    nav.scope = rememberCoroutineScope()
    val holder = rememberSaveableStateHolder()
    val c = NpTheme.colors
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val corner = displayCorner(with(density) { 28f * this.density })
    val scope = nav.scope

    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val entries = nav.entries
        val top = entries.last()
        val topP = top.progress.value
        // The page below stays composed, so going back can start moving at
        // once instead of first rebuilding it, but it is only drawn while the
        // top one is off its place.
        val shown = if (entries.size > 1) entries.takeLast(2) else listOf(top)
        for (e in shown) {
            val isTop = e === top
            val p = e.progress.value
            val hidden = !isTop && topP >= 1f && !top.leaving
            androidx.compose.runtime.key(e.key) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val zoomed = (if (isTop) e.origin else top.origin) != null
                            val dx = when {
                                zoomed -> 0f
                                isTop -> (1 - p) * width
                                else -> -BELOW_SHIFT * width * topP
                            }
                            translationX = if (rtl) -dx else dx
                            alpha = if (hidden) 0f else 1f
                        }
                        // A page takes every touch that lands on it, so none
                        // reach the one below.
                        .pointerInput(Unit) {}
                        .drawWithContent {
                            val origin = e.origin
                            if (isTop && p < 1f && origin != null) {
                                // The page grows out of its tile: clipped to bounds between the two,
                                // drawn at the scale that fills them across, fading in as it leaves the tile.
                                val q = p.coerceIn(0f, 1.2f)
                                val l = origin.left + (0f - origin.left) * q
                                val t = origin.top + (0f - origin.top) * q
                                val r = origin.right + (size.width - origin.right) * q
                                val b = origin.bottom + (size.height - origin.bottom) * q
                                val radius = e.originCorner + (corner - e.originCorner) * q.coerceIn(0f, 1f)
                                val scale = (r - l) / size.width
                                clipPath(smoothRectPath(Rect(l, t, r, b), floatArrayOf(radius, radius, radius, radius))) {
                                    drawRect(c.background, Offset(l, t), Size(r - l, b - t))
                                    withTransform({
                                        translate(l, t)
                                        scale(scale, scale, Offset.Zero)
                                    }) {
                                        // The content fades in over the first part of the way.
                                        val a = (p * 2.5f).coerceIn(0f, 1f)
                                        drawContext.canvas.saveLayer(Rect(Offset.Zero, size), androidx.compose.ui.graphics.Paint().apply { alpha = a })
                                        this@drawWithContent.drawContent()
                                        drawContext.canvas.restore()
                                    }
                                }
                            } else if (isTop && p < 1f) {
                                // The page's corners round as it leaves its place and square as it returns.
                                val away = (1 - p) * size.width
                                val r = corner * min(1f, away / (corner * 2))
                                val edge = if (rtl) size.width else 0f
                                if (!c.isDark) {
                                    val w = 24f * density.density
                                    drawRect(
                                        Brush.horizontalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.10f)),
                                            startX = if (rtl) edge + w else edge - w, endX = edge,
                                        ),
                                        Offset(if (rtl) edge else edge - w, 0f), Size(w, size.height),
                                    )
                                }
                                if (r > 0.5f) {
                                    clipPath(smoothRectPath(Rect(Offset.Zero, size), floatArrayOf(r, r, r, r))) { this@drawWithContent.drawContent() }
                                } else drawContent()
                            } else {
                                drawContent()
                                if (!isTop) drawRect(Color.Black.copy(alpha = (if (c.isDark) 0.35f else 0.12f) * topP))
                            }
                        },
                ) {
                    Surface(Modifier.fillMaxSize(), color = c.background) {
                        holder.SaveableStateProvider(e.key) {
                            CompositionLocalProvider(LocalPageIndex provides nav.entries.indexOf(e)) { e.content() }
                        }
                    }
                }
            }
        }
    }

    // The back gesture drags the top page; letting go past the threshold pops it.
    PredictiveBackHandler(enabled = nav.canPop) { events ->
        val e = nav.entries.lastOrNull { !it.leaving } ?: return@PredictiveBackHandler
        try {
            events.collect { ev -> e.progress.snapTo(1f - ev.progress * 0.9f) }
            nav.pop()
        } catch (ex: CancellationException) {
            scope.launch { e.progress.animateTo(1f, pushSpring) }
            throw ex
        }
    }
}

/** Whether [a] and [b] are within half a pixel. */
internal fun near(a: Float, b: Float) = abs(a - b) < 0.5f
