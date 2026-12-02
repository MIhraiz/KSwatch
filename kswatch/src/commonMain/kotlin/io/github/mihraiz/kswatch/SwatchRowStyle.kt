package io.github.mihraiz.kswatch

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp

/**
 * Appearance of the palette and recent-colors swatch rows.
 *
 * @param size Size of a single swatch.
 * @param shape Shape of a single swatch.
 * @param spacing Space between swatches.
 * @param borderColor Color of a swatch's outline.
 * @param borderWidth Width of a swatch's outline.
 * @param labelTextStyle Text style of the section label above the row.
 */
@Immutable
public class SwatchRowStyle internal constructor(
    public val size: Dp,
    public val shape: Shape,
    public val spacing: Dp,
    public val borderColor: Color,
    public val borderWidth: Dp,
    public val labelTextStyle: TextStyle,
) {
    /** Returns a copy with the given properties replaced. */
    public fun copy(
        size: Dp = this.size,
        shape: Shape = this.shape,
        spacing: Dp = this.spacing,
        borderColor: Color = this.borderColor,
        borderWidth: Dp = this.borderWidth,
        labelTextStyle: TextStyle = this.labelTextStyle,
    ): SwatchRowStyle = SwatchRowStyle(
        size = size,
        shape = shape,
        spacing = spacing,
        borderColor = borderColor,
        borderWidth = borderWidth,
        labelTextStyle = labelTextStyle,
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SwatchRowStyle) return false
        return size == other.size &&
            shape == other.shape &&
            spacing == other.spacing &&
            borderColor == other.borderColor &&
            borderWidth == other.borderWidth &&
            labelTextStyle == other.labelTextStyle
    }

    override fun hashCode(): Int {
        var result = size.hashCode()
        result = 31 * result + shape.hashCode()
        result = 31 * result + spacing.hashCode()
        result = 31 * result + borderColor.hashCode()
        result = 31 * result + borderWidth.hashCode()
        result = 31 * result + labelTextStyle.hashCode()
        return result
    }

    override fun toString(): String =
        "SwatchRowStyle(size=$size, shape=$shape, spacing=$spacing, borderColor=$borderColor, " +
            "borderWidth=$borderWidth, labelTextStyle=$labelTextStyle)"
}
