package io.github.mihraiz.kswatch

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp

// Style classes are plain immutable classes, not data classes, so they can gain attributes without
// breaking callers. Adding an attribute: add it last to the constructor; add new `copy` and
// `ColorPickerDefaults` overloads; keep the previous overloads with `@Deprecated(level = HIDDEN)`.

/**
 * Closed set of picker styles. Each picker takes exactly its own style type, which
 * carries only the attributes that picker actually renders. Create instances with
 * the [ColorPickerDefaults] factories and adjust with `copy`.
 */
public sealed interface ColorPickerStyle {
    /** Styling for the palette and recent-colors rows. */
    public val swatchRow: SwatchRowStyle

    /** Font of the hex code field in the preview row. A color in it wins over [HexFieldStyle.colors]. */
    public val hexTextStyle: TextStyle

    /** Appearance of the hex code field in the preview row. */
    public val hexField: HexFieldStyle
}

/**
 * Style of the classic picker: a square saturation/value area with slide bars.
 *
 * @param pickerSize Preferred size of the square selection area.
 *   The picker follows a width given by its modifier or parent instead, and shrinks when less room is available.
 * @param pickerShape Shape the selection area is clipped to.
 * @param selectorColor Ring color of the draggable selector.
 * @param slideBar Styling for the hue and alpha bars.
 */
@Immutable
public class ClassicColorPickerStyle internal constructor(
    public val pickerSize: Dp,
    public val pickerShape: Shape,
    public val selectorColor: Color,
    public val slideBar: SlideBarStyle,
    override val swatchRow: SwatchRowStyle,
    override val hexTextStyle: TextStyle,
    override val hexField: HexFieldStyle,
) : ColorPickerStyle {
    /** Returns a copy with the given properties replaced. */
    public fun copy(
        pickerSize: Dp = this.pickerSize,
        pickerShape: Shape = this.pickerShape,
        selectorColor: Color = this.selectorColor,
        slideBar: SlideBarStyle = this.slideBar,
        swatchRow: SwatchRowStyle = this.swatchRow,
        hexTextStyle: TextStyle = this.hexTextStyle,
        hexField: HexFieldStyle = this.hexField,
    ): ClassicColorPickerStyle = ClassicColorPickerStyle(
        pickerSize = pickerSize,
        pickerShape = pickerShape,
        selectorColor = selectorColor,
        slideBar = slideBar,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexField,
    )

    @Deprecated("Signature of 1.0.0, kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
    public fun copy(
        pickerSize: Dp = this.pickerSize,
        pickerShape: Shape = this.pickerShape,
        selectorColor: Color = this.selectorColor,
        slideBar: SlideBarStyle = this.slideBar,
        swatchRow: SwatchRowStyle = this.swatchRow,
        hexTextStyle: TextStyle = this.hexTextStyle,
    ): ClassicColorPickerStyle = copy(
        pickerSize = pickerSize,
        pickerShape = pickerShape,
        selectorColor = selectorColor,
        slideBar = slideBar,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexField,
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ClassicColorPickerStyle) return false
        return pickerSize == other.pickerSize &&
            pickerShape == other.pickerShape &&
            selectorColor == other.selectorColor &&
            slideBar == other.slideBar &&
            swatchRow == other.swatchRow &&
            hexTextStyle == other.hexTextStyle &&
            hexField == other.hexField
    }

    override fun hashCode(): Int {
        var result = pickerSize.hashCode()
        result = 31 * result + pickerShape.hashCode()
        result = 31 * result + selectorColor.hashCode()
        result = 31 * result + slideBar.hashCode()
        result = 31 * result + swatchRow.hashCode()
        result = 31 * result + hexTextStyle.hashCode()
        result = 31 * result + hexField.hashCode()
        return result
    }

    override fun toString(): String =
        "ClassicColorPickerStyle(pickerSize=$pickerSize, pickerShape=$pickerShape, selectorColor=$selectorColor, " +
            "slideBar=$slideBar, swatchRow=$swatchRow, hexTextStyle=$hexTextStyle, hexField=$hexField)"
}

/**
 * Style of the circle picker: a hue/saturation wheel with slide bars.
 *
 * @param pickerSize Preferred diameter of the wheel.
 *   The picker follows a width given by its modifier or parent instead, and shrinks when less room is available.
 * @param selectorColor Ring color of the draggable selector.
 * @param slideBar Styling for the brightness and alpha bars.
 */
@Immutable
public class CircleColorPickerStyle internal constructor(
    public val pickerSize: Dp,
    public val selectorColor: Color,
    public val slideBar: SlideBarStyle,
    override val swatchRow: SwatchRowStyle,
    override val hexTextStyle: TextStyle,
    override val hexField: HexFieldStyle,
) : ColorPickerStyle {
    /** Returns a copy with the given properties replaced. */
    public fun copy(
        pickerSize: Dp = this.pickerSize,
        selectorColor: Color = this.selectorColor,
        slideBar: SlideBarStyle = this.slideBar,
        swatchRow: SwatchRowStyle = this.swatchRow,
        hexTextStyle: TextStyle = this.hexTextStyle,
        hexField: HexFieldStyle = this.hexField,
    ): CircleColorPickerStyle = CircleColorPickerStyle(
        pickerSize = pickerSize,
        selectorColor = selectorColor,
        slideBar = slideBar,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexField,
    )

    @Deprecated("Signature of 1.0.0, kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
    public fun copy(
        pickerSize: Dp = this.pickerSize,
        selectorColor: Color = this.selectorColor,
        slideBar: SlideBarStyle = this.slideBar,
        swatchRow: SwatchRowStyle = this.swatchRow,
        hexTextStyle: TextStyle = this.hexTextStyle,
    ): CircleColorPickerStyle = copy(
        pickerSize = pickerSize,
        selectorColor = selectorColor,
        slideBar = slideBar,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexField,
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CircleColorPickerStyle) return false
        return pickerSize == other.pickerSize &&
            selectorColor == other.selectorColor &&
            slideBar == other.slideBar &&
            swatchRow == other.swatchRow &&
            hexTextStyle == other.hexTextStyle &&
            hexField == other.hexField
    }

    override fun hashCode(): Int {
        var result = pickerSize.hashCode()
        result = 31 * result + selectorColor.hashCode()
        result = 31 * result + slideBar.hashCode()
        result = 31 * result + swatchRow.hashCode()
        result = 31 * result + hexTextStyle.hashCode()
        result = 31 * result + hexField.hashCode()
        return result
    }

    override fun toString(): String =
        "CircleColorPickerStyle(pickerSize=$pickerSize, selectorColor=$selectorColor, slideBar=$slideBar, " +
            "swatchRow=$swatchRow, hexTextStyle=$hexTextStyle, hexField=$hexField)"
}

/**
 * Style of the ring picker: a hue ring with a center preview and slide bars.
 *
 * @param pickerSize Preferred outer diameter of the ring area.
 *   The picker follows a width given by its modifier or parent instead, and shrinks when less room is available.
 * @param ringWidth Stroke width of the hue ring. Given for `pickerSize`; scales with the laid-out size.
 * @param previewRadius Radius of the center color preview circle. Limited to the inside of the hue ring.
 *   Given for `pickerSize`; scales with the laid-out size.
 * @param selectorColor Ring color of the draggable selector.
 * @param slideBar Styling for the lightness, darkness and alpha bars.
 */
@Immutable
public class RingColorPickerStyle internal constructor(
    public val pickerSize: Dp,
    public val ringWidth: Dp,
    public val previewRadius: Dp,
    public val selectorColor: Color,
    public val slideBar: SlideBarStyle,
    override val swatchRow: SwatchRowStyle,
    override val hexTextStyle: TextStyle,
    override val hexField: HexFieldStyle,
) : ColorPickerStyle {
    /** Returns a copy with the given properties replaced. */
    public fun copy(
        pickerSize: Dp = this.pickerSize,
        ringWidth: Dp = this.ringWidth,
        previewRadius: Dp = this.previewRadius,
        selectorColor: Color = this.selectorColor,
        slideBar: SlideBarStyle = this.slideBar,
        swatchRow: SwatchRowStyle = this.swatchRow,
        hexTextStyle: TextStyle = this.hexTextStyle,
        hexField: HexFieldStyle = this.hexField,
    ): RingColorPickerStyle = RingColorPickerStyle(
        pickerSize = pickerSize,
        ringWidth = ringWidth,
        previewRadius = previewRadius,
        selectorColor = selectorColor,
        slideBar = slideBar,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexField,
    )

    @Deprecated("Signature of 1.0.0, kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
    public fun copy(
        pickerSize: Dp = this.pickerSize,
        ringWidth: Dp = this.ringWidth,
        previewRadius: Dp = this.previewRadius,
        selectorColor: Color = this.selectorColor,
        slideBar: SlideBarStyle = this.slideBar,
        swatchRow: SwatchRowStyle = this.swatchRow,
        hexTextStyle: TextStyle = this.hexTextStyle,
    ): RingColorPickerStyle = copy(
        pickerSize = pickerSize,
        ringWidth = ringWidth,
        previewRadius = previewRadius,
        selectorColor = selectorColor,
        slideBar = slideBar,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexField,
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RingColorPickerStyle) return false
        return pickerSize == other.pickerSize &&
            ringWidth == other.ringWidth &&
            previewRadius == other.previewRadius &&
            selectorColor == other.selectorColor &&
            slideBar == other.slideBar &&
            swatchRow == other.swatchRow &&
            hexTextStyle == other.hexTextStyle &&
            hexField == other.hexField
    }

    override fun hashCode(): Int {
        var result = pickerSize.hashCode()
        result = 31 * result + ringWidth.hashCode()
        result = 31 * result + previewRadius.hashCode()
        result = 31 * result + selectorColor.hashCode()
        result = 31 * result + slideBar.hashCode()
        result = 31 * result + swatchRow.hashCode()
        result = 31 * result + hexTextStyle.hashCode()
        result = 31 * result + hexField.hashCode()
        return result
    }

    override fun toString(): String =
        "RingColorPickerStyle(pickerSize=$pickerSize, ringWidth=$ringWidth, previewRadius=$previewRadius, " +
            "selectorColor=$selectorColor, slideBar=$slideBar, swatchRow=$swatchRow, " +
            "hexTextStyle=$hexTextStyle, hexField=$hexField)"
}

/**
 * Style of the simple ring picker: concentric hue tracks split into sectors.
 * It has no slide bars and no round selector, so no such attributes exist here.
 *
 * @param pickerSize Preferred size of the picker canvas.
 *   The picker follows a width given by its modifier or parent instead, and shrinks when less room is available.
 * @param colorWidth Stroke width of a single color track. Given for `pickerSize`; scales with the laid-out size.
 */
@Immutable
public class SimpleRingColorPickerStyle internal constructor(
    public val pickerSize: Dp,
    public val colorWidth: Dp,
    override val swatchRow: SwatchRowStyle,
    override val hexTextStyle: TextStyle,
    override val hexField: HexFieldStyle,
) : ColorPickerStyle {
    /** Returns a copy with the given properties replaced. */
    public fun copy(
        pickerSize: Dp = this.pickerSize,
        colorWidth: Dp = this.colorWidth,
        swatchRow: SwatchRowStyle = this.swatchRow,
        hexTextStyle: TextStyle = this.hexTextStyle,
        hexField: HexFieldStyle = this.hexField,
    ): SimpleRingColorPickerStyle = SimpleRingColorPickerStyle(
        pickerSize = pickerSize,
        colorWidth = colorWidth,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexField,
    )

    @Deprecated("Signature of 1.0.0, kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
    public fun copy(
        pickerSize: Dp = this.pickerSize,
        colorWidth: Dp = this.colorWidth,
        swatchRow: SwatchRowStyle = this.swatchRow,
        hexTextStyle: TextStyle = this.hexTextStyle,
    ): SimpleRingColorPickerStyle = copy(
        pickerSize = pickerSize,
        colorWidth = colorWidth,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexField,
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SimpleRingColorPickerStyle) return false
        return pickerSize == other.pickerSize &&
            colorWidth == other.colorWidth &&
            swatchRow == other.swatchRow &&
            hexTextStyle == other.hexTextStyle &&
            hexField == other.hexField
    }

    override fun hashCode(): Int {
        var result = pickerSize.hashCode()
        result = 31 * result + colorWidth.hashCode()
        result = 31 * result + swatchRow.hashCode()
        result = 31 * result + hexTextStyle.hashCode()
        result = 31 * result + hexField.hashCode()
        return result
    }

    override fun toString(): String =
        "SimpleRingColorPickerStyle(pickerSize=$pickerSize, colorWidth=$colorWidth, swatchRow=$swatchRow, " +
            "hexTextStyle=$hexTextStyle, hexField=$hexField)"
}
