package io.github.mihraiz.kswatch

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
     * Text for accessibility services and the hex code field, see [ColorPickerLabels]. English by
     * default; pass strings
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
        hexField: String = DefaultHexLabel,
        hexPlaceholder: String = DefaultHexPlaceholder,
        hexError: String = DefaultHexError,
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
        hexField = hexField,
        hexPlaceholder = hexPlaceholder,
        hexError = hexError,
        describeColor = describeColor,
    )

    @Deprecated("Signature of 1.0.0, kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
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
    ): ColorPickerLabels = labels(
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

    /**
     * Style of the hex code field in the preview row, see [HexFieldStyle]. Pass it to the `hexField` parameter
     * of a picker style.
     */
    @Composable
    public fun hexFieldStyle(
        shape: Shape = OutlinedTextFieldDefaults.shape,
        colors: TextFieldColors = OutlinedTextFieldDefaults.colors(),
    ): HexFieldStyle = HexFieldStyle(
        shape = shape,
        colors = colors,
    )

    /**
     * The built-in hex code field: a Material 3 `OutlinedTextField` with a fixed `#`. Every picker shows it by
     * default. Use it in a picker's `hexField` slot to put something next to it. It does not know the `labels`
     * and the `style` of the picker, so pass the texts and styles it should use.
     *
     * It takes the whole width it is offered. In a `Row`, give it `Modifier.weight(1f)`.
     *
     * @param state State from the `hexField` slot of a picker.
     * @param modifier Applied to the text field.
     * @param label Label of the field, which is also its name for accessibility services. An empty string
     *   leaves it out.
     * @param placeholder Shown while the field has the focus and is empty. An empty string leaves it out.
     * @param errorMessage Supporting text in the error state. An empty string leaves it out.
     * @param style Appearance of the field, see [hexFieldStyle].
     * @param textStyle Font of the code.
     */
    @Composable
    public fun HexField(
        state: HexFieldState,
        modifier: Modifier = Modifier,
        label: String = DefaultHexLabel,
        placeholder: String = DefaultHexPlaceholder,
        errorMessage: String = DefaultHexError,
        style: HexFieldStyle = hexFieldStyle(),
        textStyle: TextStyle = hexTextStyle(),
    ) {
        HexFieldContent(state, modifier, label, placeholder, errorMessage, style, textStyle)
    }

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
        hexField: HexFieldStyle = hexFieldStyle(),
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
    @Composable
    public fun classicStyle(
        pickerSize: Dp = 200.dp,
        pickerShape: Shape = RoundedCornerShape(8.dp),
        selectorColor: Color = Color.White,
        slideBar: SlideBarStyle = slideBarStyle(),
        swatchRow: SwatchRowStyle = swatchRowStyle(),
        hexTextStyle: TextStyle = hexTextStyle(),
    ): ClassicColorPickerStyle = classicStyle(
        pickerSize = pickerSize,
        pickerShape = pickerShape,
        selectorColor = selectorColor,
        slideBar = slideBar,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexFieldStyle(),
    )

    /** Style of [io.github.mihraiz.kswatch.pickers.CircleColorPicker]. */
    @Composable
    public fun circleStyle(
        pickerSize: Dp = 200.dp,
        selectorColor: Color = Color.White,
        slideBar: SlideBarStyle = slideBarStyle(),
        swatchRow: SwatchRowStyle = swatchRowStyle(),
        hexTextStyle: TextStyle = hexTextStyle(),
        hexField: HexFieldStyle = hexFieldStyle(),
    ): CircleColorPickerStyle = CircleColorPickerStyle(
        pickerSize = pickerSize,
        selectorColor = selectorColor,
        slideBar = slideBar,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexField,
    )

    @Deprecated("Signature of 1.0.0, kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
    @Composable
    public fun circleStyle(
        pickerSize: Dp = 200.dp,
        selectorColor: Color = Color.White,
        slideBar: SlideBarStyle = slideBarStyle(),
        swatchRow: SwatchRowStyle = swatchRowStyle(),
        hexTextStyle: TextStyle = hexTextStyle(),
    ): CircleColorPickerStyle = circleStyle(
        pickerSize = pickerSize,
        selectorColor = selectorColor,
        slideBar = slideBar,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexFieldStyle(),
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
        hexField: HexFieldStyle = hexFieldStyle(),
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
    @Composable
    public fun ringStyle(
        pickerSize: Dp = 200.dp,
        ringWidth: Dp = 10.dp,
        previewRadius: Dp = 80.dp,
        selectorColor: Color = Color.White,
        slideBar: SlideBarStyle = slideBarStyle(),
        swatchRow: SwatchRowStyle = swatchRowStyle(),
        hexTextStyle: TextStyle = hexTextStyle(),
    ): RingColorPickerStyle = ringStyle(
        pickerSize = pickerSize,
        ringWidth = ringWidth,
        previewRadius = previewRadius,
        selectorColor = selectorColor,
        slideBar = slideBar,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexFieldStyle(),
    )

    /** Style of [io.github.mihraiz.kswatch.pickers.SimpleRingColorPicker]. */
    @Composable
    public fun simpleRingStyle(
        pickerSize: Dp = 280.dp,
        colorWidth: Dp = 20.dp,
        swatchRow: SwatchRowStyle = swatchRowStyle(),
        hexTextStyle: TextStyle = hexTextStyle(),
        hexField: HexFieldStyle = hexFieldStyle(),
    ): SimpleRingColorPickerStyle = SimpleRingColorPickerStyle(
        pickerSize = pickerSize,
        colorWidth = colorWidth,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexField,
    )

    @Deprecated("Signature of 1.0.0, kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
    @Composable
    public fun simpleRingStyle(
        pickerSize: Dp = 280.dp,
        colorWidth: Dp = 20.dp,
        swatchRow: SwatchRowStyle = swatchRowStyle(),
        hexTextStyle: TextStyle = hexTextStyle(),
    ): SimpleRingColorPickerStyle = simpleRingStyle(
        pickerSize = pickerSize,
        colorWidth = colorWidth,
        swatchRow = swatchRow,
        hexTextStyle = hexTextStyle,
        hexField = hexFieldStyle(),
    )
}

private const val DefaultHexLabel = "Hex code"
private const val DefaultHexPlaceholder = "AARRGGBB"
private const val DefaultHexError = "Enter 6 or 8 hex digits"

// Shared instances, so two default ColorPickerLabels are equal and the pickers stay skippable.
private val DefaultIncrease: (String) -> String = { "Increase $it" }
private val DefaultDecrease: (String) -> String = { "Decrease $it" }
private val DefaultDescribeColor: (Color) -> String = { "#" + it.toHex() }
