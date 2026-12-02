package io.github.mihraiz.kswatch.ext

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

internal val SelectorRadius = 10.dp
internal val SelectorRingWidth = 2.dp
internal val SelectorOutlineWidth = 1.dp

internal val FocusRingWidth = 2.dp

/** The round selector of the canvases; [focused] adds the focus ring outside its outline. */
internal fun DrawScope.drawColorSelector(color: Color, center: Offset, ringColor: Color, focused: Boolean = false) {
    val radius = SelectorRadius.toPx()
    val ring = SelectorRingWidth.toPx()
    val outline = SelectorOutlineWidth.toPx()
    drawCircle(color, radius, center)
    drawCircle(ringColor, radius, center, style = Stroke(ring))
    drawCircle(Color.LightGray, radius + ring / 2 + outline / 2, center, style = Stroke(outline))
    if (focused) drawFocusRing(center, radius + ring / 2 + outline)
}

/**
 * Keyboard focus indicator: a black then a white stroke of [FocusRingWidth] each, starting at
 * [innerRadius]. Fixed colors on purpose: whatever color lies under a selector, one of the two
 * strokes contrasts with it.
 */
internal fun DrawScope.drawFocusRing(center: Offset, innerRadius: Float) {
    val width = FocusRingWidth.toPx()
    drawCircle(Color.Black, innerRadius + width / 2, center, style = Stroke(width))
    drawCircle(Color.White, innerRadius + width * 1.5f, center, style = Stroke(width))
}

internal const val MaxCheckerColumns = 512

/**
 * The gray boxes of a checkerboard whose boxes are [size] height / [verticalBoxes] wide.
 * Empty for a non-positive [verticalBoxes] or an empty or non-finite [size].
 */
internal fun checkerboardPath(size: Size, verticalBoxes: Int): Path {
    val path = Path()
    if (verticalBoxes <= 0 || size.isEmpty() || !size.width.isFinite() || !size.height.isFinite()) return path
    val boxSize = size.height / verticalBoxes
    val columns = minOf(ceil(size.width / boxSize).toInt(), MaxCheckerColumns)
    repeat(columns) { x ->
        repeat(verticalBoxes) { y ->
            if ((y + x) % 2 == 0) {
                path.addRect(Rect(Offset(x * boxSize, y * boxSize), Size(boxSize, boxSize)))
            }
        }
    }
    return path
}

internal fun DrawScope.drawCheckerboard(path: Path) {
    drawRect(Color.White)
    drawPath(path, Color.LightGray)
}
