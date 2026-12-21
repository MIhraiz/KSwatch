package io.github.mihraiz.kswatch

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Text for accessibility services. Only the texts of the hex code field are displayed too: [hexField],
 * [hexPlaceholder] and [hexError].
 *
 * Create one with [ColorPickerDefaults.labels]. The library ships English defaults only; pass
 * strings from your own resources to localize them.
 *
 * @property colorArea Name of the two-dimensional color area of a picker.
 * @property hue Name of the hue control.
 * @property saturation Name of the saturation control.
 * @property brightness Name of the brightness control.
 * @property alpha Name of the opacity control.
 * @property selectedColor Name of the preview swatch.
 * @property increase Label of the action that increases a channel, given the channel's name.
 * @property decrease Label of the action that decreases a channel, given the channel's name.
 * @property hexField Label of the hex code field, which is also its name. An empty string leaves the field
 *   without a label and a name.
 * @property hexPlaceholder Placeholder of the hex code field, shown while it has the focus and is empty. An
 *   empty string hides it.
 * @property hexError Error of the hex code field, announced and shown below it when the text is not a
 *   complete code. An empty string hides the message.
 * @property describeColor Text announced for a color: the color area's state and every swatch.
 */
@Immutable
public class ColorPickerLabels internal constructor(
    public val colorArea: String,
    public val hue: String,
    public val saturation: String,
    public val brightness: String,
    public val alpha: String,
    public val selectedColor: String,
    public val increase: (channel: String) -> String,
    public val decrease: (channel: String) -> String,
    public val hexField: String,
    public val hexPlaceholder: String,
    public val hexError: String,
    public val describeColor: (Color) -> String,
) {
    /** Returns a copy with the given properties replaced. */
    public fun copy(
        colorArea: String = this.colorArea,
        hue: String = this.hue,
        saturation: String = this.saturation,
        brightness: String = this.brightness,
        alpha: String = this.alpha,
        selectedColor: String = this.selectedColor,
        increase: (channel: String) -> String = this.increase,
        decrease: (channel: String) -> String = this.decrease,
        hexField: String = this.hexField,
        hexPlaceholder: String = this.hexPlaceholder,
        hexError: String = this.hexError,
        describeColor: (Color) -> String = this.describeColor,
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
    public fun copy(
        colorArea: String = this.colorArea,
        hue: String = this.hue,
        saturation: String = this.saturation,
        brightness: String = this.brightness,
        alpha: String = this.alpha,
        selectedColor: String = this.selectedColor,
        increase: (channel: String) -> String = this.increase,
        decrease: (channel: String) -> String = this.decrease,
        describeColor: (Color) -> String = this.describeColor,
    ): ColorPickerLabels = copy(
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

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ColorPickerLabels) return false
        return colorArea == other.colorArea &&
            hue == other.hue &&
            saturation == other.saturation &&
            brightness == other.brightness &&
            alpha == other.alpha &&
            selectedColor == other.selectedColor &&
            increase == other.increase &&
            decrease == other.decrease &&
            hexField == other.hexField &&
            hexPlaceholder == other.hexPlaceholder &&
            hexError == other.hexError &&
            describeColor == other.describeColor
    }

    override fun hashCode(): Int {
        var result = colorArea.hashCode()
        result = 31 * result + hue.hashCode()
        result = 31 * result + saturation.hashCode()
        result = 31 * result + brightness.hashCode()
        result = 31 * result + alpha.hashCode()
        result = 31 * result + selectedColor.hashCode()
        result = 31 * result + increase.hashCode()
        result = 31 * result + decrease.hashCode()
        result = 31 * result + hexField.hashCode()
        result = 31 * result + hexPlaceholder.hashCode()
        result = 31 * result + hexError.hashCode()
        result = 31 * result + describeColor.hashCode()
        return result
    }

    override fun toString(): String =
        "ColorPickerLabels(colorArea=$colorArea, hue=$hue, saturation=$saturation, brightness=$brightness, " +
            "alpha=$alpha, selectedColor=$selectedColor, increase=$increase, decrease=$decrease, " +
            "hexField=$hexField, hexPlaceholder=$hexPlaceholder, hexError=$hexError, describeColor=$describeColor)"
}
