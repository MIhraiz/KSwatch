package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Dialog container for any picker. Wire the picker's onConfirm to your dismiss logic.
 * Content taller than the window scrolls vertically. The content is laid out at the container's content width:
 * the available width minus 24 dp padding per side, at most 360 dp, and at most half the available height
 * (but not below 160 dp for that reason). Pass `Modifier.requiredWidth(...)` to the picker to keep a fixed width.
 *
 * @param modifier applied to the dialog surface.
 * @param properties By default the dialog does not use the platform default width; it keeps a 24 dp margin to
 *   the window edges instead. With `usePlatformDefaultWidth = true` the platform limits the width and no margin
 *   is added.
 */
@Composable
public fun ColorPickerDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    shape: Shape = RoundedCornerShape(32.dp),
    content: @Composable () -> Unit,
) {
    if (show) {
        Dialog(onDismissRequest = onDismissRequest, properties = properties) {
            Surface(modifier = modifier, shape = shape, color = containerColor) {
                ContainerContent(
                    padding = PaddingValues(ContainerPadding),
                    screenMargin = if (properties.usePlatformDefaultWidth) 0.dp else DialogScreenMargin,
                ) { content() }
            }
        }
    }
}
