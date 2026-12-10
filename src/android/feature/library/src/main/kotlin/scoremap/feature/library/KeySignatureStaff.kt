package scoremap.feature.library

import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import scoremap.music.Clef
import scoremap.music.KeySignature

private const val STAFF_LINES = 5
private const val TREBLE_G_POSITION = 2
private const val CLEF_ANCHOR = 0.64f
private const val FLAT_ANCHOR = 0.77f
private const val HALF = 0.5f
private const val STAFF_BASE_DP = 40
private const val ACCIDENTAL_WIDTH_DP = 10
private const val MIN_STAFF_WIDTH_DP = 58

internal fun keySignatureDescription(
    key: KeySignature,
    notation: NoteNotation,
): String {
    val accidental = if (key.fifths > 0) "#" else "b"
    val names =
        key.letters.map { letter ->
            performanceChord("$letter$accidental", notation).replace("b", "♭").replace("#", "♯")
        }
    return "Armadura: " + names.joinToString(", ").ifEmpty { "sin alteraciones" }
}

/** A treble staff with only the written signature. Pitches stay in the shared musical model. */
@Composable
internal fun KeySignatureStaff(
    label: String?,
    modifier: Modifier = Modifier,
) {
    val key = remember(label) { keySignatureOf(label) } ?: return
    val notation = LocalAppSettings.current.notation
    val description = keySignatureDescription(key, notation)
    val ink = LocalContentColor.current
    val positions = remember(key) { key.positions(Clef.TREBLE) }
    val width = (STAFF_BASE_DP + ACCIDENTAL_WIDTH_DP * positions.size).coerceAtLeast(MIN_STAFF_WIDTH_DP).dp
    Canvas(modifier.size(width = width, height = 40.dp).semantics { contentDescription = description }) {
        val gap = 5.dp.toPx()
        val bottom = center.y + gap * (STAFF_LINES - 1) * HALF
        repeat(STAFF_LINES) { index ->
            val y = bottom - gap * index
            drawLine(ink, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.75.dp.toPx())
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink.toArgb() }
        val clef = Offset(4.dp.toPx(), bottom - TREBLE_G_POSITION * gap * HALF)
        glyph(paint, "𝄞", clef, 34.dp.toPx(), CLEF_ANCHOR)
        val sharp = key.fifths > 0
        positions.forEachIndexed { index, position ->
            glyph(
                paint,
                if (sharp) "♯" else "♭",
                Offset((26.dp + ACCIDENTAL_WIDTH_DP.dp * index).toPx(), bottom - position * gap * HALF),
                14.dp.toPx(),
                if (sharp) HALF else FLAT_ANCHOR,
            )
        }
    }
}

private fun DrawScope.glyph(
    paint: Paint,
    value: String,
    position: Offset,
    height: Float,
    anchor: Float,
) {
    val bounds = Rect()
    paint.textSize = height
    paint.getTextBounds(value, 0, value.length, bounds)
    if (bounds.isEmpty) return
    paint.textSize *= height / bounds.height()
    paint.getTextBounds(value, 0, value.length, bounds)
    val baseline = position.y - bounds.top - bounds.height() * anchor
    drawContext.canvas.nativeCanvas.drawText(value, position.x - bounds.left, baseline, paint)
}
