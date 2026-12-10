package scoremap.library

/** Editable text and repeat information for one section of the sketch. */
public data class SketchSectionInfo(
    val name: String,
    val repeats: Int,
    val cue: String,
)

/** The chosen sketch chord and its note selection at an acknowledged song revision. */
public data class SketchVoicing(
    val partId: PartId?,
    val eventId: EventId,
    val notes: List<PerformedNote>,
    val revision: Long,
)

/** Guarded editing of a piano sketch through the shared song and arrangement model. */
public object SketchCommands {
    public fun setSectionInfo(
        library: Library,
        mode: Mode,
        ref: SectionRef,
        info: SketchSectionInfo,
        expectedRevision: Long,
    ): Outcome<Library> =
        SectionEdit.runSong(library, mode, ref) { song, section ->
            val name = info.name.trim()
            val cue = SheetCommands.normalised(info.cue)
            when {
                song.revision != expectedRevision -> {
                    Outcome.Refused(Refusal.STALE_REVISION)
                }

                name.isBlank() -> {
                    Outcome.Refused(Refusal.INVALID_NAME)
                }

                info.repeats !in SECTION_REPEAT_MIN..SECTION_REPEAT_MAX -> {
                    Outcome.Refused(Refusal.INVALID_REPEATS)
                }

                cue.length > SheetCommands.MAX_CUE -> {
                    Outcome.Refused(Refusal.TEXT_TOO_LONG)
                }

                else -> {
                    val updated = section.copy(name = name, repeats = info.repeats, cue = cue)
                    Outcome.Accepted(
                        song.copy(
                            sections =
                                song.sections.map {
                                    if (it.id ==
                                        section.id
                                    ) {
                                        updated
                                    } else {
                                        it
                                    }
                                },
                        ),
                    )
                }
            }
        }

    /** A sketch chord takes one default bar. Existing measures and timings keep their identities. */
    public fun appendSketchChord(
        library: Library,
        mode: Mode,
        ref: SectionRef,
        chord: ChordSpec,
        ids: IdSource,
    ): Outcome<Library> =
        SectionEdit.run(library, mode, ref) { section ->
            val measureId = ids.next()
            val eventId = ids.next()
            val meter = Meter.COMMON
            val event = ChordEvent(EventId(eventId), Fraction.ZERO, meter.length, chord)
            SectionEdit.fresh(library, measureId) ?: SectionEdit.fresh(library, eventId)
                ?: if (measureId == eventId) {
                    Outcome.Refused(Refusal.DUPLICATE_ID)
                } else {
                    val measure = Measure(MeasureId(measureId), meter, listOf(event))
                    Outcome.Accepted(section.copy(measures = section.measures + measure))
                }
        }

    /** Corrects the chord symbol in place, keeping timing, lyric links and every stored voicing. */
    public fun changeSymbol(
        library: Library,
        mode: Mode,
        ref: SectionRef,
        eventId: EventId,
        chord: ChordSpec,
    ): Outcome<Library> =
        SectionEdit.run(library, mode, ref) { section ->
            if (section.measures.none { measure -> measure.events.any { it.id == eventId } }) {
                Outcome.Refused(Refusal.UNKNOWN_EVENT)
            } else {
                val measures =
                    section.measures.map { measure ->
                        val events = measure.events.map { if (it.id == eventId) it.copy(chord = chord) else it }
                        measure.copy(events = events)
                    }
                Outcome.Accepted(section.copy(measures = measures))
            }
        }

    /** An empty sketch acquires a piano part only when its first played notes are saved. */
    public fun saveSketchVoicing(
        library: Library,
        mode: Mode,
        songId: SongId,
        edit: SketchVoicing,
        ids: IdSource,
    ): Outcome<Library> =
        SongEdit.run(library, mode, songId) { song ->
            when {
                edit.revision != song.revision -> {
                    Outcome.Refused(Refusal.STALE_REVISION)
                }

                edit.partId != null -> {
                    PartCommands.setVoicing(song, edit.partId, edit.eventId, edit.notes)
                }

                song.parts.isNotEmpty() -> {
                    Outcome.Refused(Refusal.UNKNOWN_PART)
                }

                !PartCommands.hasEvent(song, edit.eventId) -> {
                    Outcome.Refused(Refusal.UNKNOWN_EVENT)
                }

                edit.notes.isEmpty() -> {
                    Outcome.Accepted(song)
                }

                else -> {
                    val id = ids.next()
                    when {
                        id in library.purged -> {
                            Outcome.Refused(Refusal.PURGED)
                        }

                        library.identityInUse(id) -> {
                            Outcome.Refused(Refusal.DUPLICATE_ID)
                        }

                        else -> {
                            val part = Part(PartId(id), "Piano")
                            PartCommands.setVoicing(song.copy(parts = listOf(part)), part.id, edit.eventId, edit.notes)
                        }
                    }
                }
            }
        }
}
