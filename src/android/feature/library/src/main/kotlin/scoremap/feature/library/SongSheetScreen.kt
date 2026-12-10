package scoremap.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import scoremap.library.Hand
import scoremap.library.PerformedNote
import scoremap.music.KeySignature

/** Read-only projection of the acknowledged song. */
@Composable
internal fun SongSheetScreen(
    holder: LibraryHolder,
    songId: String,
    list: LazyListState,
) {
    var performed by rememberSaveable(songId) { mutableStateOf(true) }
    var split by rememberSaveable(songId) { mutableStateOf(false) }
    val detail = holder.detail?.takeIf { it.id == songId }
    val sheet = detail?.sheet
    if (detail == null || sheet == null) {
        Text("This song is not available.")
        return
    }
    val keySignature = remember(detail.key) { keySignatureOf(detail.key) }
    LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item("sheet-controls") {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SongReadout(
                    sheet.title,
                    detail.key,
                    Modifier.weight(1f),
                )
                if (sheet.sections.any { it.rows.isNotEmpty() }) {
                    ConsoleToggle(null, performed) { performed = !performed }
                    if (performed) ConsoleToggle("SPLIT", split) { split = !split }
                }
                if (detail.attachments.isNotEmpty()) {
                    ActionButton("PDFs", "Show PDFs") { holder.openSongWorkspace("PDFs", edit = false) }
                }
                ActionButton("Edit song", "Edit song ${detail.name}", style = ActionStyle.PRIMARY) {
                    holder.openSongWorkspace("Sketch", edit = true)
                }
            }
            if (sheet.sections.isEmpty()) Text("This song has no sections yet.")
        }
        items(sheet.sections, key = { it.id }) { section ->
            SongSheetSection(section) {
                if (performed) {
                    section.rows.forEach { row ->
                        key(row.chord) { PerformedChord(row, split, keySignature) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PerformedChord(
    row: PerformedChordRow,
    split: Boolean,
    keySignature: KeySignature?,
) {
    val settings = LocalAppSettings.current
    var selectedVariant by rememberSaveable(row.variants.size) { mutableIntStateOf(0) }
    val notes = row.variants[selectedVariant].notes
    val piano = remember(notes) { PianoEditorModel(notes, whiteKeys = KeyboardLength.EIGHTY_EIGHT.whiteKeys) }
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(112.dp).padding(end = 8.dp)) {
            ChordLabel(row, selectedVariant) { selectedVariant = it }
            val hands =
                if (settings.handOrder == HandOrder.RIGHT_ABOVE_LEFT) {
                    listOf(Hand.RIGHT, Hand.LEFT)
                } else {
                    listOf(Hand.LEFT, Hand.RIGHT)
                }
            hands.forEach { hand ->
                Text(
                    handNotes(notes, hand, settings.notation, keySignature),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (split) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                PianoKeyboard(
                    piano.keys().filter { it.midi < MIDDLE_C_MIDI },
                    modifier = Modifier.weight(1f),
                    presentation =
                        PianoPresentation(
                            keySignature,
                            compact = true,
                            centerMidi = splitCenter(notes, Hand.LEFT),
                        ),
                    onKey = null,
                )
                VerticalDivider(Modifier.height(60.dp), thickness = 2.dp, color = MaterialTheme.colorScheme.error)
                PianoKeyboard(
                    piano.keys().filter { it.midi >= MIDDLE_C_MIDI },
                    modifier = Modifier.weight(1f),
                    presentation =
                        PianoPresentation(
                            keySignature,
                            compact = true,
                            centerMidi = splitCenter(notes, Hand.RIGHT),
                        ),
                    onKey = null,
                )
            }
        } else {
            PianoKeyboard(
                piano.keys(),
                modifier = Modifier.weight(1f),
                presentation = PianoPresentation(keySignature, compact = true, centerMidi = MIDDLE_C_MIDI),
                onKey = null,
            )
        }
    }
}

@Composable
private fun ChordLabel(
    row: PerformedChordRow,
    active: Int,
    onSelect: (Int) -> Unit,
) {
    val chord = performanceChord(row.chord, LocalAppSettings.current.notation)
    if (row.variants.size == 1) {
        Text(chord, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    } else {
        var expanded by remember { mutableStateOf(false) }
        Box {
            ActionButton("$chord · ${active + 1}/${row.variants.size}", "Choose voicing for $chord") { expanded = true }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                row.variants.forEachIndexed { index, variant ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text("Voicing ${index + 1}")
                                Text(
                                    variant.occurrences.joinToString(" · ") { "Bar ${it.measure}, chord ${it.chord}" },
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        },
                        modifier = Modifier.semantics { selected = index == active },
                        onClick = {
                            onSelect(index)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

private fun splitCenter(
    notes: List<PerformedNote>,
    hand: Hand,
): Int =
    notes
        .filter { it.hand == hand }
        .map { it.midi }
        .takeIf { it.isNotEmpty() }
        ?.average()
        ?.toInt()
        ?: if (hand == Hand.LEFT) LOWER_SPLIT_CENTER else UPPER_SPLIT_CENTER

private const val MIDDLE_C_MIDI = 60
private const val LOWER_SPLIT_CENTER = 48
private const val UPPER_SPLIT_CENTER = 72
