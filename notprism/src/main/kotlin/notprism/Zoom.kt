package notprism

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import notprism.theme.Corners

/**
 * A tile that opens [page] by growing it out of itself, and takes it back
 * when the page is closed. [content] draws the tile and gets the `open`
 * function to call when it is tapped.
 */
@Composable
fun ZoomContainer(
    page: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    corner: Dp = Corners.xl,
    content: @Composable (open: () -> Unit) -> Unit,
) {
    val nav = navigator
    val density = LocalDensity.current
    var bounds by remember { mutableStateOf(Rect.Zero) }
    Box(modifier.onGloballyPositioned { bounds = it.boundsInRoot() }) {
        content { nav.push(bounds, with(density) { corner.toPx() }, page) }
    }
}
