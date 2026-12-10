package scoremap.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import scoremap.library.Hand
import scoremap.library.PerformedNote

internal fun LazyListScope.partsSection(holder: LibraryHolder) {
    val detail = holder.detail ?: return
    val parts = holder.models.editors.parts
    devicesSection(holder)
    item { Text("Parts", style = MaterialTheme.typography.titleMedium) }
    item {
        NameEntry("Part name", "Add part") { name -> holder.act { mode -> parts.addPart(detail.id, name, mode) } }
    }
    items(detail.parts, key = { "part-${it.id}" }) { part ->
        val removeLabel =
            if (part.voicings.isEmpty() && part.phrases.isEmpty()) "Remove part" else "Remove part and its content"
        NamedRow("Part: ${part.name}") {
            DestructiveButton(removeLabel, "$removeLabel ${part.name}") {
                holder.act { mode -> parts.removePart(detail.id, part.id, true, mode) }
            }
        }
        detail.chords.forEach { chord ->
            PartVoicingRow(holder, detail, part, chord)
        }
        phraseRows(holder, detail.id, part)
        partArrangement(holder, detail.id, part)
    }
}

@Composable
private fun PartVoicingRow(
    holder: LibraryHolder,
    detail: SongDetailState,
    part: PartItem,
    chord: ChordChoice,
) {
    val notation = LocalAppSettings.current.notation
    val label = localizedChordLabel(chord.label, notation)
    val signature = keySignatureOf(detail.key)
    val voicing = part.voicings.firstOrNull { it.eventId == chord.eventId }
    val notes =
        voicing?.notes?.joinToString(", ") {
            "${displayNoteLabel(it.midi, notation, keySignature = signature)} (${handName(it.hand)})"
        } ?: "not played"
    NamedRow("$label: $notes") {
        ActionButton("Edit voicing", "Edit voicing of $label in ${part.name}") {
            val initial = voicing?.notes?.map { PerformedNote(it.midi, it.hand) }.orEmpty()
            holder.editing =
                VoicingEdit(
                    detail.id,
                    part.id,
                    part.name,
                    chord,
                    PianoEditorModel(initial, whiteKeys = 21).apply {
                        if (initial.isNotEmpty()) jumpTo((initial.minOf { it.midi } + initial.maxOf { it.midi }) / 2)
                    },
                    signature,
                )
        }
    }
}

@Composable
private fun phraseRows(
    holder: LibraryHolder,
    songId: String,
    part: PartItem,
) {
    val phrases = holder.models.editors.phrases
    val notation = LocalAppSettings.current.notation
    val key = keySignatureOf(holder.detail?.key)
    NameEntry("Phrase name for ${part.name}", "Add phrase") { name ->
        holder.act { mode -> phrases.addPhrase(songId, part.id, name, null, mode) }
    }
    part.phrases.forEach { phrase ->
        val steps = phrase.items.mapIndexed { index, item -> "${index + 1}. " + describeStep(item, notation, key) }
        Text("Phrase ${phrase.name}: " + steps.joinToString(" · ").ifEmpty { "no steps yet" })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton("Edit phrase", "Edit phrase ${phrase.name} of ${part.name}") {
                holder.composing =
                    PhraseEdit(
                        songId,
                        part.id,
                        phrase,
                        PhraseEditorModel(phrase.items),
                        keySignatureOf(holder.detail?.key),
                    )
            }
            DestructiveButton("Remove phrase", "Remove phrase ${phrase.name} of ${part.name}") {
                holder.act { mode -> phrases.removePhrase(songId, part.id, phrase.id, mode) }
            }
        }
    }
}

internal fun handName(hand: Hand): String = if (hand == Hand.LEFT) "left hand" else "right hand"
