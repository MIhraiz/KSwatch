package io.github.mihraiz.kswatch.pickers

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.ColorPickerDefaults
import io.github.mihraiz.kswatch.ColorPickerLabels
import io.github.mihraiz.kswatch.ColorPickerState
import io.github.mihraiz.kswatch.HexFieldState
import io.github.mihraiz.kswatch.PickerChrome
import io.github.mihraiz.kswatch.RecentColorsState
import io.github.mihraiz.kswatch.SimpleRingColorPickerStyle
import io.github.mihraiz.kswatch.helper.Axis
import io.github.mihraiz.kswatch.helper.LocalRecompositionProbe
import io.github.mihraiz.kswatch.helper.PickerModel
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.TypedChange
import io.github.mihraiz.kswatch.helper.SimpleRingGeometry
import io.github.mihraiz.kswatch.helper.angleProgress
import io.github.mihraiz.kswatch.helper.canvasScale
import io.github.mihraiz.kswatch.helper.pickGestures
import io.github.mihraiz.kswatch.helper.pickerArea
import io.github.mihraiz.kswatch.helper.simpleRingCellOf
import io.github.mihraiz.kswatch.helper.simpleRingColorAt
import io.github.mihraiz.kswatch.rememberColorPickerState
import kotlin.math.roundToInt

internal val SelectExtraWidth = 4.dp

/**
 * Color picker with concentric hue tracks split into sectors. It offers a fixed
 * choice of colors, so a seeded color snaps to the nearest representable sector;
 * saturation below 1 and alpha cannot be represented. [state] is the source of
 * truth: the picker follows external writes to [ColorPickerState.color]. When the tracks
 * do not fit the picker size at the configured track width, they are made narrower.
 *
 * @param state Holds the current color, see [rememberColorPickerState].
 * @param tracksCount Amount of the tracks.
 * @param sectorsCount Amount of the sectors for each track.
 * @param style Appearance of the picker, see [ColorPickerDefaults.simpleRingStyle].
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
public fun SimpleRingColorPicker(
    modifier: Modifier = Modifier,
    state: ColorPickerState = rememberColorPickerState(),
    tracksCount: Int = 5,
    sectorsCount: Int = 24,
    style: SimpleRingColorPickerStyle = ColorPickerDefaults.simpleRingStyle(),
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
    require(tracksCount > 0 && sectorsCount > 0) { "tracksCount and sectorsCount must be positive" }
    val colorWidthPx = with(LocalDensity.current) { style.colorWidth.toPx() }
    val pickerSizePx = with(LocalDensity.current) { style.pickerSize.toPx() }
    val selectExtraPx = with(LocalDensity.current) { SelectExtraWidth.toPx() }
    val probe = LocalRecompositionProbe.current
    probe?.invoke("picker")
    val model = remember(tracksCount, sectorsCount) { PickerModel<IntOffset>() }
    val cellColors = remember(tracksCount, sectorsCount) {
        List(tracksCount) { t -> List(sectorsCount) { s -> simpleRingColorAt(s, t, sectorsCount, tracksCount) } }
    }

    fun cell(): IntOffset = model.resolve(state.color) { simpleRingCellOf(it, sectorsCount, tracksCount) }

    fun update(next: IntOffset) {
        val color = simpleRingColorAt(next.x, next.y, sectorsCount, tracksCount)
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
                        val g = simpleRingGeometry(
                            minOf(size.width, size.height).toFloat(), colorWidthPx, pickerSizePx, selectExtraPx,
                            tracksCount, sectorsCount,
                        )
                        val center = Offset(size.width / 2f, size.height / 2f)
                        update(
                            IntOffset(
                                g.sectorAt(angleProgress(position, center)),
                                g.trackAt((position - center).getDistance()),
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
                        value = { cell().x / sectorsCount.toFloat() },
                        onValue = { update(IntOffset((it * sectorsCount).roundToInt() % sectorsCount, cell().y)) },
                        step = 1f / sectorsCount,
                        bigStep = 1f / sectorsCount,
                        wraps = true,
                    ),
                    vertical = if (tracksCount == 1) {
                        Axis(label = labels.brightness, value = { 1f }, onValue = {}, step = 0f, bigStep = 0f)
                    } else {
                        Axis(
                            label = labels.brightness,
                            value = { 1f - cell().y / (tracksCount - 1).toFloat() },
                            onValue = { update(IntOffset(cell().x, ((1f - it) * (tracksCount - 1)).roundToInt())) },
                            step = 1f / (tracksCount - 1),
                            bigStep = 1f / (tracksCount - 1),
                        )
                    },
                    labels = labels,
                    onFinished = { finish() },
                    focused = focused,
                )
                .drawWithCache {
                    probe?.invoke("cache:canvas")
                    val g = simpleRingGeometry(
                        size.minDimension, colorWidthPx, pickerSizePx, selectExtraPx, tracksCount, sectorsCount,
                    )
                    val middle = Offset(size.width / 2f, size.height / 2f)
                    val topLefts = List(tracksCount) { track ->
                        Offset(middle.x - g.radius + g.inset(track), middle.y - g.radius + g.inset(track))
                    }
                    val arcSizes = List(tracksCount) { track ->
                        Size(2 * (g.radius - g.inset(track)), 2 * (g.radius - g.inset(track)))
                    }
                    val trackStroke = Stroke(g.colorWidth)
                    val selectStroke = Stroke(g.selectWidth, cap = StrokeCap.Square)
                    val focusDarkStroke = Stroke(g.selectWidth + 8.dp.toPx(), cap = StrokeCap.Square)
                    val focusLightStroke = Stroke(g.selectWidth + 4.dp.toPx(), cap = StrokeCap.Square)
                    onDrawBehind {
                        repeat(tracksCount) { track ->
                            repeat(sectorsCount) { sector ->
                                drawArc(
                                    cellColors[track][sector],
                                    sector * g.sweep,
                                    g.sweep,
                                    false,
                                    topLeft = topLefts[track],
                                    size = arcSizes[track],
                                    style = trackStroke,
                                )
                            }
                        }
                        val selected = cell()
                        if (focused.value) {
                            drawArc(
                                Color.Black, selected.x * g.sweep, g.sweep, false,
                                topLeft = topLefts[selected.y], size = arcSizes[selected.y], style = focusDarkStroke,
                            )
                            drawArc(
                                Color.White, selected.x * g.sweep, g.sweep, false,
                                topLeft = topLefts[selected.y], size = arcSizes[selected.y], style = focusLightStroke,
                            )
                        }
                        drawArc(
                            cellColors[selected.y][selected.x],
                            selected.x * g.sweep,
                            g.sweep,
                            false,
                            topLeft = topLefts[selected.y],
                            size = arcSizes[selected.y],
                            style = selectStroke,
                        )
                    }
                }
        )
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
public fun SimpleRingColorPicker(
    modifier: Modifier = Modifier,
    state: ColorPickerState = rememberColorPickerState(),
    tracksCount: Int = 5,
    sectorsCount: Int = 24,
    style: SimpleRingColorPickerStyle = ColorPickerDefaults.simpleRingStyle(),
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
    SimpleRingColorPicker(
        modifier = modifier,
        state = state,
        tracksCount = tracksCount,
        sectorsCount = sectorsCount,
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

/**
 * Geometry of a canvas whose shorter side is [minSidePx], shared by the gesture and the drawing.
 * The style's track width is given for [pickerSizePx] and scales with the laid-out canvas.
 */
private fun simpleRingGeometry(
    minSidePx: Float,
    colorWidthPx: Float,
    pickerSizePx: Float,
    selectExtraPx: Float,
    tracksCount: Int,
    sectorsCount: Int,
): SimpleRingGeometry = SimpleRingGeometry.of(
    minSidePx / 2f,
    colorWidthPx * canvasScale(minSidePx, pickerSizePx),
    selectExtraPx,
    tracksCount,
    sectorsCount,
)
