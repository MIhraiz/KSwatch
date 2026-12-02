package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp

internal val ContainerPadding = 24.dp
internal val ContainerContentMaxWidth = 360.dp
internal val ContainerContentMinWidth = 160.dp

/** Space the dialog keeps to the window edges when it does not use the platform default width. */
internal val DialogScreenMargin = 24.dp

/**
 * Scrolling, padded content area shared by the dialog and the sheet. Fixes the content width:
 * the available width minus [ContainerPadding] per side, at most [ContainerContentMaxWidth], and at
 * most half the available height, but not below [ContainerContentMinWidth] for that reason.
 * [screenMargin] is kept free on each side of the available width, outside the content area.
 */
@Composable
internal fun ContainerContent(
    padding: PaddingValues,
    modifier: Modifier = Modifier,
    screenMargin: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .containerWidth(screenMargin) // before the scroll: it still sees the viewport height
            .verticalScroll(rememberScrollState())
            .padding(padding),
        propagateMinConstraints = true, // the content is measured at exactly the content width
    ) { content() }
}

private fun Modifier.containerWidth(screenMargin: Dp): Modifier = layout { measurable, constraints ->
    val pad = 2 * ContainerPadding.roundToPx()
    var content = ContainerContentMaxWidth.roundToPx()
    if (constraints.hasBoundedWidth) {
        content = minOf(content, constraints.maxWidth - 2 * screenMargin.roundToPx() - pad)
    }
    if (constraints.hasBoundedHeight) {
        content = minOf(content, maxOf(constraints.maxHeight / 2, ContainerContentMinWidth.roundToPx()))
    }
    content = content.coerceAtLeast(0)
    val width = constraints.constrainWidth(content + pad)
    val placeable = measurable.measure(
        Constraints(minWidth = width, maxWidth = width, minHeight = 0, maxHeight = constraints.maxHeight),
    )
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}
