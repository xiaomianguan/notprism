package notprism

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import notprism.theme.NpTheme
import notprism.theme.Shapes

/**
 * What a screen shows when it has nothing to list: an [icon] on a soft tile
 * with a few floating accents, a [title], a [message] and an optional action.
 * The picture springs in when it appears.
 */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val c = NpTheme.colors
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f)) }
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(180.dp, 150.dp), contentAlignment = Alignment.Center) {
            val t = shown.value
            // Accents that drift out from behind the tile as it appears.
            Canvas(Modifier.size(180.dp, 150.dp).graphicsLayer { alpha = t.coerceIn(0f, 1f) }) {
                val cx = size.width / 2
                val cy = size.height / 2
                val u = 1.dp.toPx()
                drawCircle(c.accent, 5 * u, Offset(cx + 62 * u * t, cy - 58 * u * t), style = Stroke(3 * u))
                drawCircle(c.accent, 4 * u, Offset(cx - 70 * u * t, cy - 6 * u * t))
                rotate(20f, Offset(cx - 64 * u * t, cy + 54 * u * t)) {
                    drawRoundRect(c.accent.copy(alpha = 0.35f), Offset(cx - 71 * u * t, cy + 47 * u * t), Size(14 * u, 14 * u), CornerRadius(4 * u))
                }
                rotate(-25f, Offset(cx + 66 * u * t, cy + 40 * u * t)) {
                    drawRoundRect(c.accent.copy(alpha = 0.5f), Offset(cx + 64 * u * t, cy + 30 * u * t), Size(4 * u, 16 * u), CornerRadius(2 * u))
                }
            }
            Surface(
                Modifier.size(96.dp).graphicsLayer {
                    val s = 0.6f + 0.4f * t
                    scaleX = s; scaleY = s; alpha = t.coerceIn(0f, 1f)
                },
                color = c.accent.copy(alpha = if (c.isDark) 0.3f else 0.16f),
                shape = Shapes.xxl,
            ) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, size = 52.dp, tint = c.accent) }
            }
        }
        Text(title, style = NpTheme.type.headline, textAlign = TextAlign.Center)
        if (message != null) Text(message, style = NpTheme.type.subheadline, color = c.textSecondary, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Box(Modifier.padding(top = 12.dp)) { Button(actionLabel, onAction) }
        }
    }
}
