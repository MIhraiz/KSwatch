package io.github.mihraiz.kswatch.pickers

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.ClassicColorPickerStyle
import io.github.mihraiz.kswatch.ColorPickerDefaults
import io.github.mihraiz.kswatch.ColorPickerLabels
import io.github.mihraiz.kswatch.ColorPickerState
import io.github.mihraiz.kswatch.HexFieldState
import io.github.mihraiz.kswatch.PickerChrome
import io.github.mihraiz.kswatch.RecentColorsState
import io.github.mihraiz.kswatch.data.Colors.gradientColors
import io.github.mihraiz.kswatch.ext.drawColorSelector
import io.github.mihraiz.kswatch.helper.Axis
import io.github.mihraiz.kswatch.helper.ClassicCoords
import io.github.mihraiz.kswatch.helper.ContinuousBigStep
import io.github.mihraiz.kswatch.helper.ContinuousStep
import io.github.mihraiz.kswatch.helper.HueBigStep
import io.github.mihraiz.kswatch.helper.HueStep
import io.github.mihraiz.kswatch.helper.pickerArea
import io.github.mihraiz.kswatch.helper.LocalRecompositionProbe
import io.github.mihraiz.kswatch.helper.PickerModel
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.TypedChange
import io.github.mihraiz.kswatch.helper.classicCoordsOf
import io.github.mihraiz.kswatch.helper.hueColor
import io.github.mihraiz.kswatch.helper.pickGestures
import io.github.mihraiz.kswatch.helper.toColor
import io.github.mihraiz.kswatch.rememberColorPickerState

/**
 * Color picker with a square saturation/value area, a hue bar and an optional
 * alpha bar. [state] is the source of truth: the picker follows external writes
 * to [ColorPickerState.color] by repositioning its selector and thumbs.
 *
 * @param state Holds the current color, see [rememberColorPickerState].
 * @param showAlphaBar Sets the visibility of the alpha bar.
 * @param style Appearance of the picker, see [ColorPickerDefaults.classicStyle].
 * @param labels Text for accessibility services and the hex field, see [ColorPickerDefaults.labels].
 * @param palette Recommended colors shown as tappable swatches. Hidden when empty.
 * @param paletteLabel Label above the palette row. Empty string hides the label.
 * @param recentColorsState Recently used colors. Row hidden when null.
 * @param recentColorsLabel Label above the recents row. Empty string hides the label.
 * @param showPreview Sets the visibility of the swatch and the editable hex code.
 * @param hexField Field for the hex code next to the preview swatch, given its [HexFieldState]. By default
 *   [ColorPickerDefaults.HexField] with the texts of [labels] and the styles of [style].
 * @param confirmLabel Text of the confirm button.
 * @param onConfirm When set, a confirm button is shown and runs with the picked color.
 * @param onColorChanged Runs on every color change made through the picker, also by typing a hex code.
 * @param onColorChangeFinished Runs when a drag or tap on the picker, a bar or a swatch ends, and on Enter in the
 *   hex field or on leaving it when typing changed the color.
 */
@Composable
public fun ClassicColorPicker(
    modifier: Modifier = Modifier,
    state: ColorPickerState = rememberColorPickerState(),
    showAlphaBar: Boolean = true,
    style: ClassicColorPickerStyle = ColorPickerDefaults.classicStyle(),
    labels: ColorPickerLabels = ColorPickerDefaults.labels(),
    palette: List<Color> = emptyList(),
    paletteLabel: String = "Colors",
    recentColorsState: RecentColorsState? = null,
    recentColorsLabel: String = "Recent",
    showPreview: Boolean = true,
    hexField: @Composable (HexFieldState) -> Unit = { hexFieldState ->
        ColorPickerDefaults.HexField(
            state = hexFieldState,
            label = labels.hexField,
            placeholder = labels.hexPlaceholder,
            errorMessage = labels.hexError,
            style = style.hexField,
            textStyle = style.hexTextStyle,
        )
    },
    confirmLabel: String = "Select",
    onConfirm: ((Color) -> Unit)? = null,
    onColorChanged: ((Color) -> Unit)? = null,
    onColorChangeFinished: (() -> Unit)? = null,
) {
    val probe = LocalRecompositionProbe.current
    probe?.invoke("picker")
    val model = remember { PickerModel<ClassicCoords>() }

    fun coords(): ClassicCoords = model.resolve(state.color, ::classicCoordsOf)

    fun update(next: ClassicCoords) {
        val color = next.toColor()
        model.commit(color, next)
        if (color != state.color) {
            state.color = color
            onColorChanged?.invoke(color)
        }
    }

    val typedChange = remember { TypedChange() }

    fun finish() {
        typedChange.pending = false
        onColorChangeFinished?.invoke()
    }

    val focused = remember { mutableStateOf(false) }
    Column(modifier = modifier.width(style.pickerSize), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.aspectRatio(1f).testTag(PickerTestTags.Canvas).pickGestures(
                onPick = { position, size ->
                    if (size.width == 0 || size.height == 0) return@pickGestures
                    update(
                        coords().copy(
                            saturation = (position.x / size.width).coerceIn(0f, 1f),
                            value = 1f - (position.y / size.height).coerceIn(0f, 1f),
                        )
                    )
                },
                onFinished = { finish() },
            ).pickerArea(
                label = labels.colorArea,
                stateDescription = { labels.describeColor(state.color) },
                horizontal = Axis(
                    label = labels.saturation,
                    value = { coords().saturation },
                    onValue = { update(coords().copy(saturation = it)) },
                    step = ContinuousStep,
                    bigStep = ContinuousBigStep,
                ),
                vertical = Axis(
                    label = labels.brightness,
                    value = { coords().value },
                    onValue = { update(coords().copy(value = it)) },
                    step = ContinuousStep,
                    bigStep = ContinuousBigStep,
                ),
                labels = labels,
                onFinished = { finish() },
                focused = focused,
            )
        ) {
            Spacer(
                Modifier.fillMaxSize().clip(style.pickerShape).drawWithCache {
                    probe?.invoke("cache:canvas")
                    val vertical = Brush.verticalGradient(listOf(Color.Transparent, Color.Black))
                    var lastHue = Float.NaN
                    var horizontal: Brush? = null
                    onDrawBehind {
                        val hue = coords().hue
                        if (hue != lastHue) {
                            horizontal = Brush.horizontalGradient(listOf(Color.White, hueColor(hue)))
                            lastHue = hue
                        }
                        drawRect(horizontal!!)
                        drawRect(vertical)
                    }
                }
            )
            Spacer(
                Modifier.fillMaxSize().drawBehind {
                    val c = coords()
                    drawColorSelector(
                        state.color.copy(alpha = 1f),
                        Offset(size.width * c.saturation, size.height * (1f - c.value)),
                        style.selectorColor,
                        focused = focused.value,
                    )
                }
            )
        }
        Spacer(Modifier.height(16.dp))
        ColorSlideBar(
            label = labels.hue,
            colors = { gradientColors },
            progress = { coords().hue },
            style = style.slideBar,
            onProgressChange = { update(coords().copy(hue = it)) },
            onDragEnd = { finish() },
            modifier = Modifier.testTag(PickerTestTags.HueBar),
            displayMax = 360f,
            step = HueStep,
            bigStep = HueBigStep,
        )
        if (showAlphaBar) {
            Spacer(Modifier.height(16.dp))
            ColorSlideBar(
                label = labels.alpha,
                colors = { listOf(Color.Transparent, hueColor(coords().hue)) },
                progress = { coords().alpha },
                style = style.slideBar,
                onProgressChange = { update(coords().copy(alpha = it)) },
                onDragEnd = { finish() },
                modifier = Modifier.testTag(PickerTestTags.AlphaBar),
            )
        }
        PickerChrome(
            state = state, palette = palette, paletteLabel = paletteLabel,
            recentColorsState = recentColorsState, recentColorsLabel = recentColorsLabel,
            showPreview = showPreview, confirmLabel = confirmLabel, onConfirm = onConfirm,
            swatchRow = style.swatchRow, hexField = hexField,
            onColorChanged = onColorChanged, onColorChangeFinished = { finish() },
            labels = labels, typedChange = typedChange,
        )
    }
}

@Deprecated("Signature of 1.0.0, kept for binary compatibility.", level = DeprecationLevel.HIDDEN)
@Composable
public fun ClassicColorPicker(
    modifier: Modifier = Modifier,
    state: ColorPickerState = rememberColorPickerState(),
    showAlphaBar: Boolean = true,
    style: ClassicColorPickerStyle = ColorPickerDefaults.classicStyle(),
    labels: ColorPickerLabels = ColorPickerDefaults.labels(),
    palette: List<Color> = emptyList(),
    paletteLabel: String = "Colors",
    recentColorsState: RecentColorsState? = null,
    recentColorsLabel: String = "Recent",
    showPreview: Boolean = true,
    confirmLabel: String = "Select",
    onConfirm: ((Color) -> Unit)? = null,
    onColorChanged: ((Color) -> Unit)? = null,
    onColorChangeFinished: (() -> Unit)? = null,
) {
    ClassicColorPicker(
        modifier = modifier,
        state = state,
        showAlphaBar = showAlphaBar,
        style = style,
        labels = labels,
        palette = palette,
        paletteLabel = paletteLabel,
        recentColorsState = recentColorsState,
        recentColorsLabel = recentColorsLabel,
        showPreview = showPreview,
        confirmLabel = confirmLabel,
        onConfirm = onConfirm,
        onColorChanged = onColorChanged,
        onColorChangeFinished = onColorChangeFinished,
    )
}
