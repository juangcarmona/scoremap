package scoremap.feature.library

import scoremap.library.ChordCommands
import scoremap.library.ChordSpec
import scoremap.library.EventId
import scoremap.library.IdSource
import scoremap.library.Library
import scoremap.library.LibraryCommands
import scoremap.library.LibraryService
import scoremap.library.Mode
import scoremap.library.Outcome
import scoremap.library.Refusal
import scoremap.library.SectionRef
import scoremap.library.SketchCommands
import scoremap.library.SketchSectionInfo
import scoremap.library.SketchVoicing
import scoremap.library.SongId

/** The sketch editing workflow and acknowledgement at the song boundary. */
internal class SketchModel(
    private val service: LibraryService,
    private val ids: IdSource,
    private val commandIds: IdSource,
) {
    fun appendSketchChord(
        ref: SectionRef,
        text: String,
        mode: Mode,
    ): Notice =
        sketchChord(text, Notice.CHORD_ADDED) { library, chord ->
            SketchCommands.appendSketchChord(library, mode, ref, chord, ids)
        }

    fun changeSketchChord(
        edit: SketchChordEdit,
        eventId: String,
        text: String,
        mode: Mode,
    ): Notice =
        sketchChord(text, Notice.SHEET_SAVED) { library, chord ->
            atSketchRevision(library, edit, mode) {
                SketchCommands.changeSymbol(library, mode, edit.section, EventId(eventId), chord)
            }
        }

    fun removeSketchChord(
        edit: SketchChordEdit,
        eventId: String,
        mode: Mode,
    ): Notice =
        run(Notice.SHEET_SAVED) { library ->
            atSketchRevision(library, edit, mode) {
                ChordCommands.removeChord(library, mode, edit.section, EventId(eventId), reconcile = true)
            }
        }

    private fun atSketchRevision(
        library: Library,
        edit: SketchChordEdit,
        mode: Mode,
        action: () -> Outcome<Library>,
    ): Outcome<Library> {
        if (mode != Mode.EDIT) return Outcome.Refused(Refusal.PERFORMANCE_MODE)
        val song = library.songs.firstOrNull { it.id == edit.section.songId }
        return when {
            song == null -> Outcome.Refused(Refusal.UNKNOWN_SONG)
            song.revision != edit.revision -> Outcome.Refused(Refusal.STALE_REVISION)
            else -> action()
        }
    }

    private fun sketchChord(
        text: String,
        success: Notice,
        action: (Library, ChordSpec) -> Outcome<Library>,
    ): Notice {
        val chord = parseSketchChord(text) ?: return Notice.INVALID_CHORD
        return run(success) { action(it, chord) }
    }

    fun saveSection(
        ref: SectionRef,
        info: SketchSectionInfo,
        revision: Long,
        mode: Mode,
    ): Notice =
        resultNotice(
            service.execute(commandIds.next()) { SketchCommands.setSectionInfo(it, mode, ref, info, revision) },
            Notice.SHEET_SAVED,
        )

    fun moveSection(
        ref: SectionRef,
        delta: Int,
        mode: Mode,
    ): Notice =
        resultNotice(
            service.execute(commandIds.next()) { library ->
                if (mode != Mode.EDIT) return@execute Outcome.Refused(Refusal.PERFORMANCE_MODE)
                val order =
                    library.songs
                        .firstOrNull { it.id == ref.songId }
                        ?.sections
                        ?.map { it.id }
                        ?.toMutableList()
                        ?: return@execute Outcome.Refused(Refusal.UNKNOWN_SONG)
                val position = order.indexOf(ref.sectionId)
                if (position < 0 || position + delta !in order.indices) {
                    return@execute Outcome.Refused(Refusal.UNKNOWN_SECTION)
                }
                order.add(position + delta, order.removeAt(position))
                LibraryCommands.reorderSections(library, mode, ref.songId, order)
            },
            Notice.SHEET_SAVED,
        )

    fun saveSketchVoicing(
        songId: String,
        edit: SketchVoicing,
        mode: Mode,
    ): Notice = run(Notice.VOICING_SAVED) { SketchCommands.saveSketchVoicing(it, mode, SongId(songId), edit, ids) }

    private fun run(
        success: Notice,
        command: (Library) -> Outcome<Library>,
    ): Notice = resultNotice(service.execute(commandIds.next(), command), success)
}
