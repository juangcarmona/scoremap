package scoremap.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import scoremap.library.PerformedNote
import scoremap.library.SectionId
import scoremap.library.SectionRef
import scoremap.library.SketchSectionInfo
import scoremap.library.SongId
import scoremap.music.KeySignature

internal fun LazyListScope.sketchSections(
    holder: LibraryHolder,
    detail: SongDetailState,
) {
    val part = detail.parts.firstOrNull { it.id == holder.sketchPartId } ?: detail.parts.firstOrNull()
    val instrument = SketchPart(part)
    if (detail.parts.size > 1 && part != null) {
        item("sketch-instrument") { SketchInstrument(holder, detail.parts, part) }
    }
    val hasSuggestions =
        detail.sections
            .asSequence()
            .flatMap { it.measures }
            .flatMap { it.events }
            .any { it.harmony != null && instrument.notesByEvent[it.id].isNullOrEmpty() }
    if (hasSuggestions) {
        item("sketch-suggestions") {
            Text("* Suggested voicing", style = MaterialTheme.typography.labelMedium)
        }
    }
    itemsIndexed(detail.sections, key = { _, section -> "sketch-${section.id}" }) { index, section ->
        SketchSection(holder, detail, section, index, instrument)
    }
    item("add-section") {
        NameEntry("Section name", "Add section") { name ->
            holder.act { mode ->
                holder.models.detail
                    .addSection(detail.id, name, mode)
                    ?.notice
            }
        }
    }
}

@Composable
private fun SketchSection(
    holder: LibraryHolder,
    detail: SongDetailState,
    section: SectionItem,
    index: Int,
    instrument: SketchPart,
) {
    var settingsRevision by rememberSaveable(section.id) { mutableStateOf<Long?>(null) }
    var adding by rememberSaveable(section.id) { mutableStateOf(false) }
    val ref = SectionRef(SongId(detail.id), SectionId(section.id))
    val groups = sketchVoicingGroups(section.measures.flatMap { it.events }, instrument.notesByEvent)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val title = if (section.repeats > 1) "${section.name} ×${section.repeats}" else section.name
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            ActionButton("Edit section", "Edit sketch section ${section.name}") { settingsRevision = detail.revision }
        }
        if (groups.isNotEmpty()) {
            Text(
                sketchChordSequence(groups, LocalAppSettings.current.notation),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        if (section.cue.isNotBlank()) Text(section.cue, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val signature = keySignatureOf(detail.key)
            groups.forEach { group ->
                key(
                    group.occurrences
                        .first()
                        .value.id,
                ) {
                    SketchVoicingPreview(group, section.name, signature) { event ->
                        openSketchPiano(
                            holder,
                            SketchEvent(detail, ref, section.name, event),
                            group,
                            instrument.part,
                        )
                    }
                }
            }
            Box(Modifier.align(Alignment.CenterVertically)) {
                ActionButton("+ Chord", "Add chord to ${section.name}", style = ActionStyle.PRIMARY) { adding = true }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
    val revision = settingsRevision
    if (revision != null) {
        SketchSectionSettings(holder, section, SectionContext(ref, revision, index, detail.sections.lastIndex)) {
            settingsRevision = null
        }
    }
    if (adding) {
        ChordEntry("Add chord to ${section.name}", "", onClose = { adding = false }) { chord ->
            holder.act(onLoaded = { if (it == Notice.CHORD_ADDED) adding = false }) { mode ->
                holder.models.editors.sketch
                    .appendSketchChord(ref, chord, mode)
            }
        }
    }
}

private data class SketchEvent(
    val detail: SongDetailState,
    val section: SectionRef,
    val sectionName: String,
    val event: EventItem,
)

private class SketchPart(
    val part: PartItem?,
) {
    val notesByEvent =
        part?.voicings.orEmpty().associate { voicing ->
            voicing.eventId to voicing.notes.map { PerformedNote(it.midi, it.hand) }.toSet()
        }
}

@Composable
private fun SketchVoicingPreview(
    group: SketchVoicingGroup,
    sectionName: String,
    signature: KeySignature?,
    onEdit: (EventItem) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val label = group.label(LocalAppSettings.current.notation)
    val occurrences = group.occurrences
    val numbers = occurrences.joinToString { (it.index + 1).toString() }
    val position = if (occurrences.size == 1) "chord $numbers" else "chords $numbers"
    Box {
        SketchPiano(label, "$position of $sectionName", group, signature) {
            val only = occurrences.singleOrNull()
            if (only != null) onEdit(only.value) else expanded = true
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            occurrences.forEach { (index, event) ->
                DropdownMenuItem(text = { Text("Chord ${index + 1}") }, onClick = {
                    expanded = false
                    onEdit(event)
                })
            }
        }
    }
}

@Composable
private fun SketchInstrument(
    holder: LibraryHolder,
    parts: List<PartItem>,
    selected: PartItem,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        ActionButton("Instrument · ${selected.name}", "Sketch instrument: ${selected.name}") { expanded = true }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            parts.forEach { part ->
                DropdownMenuItem(text = { Text(part.name) }, onClick = {
                    expanded = false
                    holder.sketchPartId = part.id
                })
            }
        }
    }
}

private fun openSketchPiano(
    holder: LibraryHolder,
    target: SketchEvent,
    group: SketchVoicingGroup,
    part: PartItem?,
) {
    val notes = group.voicing.notes.ifEmpty { group.suggested }
    val detail = target.detail
    holder.editing =
        VoicingEdit(
            detail.id,
            part?.id,
            part?.name ?: "Piano",
            ChordChoice(target.event.id, target.sectionName),
            sketchPianoDraft(notes),
            keySignatureOf(detail.key),
            SketchChordEdit(target.section, target.event.symbol, detail.revision, group.suggested),
        )
}

private data class SectionContext(
    val ref: SectionRef,
    val revision: Long,
    val index: Int,
    val lastIndex: Int,
)

@Composable
private fun SketchSectionSettings(
    holder: LibraryHolder,
    section: SectionItem,
    target: SectionContext,
    onClose: () -> Unit,
) {
    var name by rememberSaveable(section.id) { mutableStateOf(section.name) }
    var repeats by rememberSaveable(section.id) { mutableStateOf(section.repeats.toString()) }
    var notes by rememberSaveable(section.id) { mutableStateOf(section.cue) }
    val count = repeats.toIntOrNull()
    val dirty = name != section.name || count != section.repeats || notes != section.cue
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Edit section") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(
                    repeats,
                    { repeats = it.filter(Char::isDigit).take(2) },
                    label = { Text("Repeats") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, maxLines = 4)
                if (!dirty) SectionOrderControls(holder, target, onClose)
            }
        },
        confirmButton = {
            val validRepeat = count != null && count in 1..99
            if (name.isNotBlank() && validRepeat && !holder.busy) {
                ActionButton("Save section", "Save sketch section", style = ActionStyle.PRIMARY) {
                    val info = SketchSectionInfo(name, checkNotNull(count), notes)
                    holder.act(onLoaded = { if (it == Notice.SHEET_SAVED) onClose() }) { mode ->
                        holder.models.editors.sketch
                            .saveSection(target.ref, info, target.revision, mode)
                    }
                }
            }
        },
        dismissButton = { ActionButton("Cancel", "Cancel sketch section", onClick = onClose) },
    )
}

@Composable
private fun SectionOrderControls(
    holder: LibraryHolder,
    target: SectionContext,
    onClose: () -> Unit,
) {
    fun move(delta: Int) {
        if (holder.busy) return
        holder.act(onLoaded = { if (it == Notice.SHEET_SAVED) onClose() }) { mode ->
            holder.models.editors.sketch
                .moveSection(target.ref, delta, mode)
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (target.index > 0) ActionButton("Move up", "Move section up") { move(-1) }
        if (target.index < target.lastIndex) ActionButton("Move down", "Move section down") { move(1) }
    }
}

@Composable
internal fun ChordEntry(
    title: String,
    initial: String,
    onClose: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by rememberSaveable(initial) { mutableStateOf(initial) }
    val notation = LocalAppSettings.current.notation
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                text,
                { text = it },
                label = { Text("Chord") },
                placeholder = { Text(performanceChord("F#m", notation)) },
                singleLine = true,
            )
        },
        confirmButton = {
            if (parseSketchChord(text) != null) {
                ActionButton("Save chord", "Save sketch chord", style = ActionStyle.PRIMARY) { onSave(text) }
            }
        },
        dismissButton = { ActionButton("Cancel", "Cancel chord entry", onClick = onClose) },
    )
}
