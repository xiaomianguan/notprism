package notprism

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import notprism.theme.NpTheme

/** Whether this device can bend light through glass (API 33+), not just frost it. */
val glassRefracts: Boolean get() = Build.VERSION.SDK_INT >= 33

/**
 * What glass panes see through: the app's pages, recorded each frame by
 * [NpApp]. Panes inside the pages register here and are drawn by the host
 * over the recording, since a pane can't read a picture it is part of.
 */
@Stable
internal class Backdrop(val layer: GraphicsLayer) {
    internal class Pane(val content: GraphicsLayer, val glass: GraphicsLayer) {
        var position by androidx.compose.runtime.mutableStateOf(Offset.Zero)
        var size = Size.Zero
        var outline: Outline? = null
        var tint: Color = Color.Transparent
        var rim: Float = 0.6f
        var dark: Boolean = false
    }

    val panes = mutableStateListOf<Pane>()
    var origin = Offset.Zero
}

internal val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Records the content into [backdrop] and draws the registered glass panes over it. */
internal fun Modifier.backdropHost(backdrop: Backdrop): Modifier = this
    .onGloballyPositioned { backdrop.origin = it.positionInRoot() }
    .drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
        for (pane in backdrop.panes) drawPane(backdrop, pane)
    }

private fun DrawScope.drawPane(backdrop: Backdrop, pane: Backdrop.Pane) {
    val outline = pane.outline ?: return
    if (pane.size.width <= 0f) return
    val at = pane.position - backdrop.origin
    val path = when (outline) {
        is Outline.Generic -> outline.path
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
    }
    translate(at.x, at.y) {
        clipPath(path) {
            // What lies behind the pane, bent at its edges, then tinted.
            drawLayer(pane.glass)
            drawRect(pane.tint)
        }
        // A rim of light, brightest at the top left.
        drawPath(
            path,
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = pane.rim), Color.White.copy(alpha = pane.rim * 0.12f), Color.White.copy(alpha = pane.rim * 0.55f)),
                start = Offset.Zero, end = Offset(pane.size.width, pane.size.height),
            ),
            style = Stroke(1.dp(this)),
        )
        drawLayer(pane.content)
    }
}

private fun Int.dp(scope: DrawScope) = this * scope.density

/**
 * A pane of clear glass in [shape], tinted by [tint]: what lies behind it
 * bends toward its edges and blurs slightly. Needs [NpApp] and API 33; else
 * it falls back to [chrome]'s frosted fill.
 */
fun Modifier.liquidGlass(shape: Shape, tint: Color): Modifier = composed {
    val backdrop = LocalBackdrop.current
    if (backdrop == null || !glassRefracts) return@composed chrome(shape, tint, refract = false)
    val dark = NpTheme.colors.isDark
    val content = rememberGraphicsLayer()
    val glass = rememberGraphicsLayer()
    val pane = remember(content, glass) { Backdrop.Pane(content, glass) }
    DisposableEffect(pane) {
        backdrop.panes += pane
        onDispose { backdrop.panes -= pane }
    }
    this
        .onGloballyPositioned { pane.position = it.positionInRoot() }
        .drawWithContent {
            pane.size = size
            pane.outline = shape.createOutline(size, layoutDirection, this)
            pane.tint = tint
            pane.dark = dark
            pane.rim = if (dark) 0.35f else 0.85f
            // The pane's own content goes on a layer the host draws above the glass.
            content.record { this@drawWithContent.drawContent() }
            recordGlass(glass, backdrop, pane)
        }
}

private fun DrawScope.recordGlass(glass: GraphicsLayer, backdrop: Backdrop, pane: Backdrop.Pane) {
    val at = pane.position - backdrop.origin
    glass.record(IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))) {
        translate(-at.x, -at.y) { drawLayer(backdrop.layer) }
    }
    if (glassRefracts) glass.renderEffect = lensEffect(size, pane.outline, density)
}

@RequiresApi(33)
private fun lensEffectImpl(size: Size, corner: Float, density: Float): RenderEffect {
    val shader = RuntimeShader(LENS)
    shader.setFloatUniform("size", size.width, size.height)
    shader.setFloatUniform("radius", corner)
    shader.setFloatUniform("depth", minOf(size.width, size.height) * 0.45f)
    shader.setFloatUniform("strength", 20f * density)
    val lens = RenderEffect.createRuntimeShaderEffect(shader, "backdrop")
    val blur = RenderEffect.createBlurEffect(2.5f * density, 2.5f * density, Shader.TileMode.CLAMP)
    return RenderEffect.createChainEffect(blur, lens)
}

private fun lensEffect(size: Size, outline: Outline?, density: Float): androidx.compose.ui.graphics.RenderEffect? {
    if (Build.VERSION.SDK_INT < 33) return null
    // Corner radius from the outline: a pill's is half its height.
    val corner = when (outline) {
        is Outline.Rounded -> outline.roundRect.topLeftCornerRadius.x
        else -> minOf(size.width, size.height) / 2
    }
    return lensEffectImpl(size, corner, density).asComposeRenderEffect()
}

/**
 * The lens: inside a rounded rectangle, each pixel reads the backdrop from
 * nearer the middle the closer it lies to the edge, so the edge magnifies
 * and bends what's behind it; red and blue part slightly where it bends most.
 */
private const val LENS = """
uniform shader backdrop;
uniform float2 size;
uniform float radius;
uniform float depth;
uniform float strength;

float sdf(float2 p) {
    float2 h = size * 0.5;
    float r = min(radius, min(h.x, h.y));
    float2 q = abs(p - h) - (h - r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 p) {
    float d = sdf(p);
    float e = 1.0;
    float2 n = normalize(float2(sdf(p + float2(e, 0)) - sdf(p - float2(e, 0)), sdf(p + float2(0, e)) - sdf(p - float2(0, e))) + 1e-5);
    // 0 deep inside the pane, 1 at its edge.
    float t = clamp(1.0 + d / depth, 0.0, 1.0);
    float bend = t * t * t * strength;
    float2 o = -n * bend;
    half r = backdrop.eval(p + o * 1.12).r;
    half g = backdrop.eval(p + o).g;
    half b = backdrop.eval(p + o * 0.88).b;
    return half4(r, g, b, 1.0);
}
"""
