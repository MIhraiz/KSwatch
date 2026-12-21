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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.ColorPickerDefaults
import io.github.mihraiz.kswatch.ColorPickerLabels
import io.github.mihraiz.kswatch.ColorPickerState
import io.github.mihraiz.kswatch.HexFieldState
import io.github.mihraiz.kswatch.PickerChrome
import io.github.mihraiz.kswatch.RecentColorsState
import io.github.mihraiz.kswatch.RingColorPickerStyle
import io.github.mihraiz.kswatch.data.Colors.gradientColors
import io.github.mihraiz.kswatch.ext.drawColorSelector
import io.github.mihraiz.kswatch.helper.Axis
import io.github.mihraiz.kswatch.helper.HueBigStep
import io.github.mihraiz.kswatch.helper.HueStep
import io.github.mihraiz.kswatch.helper.LocalRecompositionProbe
import io.github.mihraiz.kswatch.helper.PickerModel
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.TypedChange
import io.github.mihraiz.kswatch.helper.RingCoords
import io.github.mihraiz.kswatch.helper.angleProgress
import io.github.mihraiz.kswatch.helper.canvasScale
import io.github.mihraiz.kswatch.helper.hueColor
import io.github.mihraiz.kswatch.helper.lightColor
import io.github.mihraiz.kswatch.helper.opaqueColor
import io.github.mihraiz.kswatch.helper.pickGestures
import io.github.mihraiz.kswatch.helper.pickerSlider
import io.github.mihraiz.kswatch.helper.pointOnCircle
import io.github.mihraiz.kswatch.helper.ringCoordsOf
import io.github.mihraiz.kswatch.helper.toColor
import io.github.mihraiz.kswatch.rememberColorPickerState

private val PreviewGap = 4.dp

/**
 * Color picker with a hue ring, an optional center preview and optional
 * lightness, darkness and alpha bars. [state] is the source of truth: the
 * picker follows external writes to [ColorPickerState.color] by repositioning
 * its selector and thumbs.
 *
 * @param state Holds the current color, see [rememberColorPickerState].
 * @param showLightnessBar Sets the visibility of the lightness bar.
 * @param showDarknessBar Sets the visibility of the darkness bar.
 * @param showAlphaBar Sets the visibility of the alpha bar.
 * @param showColorPreview Sets the visibility of the center color preview.
 * @param style Appearance of the picker, see [ColorPickerDefaults.ringStyle].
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
public fun RingColorPicker(
    modifier: Modifier = Modifier,
    state: ColorPickerState = rememberColorPickerState(),
    showLightnessBar: Boolean = true,
    showDarknessBar: Boolean = true,
    showAlphaBar: Boolean = true,
    showColorPreview: Boolean = true,
    style: RingColorPickerStyle = ColorPickerDefaults.ringStyle(),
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
    val model = remember { PickerModel<RingCoords>() }

    fun coords(): RingCoords = model.resolve(state.color, ::ringCoordsOf)

    fun update(next: RingCoords) {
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
        Spacer(
            Modifier
                .aspectRatio(1f)
                .testTag(PickerTestTags.Canvas)
                .pickGestures(
                    onPick = { position, size ->
                        if (size.width == 0 || size.height == 0) return@pickGestures
                        update(coords().copy(hue = angleProgress(position, Offset(size.width / 2f, size.height / 2f))))
                    },
                    onFinished = { finish() },
                )
                .pickerSlider(
                    axis = Axis(
                        label = labels.hue,
                        value = { coords().hue },
                        onValue = { update(coords().copy(hue = it)) },
                        step = HueStep,
                        bigStep = HueBigStep,
                        wraps = true,
                    ),
                    displayMax = 360f,
                    onFinished = { finish() },
                    focused = focused,
                )
                .drawWithCache {
                    probe?.invoke("cache:canvas")
                    val scale = canvasScale(size.minDimension, style.pickerSize.toPx())
                    val ringWidth = style.ringWidth.toPx() * scale
                    val ringRadius = size.minDimension / 2f - ringWidth / 2f
                    val middle = Offset(size.width / 2f, size.height / 2f)
                    val sweep = Brush.sweepGradient(gradientColors, middle)
                    val previewRadius = minOf(
                        style.previewRadius.toPx() * scale,
                        ringRadius - ringWidth / 2f - PreviewGap.toPx(),
                    ).coerceAtLeast(0f)
                    onDrawBehind {
                        val c = coords()
                        drawCircle(sweep, ringRadius, middle, style = Stroke(ringWidth))
                        if (showColorPreview) drawCircle(state.color, previewRadius, middle)
                        drawColorSelector(hueColor(c.hue), pointOnCircle(middle, ringRadius, c.hue), style.selectorColor, focused = focused.value)
                    }
                }
        )
        if (showLightnessBar) {
            Spacer(Modifier.height(16.dp))
            ColorSlideBar(
                label = labels.saturation,
                colors = { listOf(Color.White, hueColor(coords().hue)) },
                progress = { coords().lightness },
                style = style.slideBar,
                onProgressChange = { update(coords().copy(lightness = it)) },
                onDragEnd = { finish() },
                modifier = Modifier.testTag(PickerTestTags.LightnessBar),
            )
        }
        if (showDarknessBar) {
            Spacer(Modifier.height(16.dp))
            ColorSlideBar(
                label = labels.brightness,
                colors = { listOf(Color.Black, coords().lightColor()) },
                progress = { coords().darkness },
                style = style.slideBar,
                onProgressChange = { update(coords().copy(darkness = it)) },
                onDragEnd = { finish() },
                modifier = Modifier.testTag(PickerTestTags.DarknessBar),
            )
        }
        if (showAlphaBar) {
            Spacer(Modifier.height(16.dp))
            ColorSlideBar(
                label = labels.alpha,
                colors = { listOf(Color.Transparent, coords().opaqueColor()) },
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
public fun RingColorPicker(
    modifier: Modifier = Modifier,
    state: ColorPickerState = rememberColorPickerState(),
    showLightnessBar: Boolean = true,
    showDarknessBar: Boolean = true,
    showAlphaBar: Boolean = true,
    showColorPreview: Boolean = true,
    style: RingColorPickerStyle = ColorPickerDefaults.ringStyle(),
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
    RingColorPicker(
        modifier = modifier,
        state = state,
        showLightnessBar = showLightnessBar,
        showDarknessBar = showDarknessBar,
        showAlphaBar = showAlphaBar,
        showColorPreview = showColorPreview,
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
