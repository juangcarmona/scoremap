package scoremap.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import scoremap.library.EventId
import scoremap.library.Hand
import scoremap.library.PartId
import scoremap.library.SketchVoicing
import scoremap.music.KeySignature

/**
 * The full-screen voicing editor: pick the hand, press keys across the whole 88-key range, move the window
 * without losing a selection, then save or cancel. Cancel leaves the stored music unchanged.
 */
@Composable
internal fun VoicingEditor(
    holder: LibraryHolder,
    edit: VoicingEdit,
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VoicingHeading(holder, edit)
            VoicingKeys(edit)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton("Save voicing", "Save voicing", style = ActionStyle.PRIMARY) {
                saveVoicing(holder, edit)
            }
            ActionButton("Cancel", "Cancel voicing") { holder.editing = null }
        }
    }
}

@Composable
private fun VoicingHeading(
    holder: LibraryHolder,
    edit: VoicingEdit,
) {
    val sketch = edit.sketch
    val notation = LocalAppSettings.current.notation
    if (sketch == null) {
        val chord = localizedChordLabel(edit.chord.label, notation)
        Text("Voicing: $chord, part ${edit.partName}", style = MaterialTheme.typography.titleMedium)
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(performanceChord(sketch.symbol, notation), style = MaterialTheme.typography.headlineSmall)
                Text(edit.chord.label, style = MaterialTheme.typography.bodyMedium)
                if (sketch.suggested.isNotEmpty()) {
                    Text("Suggested voicing · Save to keep it", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            SketchChordActions(holder, edit, sketch)
        }
    }
}

@Composable
private fun VoicingKeys(edit: VoicingEdit) {
    val piano = edit.piano
    val notation = LocalAppSettings.current.notation
    val advanced = edit.sketch == null
    if (advanced) PianoOverview(piano.selected, edit.key)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionButton("Left hand", "Enter left hand", chosen = piano.hand == Hand.LEFT) { piano.chooseHand(Hand.LEFT) }
        ActionButton("Right hand", "Enter right hand", chosen = piano.hand == Hand.RIGHT) {
            piano.chooseHand(Hand.RIGHT)
        }
        PianoRangeControls(piano, showEnds = advanced)
    }
    val center = (piano.window.lowest + piano.window.highest) / 2
    PianoKeyboard(piano.keys(), presentation = PianoPresentation(edit.key, centerMidi = center), onKey = piano::toggle)
    if (advanced) StaffCanvas(listOf(staffColumn(piano.selected.map { it.midi }.distinct(), edit.key)), edit.key)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Left hand: ${selectedText(edit, Hand.LEFT, notation)}")
        Text("Right hand: ${selectedText(edit, Hand.RIGHT, notation)}")
    }
}

private fun selectedText(
    edit: VoicingEdit,
    hand: Hand,
    notation: NoteNotation,
): String =
    edit.piano.selected
        .filter { it.hand == hand }
        .joinToString(" · ") {
            displayNoteLabel(it.midi, notation, keySignature = edit.key)
        }.ifEmpty { "—" }

private fun saveVoicing(
    holder: LibraryHolder,
    edit: VoicingEdit,
) {
    if (holder.busy) return
    val notes = edit.piano.selected
    holder.act(onLoaded = { if (it == Notice.VOICING_SAVED) holder.editing = null }) { mode ->
        val parts = holder.models.editors.parts
        val sketch = edit.sketch
        if (sketch == null) {
            parts.saveVoicing(edit.songId, checkNotNull(edit.partId), edit.chord.eventId, notes, mode)
        } else {
            val selection =
                SketchVoicing(edit.partId?.let(::PartId), EventId(edit.chord.eventId), notes, sketch.revision)
            holder.models.editors.sketch
                .saveSketchVoicing(edit.songId, selection, mode)
        }
    }
}

@Composable
private fun SketchChordActions(
    holder: LibraryHolder,
    edit: VoicingEdit,
    sketch: SketchChordEdit,
) {
    var expanded by remember(edit.chord.eventId) { mutableStateOf(false) }
    var rename by remember(edit.chord.eventId) { mutableStateOf(false) }
    var remove by remember(edit.chord.eventId) { mutableStateOf(false) }
    Box {
        ActionButton("Chord", "Chord actions") { expanded = true }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Change chord symbol") }, onClick = {
                expanded = false
                rename = true
            })
            DropdownMenuItem(text = { Text("Remove chord") }, onClick = {
                expanded = false
                remove = true
            })
        }
    }
    if (rename) {
        val notation = LocalAppSettings.current.notation
        val display = if (notation == NoteNotation.DUAL) NoteNotation.ANGLO_AMERICAN else notation
        val label = performanceChord(sketch.symbol, display)
        ChordEntry("Change chord symbol", label, onClose = { rename = false }) { symbol ->
            if (!holder.busy) {
                holder.act(onLoaded = { result ->
                    if (result == Notice.SHEET_SAVED) {
                        val revision = holder.detail?.revision ?: sketch.revision
                        val saved = checkNotNull(parseSketchChord(symbol))
                        holder.editing = edit.withSketchSymbol(saved, revision)
                        rename = false
                    }
                }) { mode ->
                    holder.models.editors.sketch
                        .changeSketchChord(sketch, edit.chord.eventId, symbol, mode)
                }
            }
        }
    }
    if (remove) RemoveSketchChord(holder, edit, sketch) { remove = false }
}

@Composable
private fun RemoveSketchChord(
    holder: LibraryHolder,
    edit: VoicingEdit,
    sketch: SketchChordEdit,
    onClose: () -> Unit,
) {
    val symbol = performanceChord(sketch.symbol, LocalAppSettings.current.notation)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Remove $symbol?") },
        text = { Text("This removes this chord and its saved notes.") },
        confirmButton = {
            ActionButton("Remove chord", "Confirm remove sketch chord", style = ActionStyle.DESTRUCTIVE) {
                if (!holder.busy) {
                    holder.act(onLoaded = { if (it == Notice.SHEET_SAVED) holder.editing = null }) { mode ->
                        holder.models.editors.sketch
                            .removeSketchChord(sketch, edit.chord.eventId, mode)
                    }
                }
            }
        },
        dismissButton = { ActionButton("Cancel", "Cancel remove sketch chord", onClick = onClose) },
    )
}
