package io.github.mihraiz.kswatch

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp

/**
 * Appearance of the slide bars shared by the classic, circle and ring pickers.
 *
 * @param thumbColor Color of the draggable thumb.
 * @param thumbRadius Radius of the draggable thumb.
 * @param height Height of the bar.
 * @param shape Shape the bar is clipped to.
 * @param borderColor Color of the bar's outline.
 * @param borderWidth Width of the bar's outline.
 */
@Immutable
public class SlideBarStyle internal constructor(
    public val thumbColor: Color,
    public val thumbRadius: Dp,
    public val height: Dp,
    public val shape: Shape,
    public val borderColor: Color,
    public val borderWidth: Dp,
) {
    /** Returns a copy with the given properties replaced. */
    public fun copy(
        thumbColor: Color = this.thumbColor,
        thumbRadius: Dp = this.thumbRadius,
        height: Dp = this.height,
        shape: Shape = this.shape,
        borderColor: Color = this.borderColor,
        borderWidth: Dp = this.borderWidth,
    ): SlideBarStyle = SlideBarStyle(
        thumbColor = thumbColor,
        thumbRadius = thumbRadius,
        height = height,
        shape = shape,
        borderColor = borderColor,
        borderWidth = borderWidth,
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SlideBarStyle) return false
        return thumbColor == other.thumbColor &&
            thumbRadius == other.thumbRadius &&
            height == other.height &&
            shape == other.shape &&
            borderColor == other.borderColor &&
            borderWidth == other.borderWidth
    }

    override fun hashCode(): Int {
        var result = thumbColor.hashCode()
        result = 31 * result + thumbRadius.hashCode()
        result = 31 * result + height.hashCode()
        result = 31 * result + shape.hashCode()
        result = 31 * result + borderColor.hashCode()
        result = 31 * result + borderWidth.hashCode()
        return result
    }

    override fun toString(): String =
        "SlideBarStyle(thumbColor=$thumbColor, thumbRadius=$thumbRadius, height=$height, shape=$shape, " +
            "borderColor=$borderColor, borderWidth=$borderWidth)"
}
