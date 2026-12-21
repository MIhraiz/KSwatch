package io.github.mihraiz.kswatch.pickers

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.CircleColorPickerStyle
import io.github.mihraiz.kswatch.ColorPickerDefaults
import io.github.mihraiz.kswatch.ColorPickerLabels
import io.github.mihraiz.kswatch.ColorPickerState
import io.github.mihraiz.kswatch.HexFieldState
import io.github.mihraiz.kswatch.PickerChrome
import io.github.mihraiz.kswatch.RecentColorsState
import io.github.mihraiz.kswatch.data.Colors.gradientColors
import io.github.mihraiz.kswatch.ext.drawColorSelector
import io.github.mihraiz.kswatch.helper.Axis
import io.github.mihraiz.kswatch.helper.CircleCoords
import io.github.mihraiz.kswatch.helper.ContinuousBigStep
import io.github.mihraiz.kswatch.helper.ContinuousStep
import io.github.mihraiz.kswatch.helper.HueBigStep
import io.github.mihraiz.kswatch.helper.HueStep
import io.github.mihraiz.kswatch.helper.LocalRecompositionProbe
import io.github.mihraiz.kswatch.helper.PickerModel
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.TypedChange
import io.github.mihraiz.kswatch.helper.angleProgress
import io.github.mihraiz.kswatch.helper.circleCoordsOf
import io.github.mihraiz.kswatch.helper.pickGestures
import io.github.mihraiz.kswatch.helper.pickerArea
import io.github.mihraiz.kswatch.helper.pointOnCircle
import io.github.mihraiz.kswatch.helper.toColor
import io.github.mihraiz.kswatch.helper.wheelColor
import io.github.mihraiz.kswatch.rememberColorPickerState

/**
 * Color picker with a hue/saturation wheel, an optional brightness bar and an
 * optional alpha bar. [state] is the source of truth: the picker follows
 * external writes to [ColorPickerState.color] by repositioning its selector
 * and thumbs.
 *
 * @param state Holds the current color, see [rememberColorPickerState].
 * @param showBrightnessBar Sets the visibility of the brightness bar.
 * @param showAlphaBar Sets the visibility of the alpha bar.
 * @param lightCenter Changes the center of the wheel to white (true) or black (false).
 * @param style Appearance of the picker, see [ColorPickerDefaults.circleStyle].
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
public fun CircleColorPicker(
    modifier: Modifier = Modifier,
    state: ColorPickerState = rememberColorPickerState(),
    showBrightnessBar: Boolean = true,
    showAlphaBar: Boolean = true,
    lightCenter: Boolean = true,
    style: CircleColorPickerStyle = ColorPickerDefaults.circleStyle(),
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
    val model = remember(lightCenter) { PickerModel<CircleCoords>() }

    fun coords(): CircleCoords = model.resolve(state.color) { circleCoordsOf(it, lightCenter) }

    fun update(next: CircleCoords) {
        val color = next.toColor(lightCenter)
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
        Spacer(
            Modifier
                .aspectRatio(1f)
                .testTag(PickerTestTags.Canvas)
                .pickGestures(
                    onPick = { position, size ->
                        if (size.width == 0 || size.height == 0) return@pickGestures
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = minOf(size.width, size.height) / 2f
                        val length = (position - center).getDistance()
                        update(
                            coords().copy(
                                hue = angleProgress(position, center),
                                radiusProgress = 1f - (length / radius).coerceIn(0f, 1f),
                            )
                        )
                    },
                    onFinished = { finish() },
                )
                .pickerArea(
                    label = labels.colorArea,
                    stateDescription = { labels.describeColor(state.color) },
                    horizontal = Axis(
                        label = labels.hue,
                        value = { coords().hue },
                        onValue = { update(coords().copy(hue = it)) },
                        step = HueStep,
                        bigStep = HueBigStep,
                        wraps = true,
                    ),
                    vertical = Axis(
                        label = if (lightCenter) labels.saturation else labels.brightness,
                        value = { 1f - coords().radiusProgress },
                        onValue = { update(coords().copy(radiusProgress = 1f - it)) },
                        step = ContinuousStep,
                        bigStep = ContinuousBigStep,
                    ),
                    labels = labels,
                    onFinished = { finish() },
                    focused = focused,
                )
                .drawWithCache {
                    probe?.invoke("cache:canvas")
                    val radius = size.minDimension / 2f
                    val middle = Offset(size.width / 2f, size.height / 2f)
                    val sweep = Brush.sweepGradient(gradientColors, middle)
                    val fade = Brush.radialGradient(
                        listOf(if (lightCenter) Color.White else Color.Black, Color.Transparent),
                        middle,
                        radius,
                    )
                    onDrawBehind {
                        val c = coords()
                        drawCircle(sweep, radius, middle)
                        drawCircle(fade, radius, middle)
                        drawColorSelector(
                            c.wheelColor(lightCenter),
                            pointOnCircle(middle, (1f - c.radiusProgress) * radius, c.hue),
                            style.selectorColor,
                            focused = focused.value,
                        )
                    }
                }
        )
        if (showBrightnessBar) {
            Spacer(Modifier.height(16.dp))
            ColorSlideBar(
                label = if (lightCenter) labels.brightness else labels.saturation,
                colors = { listOf(if (lightCenter) Color.Black else Color.White, coords().wheelColor(lightCenter)) },
                progress = { coords().bar },
                style = style.slideBar,
                onProgressChange = { update(coords().copy(bar = it)) },
                onDragEnd = { finish() },
                modifier = Modifier.testTag(PickerTestTags.BrightnessBar),
            )
        }
        if (showAlphaBar) {
            Spacer(Modifier.height(16.dp))
            ColorSlideBar(
                label = labels.alpha,
                colors = { listOf(Color.Transparent, coords().wheelColor(lightCenter)) },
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
public fun CircleColorPicker(
    modifier: Modifier = Modifier,
    state: ColorPickerState = rememberColorPickerState(),
    showBrightnessBar: Boolean = true,
    showAlphaBar: Boolean = true,
    lightCenter: Boolean = true,
    style: CircleColorPickerStyle = ColorPickerDefaults.circleStyle(),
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
    CircleColorPicker(
        modifier = modifier,
        state = state,
        showBrightnessBar = showBrightnessBar,
        showAlphaBar = showAlphaBar,
        lightCenter = lightCenter,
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
