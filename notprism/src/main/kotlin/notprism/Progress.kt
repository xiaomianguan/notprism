package notprism

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import notprism.theme.NpTheme
import kotlin.math.floor

/** A thin bar filling to [progress] (0..1), or sweeping back and forth while it's null. */
@Composable
fun ProgressBar(progress: Float?, modifier: Modifier = Modifier, height: Dp = 4.dp, color: Color = NpTheme.colors.accent) {
    val track = NpTheme.colors.surfaceSunken
    val shown by animateFloatAsState(progress ?: 0f, tween(300), label = "progress")
    val sweep = rememberInfiniteTransition(label = "sweep")
    val t by sweep.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "t")
    Canvas(modifier.fillMaxWidth().height(height)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        if (progress != null) {
            drawRoundRect(color, size = Size(size.width * shown.coerceIn(0f, 1f), size.height), cornerRadius = r)
        } else {
            val w = size.width * 0.35f
            val x = (size.width + w) * t - w
            drawRoundRect(color, Offset(x.coerceAtLeast(0f), 0f), Size((x + w).coerceAtMost(size.width) - x.coerceAtLeast(0f), size.height), r)
        }
    }
}

/** A spinner of spokes that fade in turn, as on iOS. */
@Composable
fun Spinner(modifier: Modifier = Modifier, size: Dp = 22.dp, color: Color = NpTheme.colors.textSecondary) {
    val spokes = 8
    val spin = rememberInfiniteTransition(label = "spin")
    val t by spin.animateFloat(0f, spokes.toFloat(), infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Restart), label = "t")
    Canvas(modifier.size(size)) {
        val step = floor(t).toInt()
        val outer = this.size.minDimension / 2
        val inner = outer * 0.45f
        val w = outer * 0.24f
        for (i in 0 until spokes) {
            val age = ((step - i) % spokes + spokes) % spokes
            val alpha = 1f - age / spokes.toFloat() * 0.85f
            rotate(360f / spokes * i) {
                drawLine(
                    color.copy(alpha = color.alpha * alpha),
                    Offset(center.x, center.y - inner),
                    Offset(center.x, center.y - outer + w / 2),
                    w,
                    StrokeCap.Round,
                )
            }
        }
    }
}
