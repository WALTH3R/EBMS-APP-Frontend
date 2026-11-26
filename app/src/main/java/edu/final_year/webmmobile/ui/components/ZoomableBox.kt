package edu.final_year.webmmobile.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.max

/**
 * Lets the user pinch-zoom and pan over [content] without fighting a normal single-finger
 * vertical scroll on the content beneath it (e.g. a LazyColumn/scrollable Column) - this only
 * reacts once a second pointer comes down, so a one-finger drag is left alone for the content's
 * own scrolling to handle.
 */
@Composable
fun ZoomableBox(
    modifier: Modifier = Modifier,
    minScale: Float = 1f,
    maxScale: Float = 4f,
    content: @Composable () -> Unit
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    var zooming = false
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.size > 1) {
                            zooming = true
                            var zoomChange = 1f
                            var panChange = Offset.Zero
                            val changes = event.changes
                            if (changes.size >= 2) {
                                val (p1, p2) = changes[0] to changes[1]
                                val previousDistance = (p1.previousPosition - p2.previousPosition).let { it.x * it.x + it.y * it.y }
                                val currentDistance = (p1.position - p2.position).let { it.x * it.x + it.y * it.y }
                                if (previousDistance > 0f) {
                                    zoomChange = kotlin.math.sqrt(currentDistance / previousDistance)
                                }
                                val previousCentroid = (p1.previousPosition + p2.previousPosition) / 2f
                                val currentCentroid = (p1.position + p2.position) / 2f
                                panChange = currentCentroid - previousCentroid
                            }
                            val newScale = (scale * zoomChange).coerceIn(minScale, maxScale)
                            offset = if (newScale <= minScale) Offset.Zero else offset + panChange
                            scale = newScale
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                    if (zooming && scale <= minScale) offset = Offset.Zero
                }
            }
            .graphicsLayer(
                scaleX = max(scale, minScale),
                scaleY = max(scale, minScale),
                translationX = offset.x,
                translationY = offset.y
            )
    ) {
        content()
    }
}
