package scoremap.feature.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import scoremap.library.PerformedNote
import scoremap.music.KeySignature
import scoremap.music.OctavePalette
import scoremap.music.Piano
import scoremap.music.PianoWindow

private const val BLACK_WIDTH_FRACTION = 0.75f
private const val BLACK_HEIGHT_FRACTION = 0.6f
private const val DIAGRAM_MIDDLE_C = 60
private val allKeys = PianoWindow(Piano.whiteKeys.first().midi, Piano.whiteKeys.size)

/** Full 88-key orientation. This is a read-only diagram; the enlarged keyboard owns editing targets. */
@Composable
internal fun PianoOverview(
    notes: List<PerformedNote>,
    key: KeySignature? = null,
    onZoomTo: ((Int) -> Unit)? = null,
) {
    val notation = LocalAppSettings.current.notation
    val zoom =
        if (onZoomTo == null) {
            Modifier
        } else {
            Modifier.pointerInput(onZoomTo) {
                detectTapGestures { point ->
                    val index = (point.x / size.width * Piano.whiteKeys.size).toInt().coerceIn(Piano.whiteKeys.indices)
                    onZoomTo(Piano.whiteKeys[index].midi)
                }
            }
        }
    PianoDiagram(
        notes.map { it.midi }.toSet(),
        Modifier.fillMaxWidth().height(48.dp).then(zoom).semantics {
            val names = notes.joinToString { displayNoteLabel(it.midi, notation, keySignature = key) }
            contentDescription = "Full 88-key piano. Selected: $names"
        },
        markMiddleC = true,
    )
}

/** Paints the played pitches without making the individual small keys interactive. */
@Composable
internal fun PianoDiagram(
    played: Set<Int>,
    modifier: Modifier,
    window: PianoWindow = allKeys,
    markMiddleC: Boolean = false,
    suggested: Boolean = false,
) {
    val settings = LocalAppSettings.current
    val scheme = MaterialTheme.colorScheme
    val keys = Piano.keys.filter { window.contains(it.midi) }
    val whites = keys.filterNot { it.black }
    val blacks = keys.filter { it.black }
    val fallback = if (suggested) scheme.tertiary else scheme.primaryContainer
    val highlights =
        played.associateWith { midi ->
            val octaveColor = if (settings.octaveColors && !suggested) OctavePalette.colorOf(midi) else null
            octaveColor?.let(::paletteColor) ?: fallback
        }
    Canvas(modifier) {
        val white = size.width / whites.size
        val stroke = 0.6.dp.toPx()
        whites.forEachIndexed { index, key ->
            val at = Offset(index * white, 0f)
            drawRect(highlights[key.midi] ?: Color.White, at, Size(white, size.height))
            drawRect(Color.DarkGray, at, Size(white, size.height), style = Stroke(stroke))
        }
        val black = white * BLACK_WIDTH_FRACTION
        val blackSize = Size(black, size.height * BLACK_HEIGHT_FRACTION)
        blacks.forEach { key ->
            val before = whites.count { it.midi < key.midi }
            val at = Offset(before * white - black / 2, 0f)
            drawRect(highlights[key.midi] ?: Color.Black, at, blackSize)
            drawRect(Color.DarkGray, at, blackSize, style = Stroke(stroke))
        }
        val middle = whites.indexOfFirst { it.midi == DIAGRAM_MIDDLE_C }
        if (markMiddleC && settings.markMiddleC && middle > 0) {
            val x = middle * white
            drawLine(scheme.error, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
        }
    }
}
