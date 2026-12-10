package scoremap.feature.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

private const val FIT_SCALE = 1f
private const val MAX_SCALE = 4f
private const val SWIPE_DP = 56
private const val PERCENT_PER_UNIT = 100

internal class PdfPageZoom {
    var scale by mutableFloatStateOf(FIT_SCALE)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set
    private var viewport = Size.Zero
    private var fitted = Size.Zero

    val isZoomed: Boolean get() = scale > FIT_SCALE
    val canZoomIn: Boolean get() = scale < MAX_SCALE

    fun layout(
        size: IntSize,
        image: ImageBitmap,
    ) {
        val bounds = Size(size.width.toFloat(), size.height.toFloat())
        val ratio = minOf(bounds.width / image.width, bounds.height / image.height)
        viewport = bounds
        fitted = Size(image.width * ratio, image.height * ratio)
        offset = clamp(offset)
    }

    fun reset() {
        scale = FIT_SCALE
        offset = Offset.Zero
    }

    fun scaleBy(factor: Float) = transform(factor, Offset.Zero, viewport.center)

    fun transform(
        factor: Float,
        pan: Offset,
        focus: Offset,
    ) {
        val next = (scale * factor).coerceIn(FIT_SCALE, MAX_SCALE)
        val relativeFocus = focus - viewport.center
        val translation = relativeFocus + (offset - relativeFocus) * (next / scale) + pan
        scale = next
        offset = clamp(translation)
    }

    private fun clamp(translation: Offset): Offset {
        val maxX = ((fitted.width * scale - viewport.width) / 2f).coerceAtLeast(0f)
        val maxY = ((fitted.height * scale - viewport.height) / 2f).coerceAtLeast(0f)
        return Offset(translation.x.coerceIn(-maxX, maxX), translation.y.coerceIn(-maxY, maxY))
    }
}

@Composable
internal fun PdfPageViewport(
    image: ImageBitmap,
    description: String,
    zoom: PdfPageZoom,
    modifier: Modifier,
    turn: (Int) -> Unit,
) {
    val onTurn by rememberUpdatedState(turn)
    val zoomLabel = if (zoom.isZoomed) "${(zoom.scale * PERCENT_PER_UNIT).roundToInt()}%" else "Fit page"
    Box(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { zoom.layout(it, image) }
            .pdfGestures(zoom) { onTurn(it) },
    ) {
        Image(
            image,
            contentDescription = description,
            contentScale = ContentScale.Fit,
            modifier =
                Modifier
                    .fillMaxSize()
                    .semantics { stateDescription = zoomLabel }
                    .graphicsLayer {
                        scaleX = zoom.scale
                        scaleY = zoom.scale
                        translationX = zoom.offset.x
                        translationY = zoom.offset.y
                    },
        )
    }
}

private fun Modifier.pdfGestures(
    zoom: PdfPageZoom,
    turn: (Int) -> Unit,
): Modifier =
    pointerInput(zoom) {
        val swipeDistance = SWIPE_DP.dp.toPx()
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            var movingPage = zoom.isZoomed
            var swipe = Offset.Zero
            do {
                val event = awaitPointerEvent()
                if (event.changes.any { it.isConsumed }) return@awaitEachGesture
                val pan = event.calculatePan()
                val factor = event.calculateZoom()
                movingPage = movingPage || event.changes.count { it.pressed } > 1
                if (movingPage && (pan != Offset.Zero || factor != FIT_SCALE)) {
                    zoom.transform(factor, pan, event.calculateCentroid(useCurrent = false))
                    event.changes.forEach { it.consume() }
                } else if (!movingPage) {
                    swipe += pan
                }
            } while (event.changes.any { it.pressed })
            if (!movingPage && abs(swipe.x) >= swipeDistance && abs(swipe.x) > abs(swipe.y)) {
                turn(if (swipe.x < 0f) 1 else -1)
            }
        }
    }
