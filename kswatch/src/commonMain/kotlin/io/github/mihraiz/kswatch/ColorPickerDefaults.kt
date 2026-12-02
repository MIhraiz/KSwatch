package io.github.mihraiz.kswatch

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.ext.toHex

/**
 * Default styles for the pickers. Every factory parameter has a default derived
 * from [MaterialTheme], so an unstyled picker follows the app's theme.
 */
public object ColorPickerDefaults {

    /** Style of the slide bars of the classic, circle and ring pickers. */
    @Composable
    public fun slideBarStyle(
        thumbColor: Color = Color.White,
        thumbRadius: Dp = 6.dp,
        height: Dp = 22.dp,
        shape: Shape = RoundedCornerShape(100),
        borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
        borderWidth: Dp = 1.dp,
    ): SlideBarStyle = SlideBarStyle(
        thumbColor = thumbColor,
        thumbRadius = thumbRadius,
        height = height,
        shape = shape,
        borderColor = borderColor,
        borderWidth = borderWidth,
    )

    /** Style of the palette and recent-colors rows. */
    @Composable
    public fun swatchRowStyle(
        size: Dp = 32.dp,
        shape: Shape = CircleShape,
        spacing: Dp = 2.dp,
        borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
        borderWidth: Dp = 1.dp,
        labelTextStyle: TextStyle = MaterialTheme.typography.labelMedium,
    ): SwatchRowStyle = SwatchRowStyle(
        size = size,
        shape = shape,
        spacing = spacing,
        borderColor = borderColor,
        borderWidth = borderWidth,
        labelTextStyle = labelTextStyle,
    )

    /**
     * Text for accessibility services, see [ColorPickerLabels]. English by default; pass strings
     * from your own resources to localize, and [describeColor] to name colors (for example a
     * brand palette).
     */
    public fun labels(
        colorArea: String = "Color",
        hue: String = "Hue",
        saturation: String = "Saturation",
        brightness: String = "Brightness",
        alpha: String = "Opacity",
        selectedColor: String = "Selected color",
        increase: (channel: String) -> String = DefaultIncrease,
        decrease: (channel: String) -> String = DefaultDecrease,
        describeColor: (Color) -> String = DefaultDescribeColor,
    ): ColorPickerLabels = ColorPickerLabels(
        colorArea = colorArea,
        hue = hue,
        saturation = saturation,
        brightness = brightness,
        alpha = alpha,
        selectedColor = selectedColor,
        increase = increase,
        decrease = decrease,
        describeColor = describeColor,
    )

    @Composable
    private fun hexTextStyle(): TextStyle =
        MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)

    /** Style of [io.github.mihraiz.kswatch.pickers.ClassicColorPicker]. */
    @Composable
    public fun classicStyle(
        pickerSize: Dp = 200.dp,
        pickerShape: Shape = RoundedCornerShape(8.dp),
        selectorColor: Color = Color.White,
        slideBar: SlideBarStyle = slideBarStyle(),
        swatchRow: SwatchRowStyle = swatchRowStyle(),
        hexTextStyle: TextStyle = hexTextStyle(),
    ): ClassicColorPickerStyle = ClassicColorPickerStyle(
        pickerSize = pickerSize,
        pickerShape = pickerShape,
        selectorColor = selectorColor,
        slideBar = slideBar,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
    )

    /** Style of [io.github.mihraiz.kswatch.pickers.CircleColorPicker]. */
    @Composable
    public fun circleStyle(
        pickerSize: Dp = 200.dp,
        selectorColor: Color = Color.White,
        slideBar: SlideBarStyle = slideBarStyle(),
        swatchRow: SwatchRowStyle = swatchRowStyle(),
        hexTextStyle: TextStyle = hexTextStyle(),
    ): CircleColorPickerStyle = CircleColorPickerStyle(
        pickerSize = pickerSize,
        selectorColor = selectorColor,
        slideBar = slideBar,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
    )

    /** Style of [io.github.mihraiz.kswatch.pickers.RingColorPicker]. */
    @Composable
    public fun ringStyle(
        pickerSize: Dp = 200.dp,
        ringWidth: Dp = 10.dp,
        previewRadius: Dp = 80.dp,
        selectorColor: Color = Color.White,
        slideBar: SlideBarStyle = slideBarStyle(),
        swatchRow: SwatchRowStyle = swatchRowStyle(),
        hexTextStyle: TextStyle = hexTextStyle(),
    ): RingColorPickerStyle = RingColorPickerStyle(
        pickerSize = pickerSize,
        ringWidth = ringWidth,
        previewRadius = previewRadius,
        selectorColor = selectorColor,
        slideBar = slideBar,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
    )

    /** Style of [io.github.mihraiz.kswatch.pickers.SimpleRingColorPicker]. */
    @Composable
    public fun simpleRingStyle(
        pickerSize: Dp = 280.dp,
        colorWidth: Dp = 20.dp,
        swatchRow: SwatchRowStyle = swatchRowStyle(),
        hexTextStyle: TextStyle = hexTextStyle(),
    ): SimpleRingColorPickerStyle = SimpleRingColorPickerStyle(
        pickerSize = pickerSize,
        colorWidth = colorWidth,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
    )
}

// Shared instances, so two default ColorPickerLabels are equal and the pickers stay skippable.
private val DefaultIncrease: (String) -> String = { "Increase $it" }
private val DefaultDecrease: (String) -> String = { "Decrease $it" }
private val DefaultDescribeColor: (Color) -> String = { "#" + it.toHex() }
