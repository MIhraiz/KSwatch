package io.github.mihraiz.kswatch.ext

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache

/**
 * Draw behind the composable a transparent effect background.
 * @param verticalBoxesAmount Amount of the white and gray boxes for a single column.
 * A non-positive value draws a plain white background.
 */
public fun Modifier.transparentBackground(verticalBoxesAmount: Int = 10): Modifier = this.drawWithCache {
    val path = checkerboardPath(size, verticalBoxesAmount)
    onDrawBehind { drawCheckerboard(path) }
}
