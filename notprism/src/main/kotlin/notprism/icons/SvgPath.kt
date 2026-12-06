package notprism.icons

import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.addPathNodes

/**
 * [addPathNodes] for SVG path data, drawn the same on every Android version.
 *
 * Compose hands a relative move (`m`) to the platform path as is, while it
 * resolves arcs, `H` and `V` from the point it tracks itself. In SVG, an `m`
 * right after a `Z` is relative to the start of the closed subpath; Skia up
 * to Android 12 measured it from the subpath's last point instead (fixed in
 * 13). Where a subpath does not end on its start point, as in many MingCute
 * icons, its relative and absolute parts then land in different places on
 * Android 8-12: stray lines and filled spots (MingCute's grid, app-window).
 * Every move is made absolute here, from the SVG rule, so the platform never
 * resolves one.
 */
internal fun svgPathNodes(d: String): List<PathNode> = addPathNodes(d).withAbsoluteMoves()

/** These nodes with each [PathNode.RelativeMoveTo] replaced by the absolute [PathNode.MoveTo] SVG means. */
internal fun List<PathNode>.withAbsoluteMoves(): List<PathNode> {
    if (none { it is PathNode.RelativeMoveTo }) return this
    var x = 0f
    var y = 0f
    var startX = 0f
    var startY = 0f
    return map { node ->
        var out = node
        when (node) {
            is PathNode.MoveTo -> { x = node.x; y = node.y; startX = x; startY = y }
            is PathNode.RelativeMoveTo -> {
                x += node.dx; y += node.dy; startX = x; startY = y
                out = PathNode.MoveTo(x, y)
            }
            PathNode.Close -> { x = startX; y = startY }
            is PathNode.LineTo -> { x = node.x; y = node.y }
            is PathNode.RelativeLineTo -> { x += node.dx; y += node.dy }
            is PathNode.HorizontalTo -> x = node.x
            is PathNode.RelativeHorizontalTo -> x += node.dx
            is PathNode.VerticalTo -> y = node.y
            is PathNode.RelativeVerticalTo -> y += node.dy
            is PathNode.CurveTo -> { x = node.x3; y = node.y3 }
            is PathNode.RelativeCurveTo -> { x += node.dx3; y += node.dy3 }
            is PathNode.ReflectiveCurveTo -> { x = node.x2; y = node.y2 }
            is PathNode.RelativeReflectiveCurveTo -> { x += node.dx2; y += node.dy2 }
            is PathNode.QuadTo -> { x = node.x2; y = node.y2 }
            is PathNode.RelativeQuadTo -> { x += node.dx2; y += node.dy2 }
            is PathNode.ReflectiveQuadTo -> { x = node.x; y = node.y }
            is PathNode.RelativeReflectiveQuadTo -> { x += node.dx; y += node.dy }
            is PathNode.ArcTo -> { x = node.arcStartX; y = node.arcStartY }
            is PathNode.RelativeArcTo -> { x += node.arcStartDx; y += node.arcStartDy }
        }
        out
    }
}
