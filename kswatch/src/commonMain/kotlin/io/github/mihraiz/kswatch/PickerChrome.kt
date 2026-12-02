package io.github.mihraiz.kswatch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.ext.toHex
import io.github.mihraiz.kswatch.ext.transparentBackground
import io.github.mihraiz.kswatch.helper.LocalRecompositionProbe
import io.github.mihraiz.kswatch.helper.PickerTestTags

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
    hexTextStyle: TextStyle,
    onColorChanged: ((Color) -> Unit)?,
    onColorChangeFinished: (() -> Unit)?,
    labels: ColorPickerLabels,
) {
    LocalRecompositionProbe.current?.invoke("chrome")
    val onSwatchClick: (Color) -> Unit = { color ->
        if (color != state.color) {
            state.color = color
            onColorChanged?.invoke(color)
        }
        onColorChangeFinished?.invoke()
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
            PreviewRow(state, swatchRow, hexTextStyle, labels)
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

@Composable
private fun PreviewRow(
    state: ColorPickerState,
    swatchRow: SwatchRowStyle,
    hexTextStyle: TextStyle,
    labels: ColorPickerLabels,
) {
    LocalRecompositionProbe.current?.invoke("preview")
    val shape = RoundedCornerShape(50)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(
            Modifier
                .size(width = 50.dp, height = 30.dp)
                .clip(shape)
                .border(swatchRow.borderWidth, swatchRow.borderColor, shape)
                .transparentBackground(verticalBoxesAmount = 4)
                .drawBehind { drawRect(state.color) }
                .semantics { contentDescription = labels.selectedColor }
                .testTag(PickerTestTags.PreviewSwatch)
        )
        HexReadout(state, hexTextStyle)
    }
}

/** The only composable in the library that reads state.color during composition. */
@Composable
private fun HexReadout(state: ColorPickerState, style: TextStyle) {
    LocalRecompositionProbe.current?.invoke("hex")
    Text(text = "#" + state.color.toHex(), style = style, modifier = Modifier.testTag(PickerTestTags.Hex))
}
