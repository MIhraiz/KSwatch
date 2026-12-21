package io.github.mihraiz.kswatch

import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape

/**
 * Appearance of the hex code field in the preview row, a Material 3 `OutlinedTextField`. Create one with
 * [ColorPickerDefaults.hexFieldStyle] and adjust it with [copy].
 *
 * The font of the code is the `hexTextStyle` of the picker style.
 *
 * @param shape Shape of the outline.
 * @param colors Colors of the field in its states. A color in the `hexTextStyle` of the picker style wins over
 *   the text color.
 */
@Immutable
public class HexFieldStyle internal constructor(
    public val shape: Shape,
    public val colors: TextFieldColors,
) {
    /** Returns a copy with the given properties replaced. */
    public fun copy(
        shape: Shape = this.shape,
        colors: TextFieldColors = this.colors,
    ): HexFieldStyle = HexFieldStyle(
        shape = shape,
        colors = colors,
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HexFieldStyle) return false
        return shape == other.shape &&
            colors == other.colors
    }

    override fun hashCode(): Int {
        var result = shape.hashCode()
        result = 31 * result + colors.hashCode()
        return result
    }

    override fun toString(): String = "HexFieldStyle(shape=$shape, colors=$colors)"
}
