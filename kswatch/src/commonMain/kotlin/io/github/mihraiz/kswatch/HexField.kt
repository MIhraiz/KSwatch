package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.helper.LocalRecompositionProbe
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.TypedChange

/** Vertical center of the outlined box, without the message below it. */
internal val HexInputCenter = HorizontalAlignmentLine(::minOf)

/**
 * Runs the `hexField` slot of a picker and does everything that must not depend on the field in it:
 * text and color stay in step, the error follows its pause, and the change ends when the focus
 * leaves the slot or the slot leaves the composition.
 */
@Composable
internal fun HexFieldHost(
    state: ColorPickerState,
    typedChange: TypedChange,
    onColorChanged: ((Color) -> Unit)?,
    onColorChangeFinished: () -> Unit,
    hexField: @Composable (HexFieldState) -> Unit,
) {
    // Reading the color here would recompose the slot with every color change.
    val hexState = remember(state) { Snapshot.withoutReadObservation { HexFieldState(state, typedChange) } }
    SideEffect {
        hexState.onColorChanged = onColorChanged
        hexState.onColorChangeFinished = onColorChangeFinished
    }
    HexFieldSync(state, hexState)
    // A container can close while the field is in use.
    DisposableEffect(hexState) { onDispose { hexState.finish() } }
    Box(
        Modifier.onFocusChanged {
            hexState.hasFocus = it.hasFocus
            if (!it.hasFocus) hexState.finish()
        }
    ) { hexField(hexState) }
}

/**
 * The only composable in the library that reads state.color during composition. It has no UI, so a
 * color change recomposes nothing else.
 */
@Composable
private fun HexFieldSync(state: ColorPickerState, hexState: HexFieldState) {
    LocalRecompositionProbe.current?.invoke("hex")
    state.color // Subscribes, the value is read in sync().
    val text = hexState.textFieldState.text.toString()
    SideEffect { hexState.sync() }
    LaunchedEffect(hexState, text) { hexState.awaitError() }
}

/** The body of [ColorPickerDefaults.HexField]. */
@Composable
internal fun HexFieldContent(
    state: HexFieldState,
    modifier: Modifier,
    label: String,
    placeholder: String,
    errorMessage: String,
    style: HexFieldStyle,
    textStyle: TextStyle,
) {
    val isError = state.isError
    val codeStyle = textStyle.copy(textDirection = TextDirection.Ltr)
    val layoutDirection = LocalLayoutDirection.current
    // A hex code reads left to right in every language, so the # has to stay on its left.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        OutlinedTextField(
            state = state.textFieldState,
            modifier = modifier
                // Material's default width does not fit next to the swatch.
                .fillMaxWidth()
                .testTag(PickerTestTags.Hex)
                .onFocusChanged { if (!it.isFocused) state.finish() }
                // Replaces Material's general error text.
                .semantics { if (isError && errorMessage.isNotEmpty()) error(errorMessage) },
            textStyle = codeStyle,
            // Material reserves room for every part that is not null, so an empty text leaves its part out.
            label = if (label.isEmpty()) null else {
                { InDirection(layoutDirection) { Text(label) } }
            },
            placeholder = if (placeholder.isEmpty()) null else {
                // The color for typed text must not make the placeholder look like a code.
                { Text(placeholder, style = codeStyle.copy(color = Color.Unspecified), maxLines = 1) }
            },
            prefix = {
                // As tall as Material's line of text, so that centering it rounds the same way as the box.
                Text("#", Modifier.hexInputCenter().heightIn(min = 24.dp).wrapContentHeight(), style = codeStyle)
            },
            supportingText = if (!isError || errorMessage.isEmpty()) null else {
                {
                    InDirection(layoutDirection) {
                        // The field carries the message as its error. As a text too, it would be read twice.
                        Text(errorMessage, Modifier.clearAndSetSemantics { testTag = PickerTestTags.HexError })
                    }
                }
            },
            isError = isError,
            inputTransformation = state.inputTransformation,
            keyboardOptions = state.keyboardOptions,
            onKeyboardAction = state.onKeyboardAction,
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = style.shape,
            colors = style.colors,
        )
    }
}

@Composable
private fun InDirection(direction: LayoutDirection, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides direction, content = content)
}

/** Material centers the prefix in the outlined box, so its center is the center of the box. */
private fun Modifier.hexInputCenter(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height, mapOf(HexInputCenter to placeable.height / 2)) {
        placeable.place(0, 0)
    }
}
