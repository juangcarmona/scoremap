package scoremap.feature.library

import scoremap.library.ChordSpec
import scoremap.library.PerformedNote
import scoremap.library.SectionRef
import scoremap.music.KeySignature

/** What is being edited: one part's voicing for one chord, with the keyboard state. */
internal data class VoicingEdit(
    val songId: String,
    val partId: String?,
    val partName: String,
    val chord: ChordChoice,
    val piano: PianoEditorModel,
    val key: KeySignature? = null,
    val sketch: SketchChordEdit? = null,
)

internal data class SketchChordEdit(
    val section: SectionRef,
    val symbol: String,
    val revision: Long,
    val suggested: Set<PerformedNote> = emptySet(),
)

internal fun sketchPianoDraft(notes: Set<PerformedNote>): PianoEditorModel {
    val sorted = notes.sortedBy { it.midi }
    return PianoEditorModel(sorted, whiteKeys = 21).apply {
        if (sorted.isNotEmpty()) jumpTo((sorted.first().midi + sorted.last().midi) / 2)
    }
}

internal fun VoicingEdit.withSketchSymbol(
    chord: ChordSpec,
    revision: Long,
): VoicingEdit {
    val prior = checkNotNull(sketch)
    val refresh = prior.suggested.isNotEmpty() && piano.selected.toSet() == prior.suggested
    val suggestion = if (refresh) sketchAccompaniment(chord) else prior.suggested
    return copy(
        piano = if (refresh) sketchPianoDraft(suggestion) else piano,
        sketch = prior.copy(symbol = chord.symbol, revision = revision, suggested = suggestion),
    )
}
