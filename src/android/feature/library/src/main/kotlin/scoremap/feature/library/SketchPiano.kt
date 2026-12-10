package scoremap.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import scoremap.library.Hand
import scoremap.library.PerformedNote
import scoremap.music.KeySignature
import scoremap.music.Piano
import scoremap.music.PianoWindow

private const val PREVIEW_WHITE_KEYS = 14
private const val MIDDLE_C = 60

@Composable
internal fun SketchPiano(
    label: String,
    position: String,
    group: SketchVoicingGroup,
    signature: KeySignature?,
    onEdit: () -> Unit,
) {
    val notation = LocalAppSettings.current.notation
    val notes = group.voicing.notes.ifEmpty { group.suggested }
    val suggested = group.suggested.isNotEmpty()
    val pitches = notes.map { it.midi }.toSet()
    val window = sketchPianoWindow(pitches)
    val selection =
        when {
            suggested -> "Suggested voicing. ${describeNotes(notes, notation, signature)}"
            notes.isEmpty() -> "No notes"
            else -> describeNotes(notes, notation, signature)
        }
    Column(
        Modifier
            .width(144.dp)
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(role = Role.Button, onClickLabel = "Edit notes", onClick = onEdit)
            .semantics {
                contentDescription = "Edit piano for ${label.replace('\u00a0', ' ')}, $position"
                stateDescription = selection
            }.padding(horizontal = 2.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(if (suggested) "$label\u00a0*" else label, style = MaterialTheme.typography.labelLarge)
        PianoDiagram(pitches, Modifier.fillMaxWidth().height(32.dp), window, markMiddleC = true, suggested = suggested)
        val outside = window.hidden(pitches)
        if (outside.isNotEmpty()) {
            Text(outside.joinToString { displayNoteLabel(it, notation, keySignature = signature) })
        }
    }
}

private fun describeNotes(
    notes: Set<PerformedNote>,
    notation: NoteNotation,
    signature: KeySignature?,
): String =
    listOf(Hand.LEFT to "Left hand", Hand.RIGHT to "Right hand").joinToString(". ") { (hand, name) ->
        val pitches =
            notes.filter { it.hand == hand }.sortedBy { it.midi }.joinToString {
                displayNoteLabel(it.midi, notation, keySignature = signature)
            }
        "$name: ${pitches.ifEmpty { "none" }}"
    }

/** Give chords a common frame around middle C when possible and fit even far-apart notes. */
internal fun sketchPianoWindow(pitches: Set<Int>): PianoWindow {
    val whites = Piano.whiteKeys
    val default = PianoWindow(whites.first().midi, PREVIEW_WHITE_KEYS).centeredOn(MIDDLE_C)
    val onPiano = pitches.filter { it in Piano.range.lower..Piano.range.upper }
    if (onPiano.all(default::contains)) return default

    val lowest = whites.indexOfLast { it.midi <= onPiano.min() }
    val highest = whites.indexOfFirst { it.midi >= onPiano.max() }
    val count = maxOf(PREVIEW_WHITE_KEYS, highest - lowest + 1)
    val preferred = whites.indexOfFirst { it.midi == default.firstWhite }
    val first = preferred.coerceIn(maxOf(0, highest - count + 1), minOf(lowest, whites.size - count))
    return PianoWindow(whites[first].midi, count)
}
