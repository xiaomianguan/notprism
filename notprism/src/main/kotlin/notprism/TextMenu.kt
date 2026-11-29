package notprism

import androidx.compose.animation.core.FastOutLinearInEasing
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuItem
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuSession
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CompletableDeferred
import notprism.theme.NpTheme
import notprism.theme.Shapes
import notprism.theme.emphasized
import kotlin.math.roundToInt

/**
 * Shows text fields' and selections' copy, cut, paste and select-all actions
 * as a floating pill over the selection, in place of the platform's toolbar.
 */
internal class NpTextMenu(private val overlays: Overlays) : TextContextMenuProvider {
    /** The window's root, which menu positions are measured against. */
    var root: LayoutCoordinates? = null

    private class Request(val data: TextContextMenuDataProvider, val session: TextContextMenuSession)

    /** The menu being shown, or null while it's hidden. */
    private var current by mutableStateOf<Request?>(null)

    /** Whether the overlay layer is up (it stays up while fading out). */
    private var layerUp = false

    override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) {
        val closed = CompletableDeferred<Unit>()
        val request = Request(dataProvider, object : TextContextMenuSession {
            override fun close() { closed.complete(Unit) }
        })
        // A new request replaces the shown one in the same layer, so the pill
        // glides to its new place instead of vanishing and reappearing.
        current = request
        if (!layerUp) {
            layerUp = true
            overlays.show { TextMenuLayer(this) }
        }
        try {
            closed.await()
        } finally {
            if (current === request) current = null
        }
    }

    @androidx.compose.runtime.Composable
    private fun TextMenuLayer(scope: OverlayScope) {
        val c = NpTheme.colors
        val density = LocalDensity.current
        val request = current
        // The last request, kept so the pill can fade out showing what it showed.
        var last by remember { mutableStateOf(request) }
        if (request != null) last = request
        val shown = remember { Animatable(0f) }
        LaunchedEffect(request == null, scope.visible) {
            if (!scope.visible) request?.session?.close()
            if (request != null && scope.visible) shown.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 700f))
            else {
                // The opening, played backwards: shrink a little and fade, in place.
                shown.animateTo(0f, tween(160, easing = FastOutLinearInEasing))
                layerUp = false
                scope.remove()
            }
        }
        val req = last ?: return
        val root = root ?: return
        val items = req.data.data().components.filterIsInstance<TextContextMenuItem>()
        val bounds = req.data.contentBounds(root)
        val move = rememberCoroutineScope()
        val offset = remember { Animatable(IntOffset.Zero, IntOffset.VectorConverter) }
        var placed by remember { mutableStateOf(false) }
        var target by remember { mutableStateOf(IntOffset.Zero) }
        Layout(
            content = {
                Row(
                    Modifier
                        .graphicsLayer {
                            val s = 0.85f + 0.15f * shown.value
                            scaleX = s; scaleY = s; alpha = shown.value.coerceIn(0f, 1f)
                        }
                        .shadow(16.dp, Shapes.pill, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.25f))
                        .background(if (c.isDark) c.surfaceRaised else c.surface, Shapes.pill)
                        .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 600f))
                        .height(IntrinsicSize.Min),
                ) {
                    items.forEachIndexed { i, item ->
                        if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 10.dp).background(c.separator))
                        Box(Modifier.pressable({ item.onClick(req.session) }).padding(horizontal = 14.dp, vertical = 11.dp)) {
                            Text(item.label, style = NpTheme.type.subheadline.emphasized, maxLines = 1)
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) { m, cons ->
            val p = m.first().measure(Constraints(maxWidth = cons.maxWidth))
            val gap = 10.dp.roundToPx()
            val margin = 12.dp.roundToPx()
            val x = (bounds.center.x - p.width / 2).roundToInt().coerceIn(margin, (cons.maxWidth - p.width - margin).coerceAtLeast(margin))
            // Above the selection, or below it when there's no room.
            var y = (bounds.top - gap - p.height).roundToInt()
            if (y < 40.dp.roundToPx()) y = (bounds.bottom + gap + 24.dp.roundToPx()).roundToInt()
            val next = IntOffset(x, y)
            // Closing: stay where it was rather than following the selection
            // as it clears.
            val closing = current == null && placed
            if (closing) Unit
            else if (!placed || shown.value < 0.05f) {
                // First showing: appear in place rather than flying in.
                placed = true
                target = next
                move.launch { offset.snapTo(next) }
            } else if (next != target) {
                target = next
                move.launch { offset.animateTo(next, spring(dampingRatio = 0.85f, stiffness = 500f)) }
            }
            layout(cons.maxWidth, cons.maxHeight) {
                p.place(if (closing || offset.value != IntOffset.Zero) offset.value else next)
            }
        }
    }
}
