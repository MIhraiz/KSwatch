package io.github.mihraiz.kswatch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import io.github.mihraiz.kswatch.ext.transparentBackground
import io.github.mihraiz.kswatch.helper.LocalRecompositionProbe
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.TypedChange

@Composable
internal fun PickerChrome(
    state: ColorPickerState,
    palette: List<Color>,
    paletteLabel: String,
    recentColorsState: RecentColorsState?,
    recentColorsLabel: String,
    showPreview: Boolean,
    confirmLabel: String,
    onConfirm: ((Color) -> Unit)?,
    swatchRow: SwatchRowStyle,
    hexField: @Composable (HexFieldState) -> Unit,
    onColorChanged: ((Color) -> Unit)?,
    onColorChangeFinished: () -> Unit,
    labels: ColorPickerLabels,
    typedChange: TypedChange,
) {
    LocalRecompositionProbe.current?.invoke("chrome")
    val onSwatchClick: (Color) -> Unit = { color ->
        if (color != state.color) {
            state.color = color
            onColorChanged?.invoke(color)
        }
        onColorChangeFinished()
    }
    Column(Modifier.fillMaxWidth()) {
        if (palette.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            SwatchSection(paletteLabel, palette, swatchRow, PickerTestTags.Palette, labels, onSwatchClick)
        }
        if (recentColorsState != null) {
            RecentsSection(recentColorsState, recentColorsLabel, swatchRow, labels, onSwatchClick)
        }
        if (showPreview) {
            Spacer(Modifier.height(16.dp))
            PreviewRow(state, swatchRow, labels) {
                HexFieldHost(state, typedChange, onColorChanged, onColorChangeFinished, hexField)
            }
        }
        if (onConfirm != null) {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = {
                    val color = state.color
                    recentColorsState?.add(color)
                    onConfirm(color)
                },
                modifier = Modifier.fillMaxWidth().testTag(PickerTestTags.Confirm),
                shape = RoundedCornerShape(50),
            ) { Text(text = confirmLabel) }
        }
    }
}

/** Own restart scope: only this recomposes when the recents list changes. */
@Composable
private fun RecentsSection(
    recentColorsState: RecentColorsState,
    label: String,
    style: SwatchRowStyle,
    labels: ColorPickerLabels,
    onSwatchClick: (Color) -> Unit,
) {
    LocalRecompositionProbe.current?.invoke("recents")
    val colors = recentColorsState.colors
    if (colors.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        SwatchSection(label, colors, style, PickerTestTags.Recents, labels, onSwatchClick)
    }
}

@Composable
private fun SwatchSection(
    label: String,
    colors: List<Color>,
    style: SwatchRowStyle,
    tag: String,
    labels: ColorPickerLabels,
    onSwatchClick: (Color) -> Unit,
) {
    LocalRecompositionProbe.current?.invoke("swatches")
    Column(Modifier.fillMaxWidth().testTag(tag)) {
        if (label.isNotEmpty()) {
            Text(text = label, style = style.labelTextStyle, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(4.dp))
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(style.spacing),
            verticalArrangement = Arrangement.spacedBy(style.spacing),
        ) {
            colors.forEachIndexed { index, color ->
                // The layout cell grows to the minimum touch target; the drawn swatch keeps style.size.
                Box(
                    Modifier
                        .minimumInteractiveComponentSize()
                        .size(style.size)
                        .clip(style.shape)
                        .border(style.borderWidth, style.borderColor, style.shape)
                        .transparentBackground(verticalBoxesAmount = 4)
                        .background(color)
                        .clickable(role = Role.Button) { onSwatchClick(color) }
                        .semantics { contentDescription = labels.describeColor(color) }
                        .testTag("${tag}_$index")
                )
            }
        }
    }
}

/** The preview swatch and the hex field. The 42 dp swatch is vertically centered on the outlined box of the field. */
@Composable
private fun PreviewRow(
    state: ColorPickerState,
    swatchRow: SwatchRowStyle,
    labels: ColorPickerLabels,
    hexField: @Composable () -> Unit,
) {
    LocalRecompositionProbe.current?.invoke("preview")
    Layout(
        content = {
            Spacer(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .border(swatchRow.borderWidth, swatchRow.borderColor, CircleShape)
                    .transparentBackground(verticalBoxesAmount = 4)
                    .drawBehind { drawRect(state.color) }
                    .semantics { contentDescription = labels.selectedColor }
                    .testTag(PickerTestTags.PreviewSwatch)
            )
            Box { hexField() }
        },
    ) { (swatchMeasurable, fieldMeasurable), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val swatch = swatchMeasurable.measure(loose)
        val fieldX = swatch.width + 16.dp.roundToPx()
        val field = fieldMeasurable.measure(loose.offset(horizontal = -fieldX))
        // A custom field without the line is centered as a whole.
        val fieldCenter = field[HexInputCenter].takeIf { it != AlignmentLine.Unspecified } ?: (field.height / 2)
        val center = maxOf(swatch.height / 2, fieldCenter)
        val swatchY = center - swatch.height / 2
        val fieldY = center - fieldCenter
        layout(
            width = constraints.constrainWidth(fieldX + field.width),
            height = constraints.constrainHeight(maxOf(swatchY + swatch.height, fieldY + field.height)),
        ) {
            swatch.placeRelative(0, swatchY)
            field.placeRelative(fieldX, fieldY)
        }
    }
}
