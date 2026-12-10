package scoremap.library

private const val MIN_REPEATS = 1
private const val MAX_REPEATS = 99

/** Imports a validated transfer graph as new local content with fresh, mutually consistent identities. */
public object ImportCommands {
    public fun importGraph(
        library: Library,
        mode: Mode,
        graph: TransferGraph,
        ids: IdSource,
        facts: Map<String, List<PdfFacts>> = emptyMap(),
    ): Outcome<Library> =
        guarded(mode) {
            validate(graph, facts)?.let { return@guarded refused(it) }
            val fresh = mutableListOf<String>()
            val next = {
                ids.next().also { fresh += it }
            }
            val songs = graph.songs.map { song -> buildSong(song, facts[song.key].orEmpty(), next) }
            val keyToId =
                graph.songs
                    .map { it.key }
                    .zip(songs.map { it.id })
                    .toMap()
            val set =
                graph.set?.let {
                    MusicSet(
                        SetId(next()),
                        it.name.trim(),
                        it.songKeys.map(keyToId::getValue),
                        artwork = it.artwork,
                    )
                }
            when {
                fresh.any { it in library.purged } -> refused(Refusal.PURGED)

                fresh.size != fresh.toSet().size ||
                    fresh.any {
                        library.identityInUse(
                            it,
                        )
                    }
                -> refused(Refusal.DUPLICATE_ID)

                else -> accepted(apply(library, songs, set))
            }
        }

    private fun buildSong(
        song: GraphSong,
        facts: List<PdfFacts>,
        next: () -> String,
    ): Song {
        val sections = song.sections.map { section(it, next) }
        val parts = song.parts.map { part(it, sections, next) }
        val devices = song.devices.map { Device(DeviceId(next()), it.name.trim(), it.range) }
        return Song(
            SongId(next()),
            song.name.trim(),
            sections,
            attachments = attachments(song, facts, next),
            key = SongKey.parse(song.songKey),
            parts = parts,
            devices = devices,
            bindings =
                song.bindings.map {
                    Binding(BindingId(next()), parts[it.part].id, devices[it.device].id, it.range, it.sound.trim())
                },
        )
    }

    private fun part(
        source: GraphPart,
        sections: List<Section>,
        next: () -> String,
    ): Part =
        Part(
            PartId(next()),
            source.name.trim(),
            source.voicings.map { v ->
                val event = sections[v.at.section].measures[v.at.measure].events[v.at.event]
                Voicing(event.id, v.notes.distinct().sortedWith(compareBy({ it.midi }, { it.hand })))
            },
            source.phrases.map {
                Phrase(
                    PhraseId(next()),
                    it.name.trim(),
                    it.section?.let { i ->
                        sections[i].id
                    },
                    it.items,
                )
            },
            source.hand,
        )

    private fun measure(
        source: GraphMeasure,
        next: () -> String,
    ): Measure =
        Measure(
            MeasureId(next()),
            source.meter,
            source.events.map { ChordEvent(EventId(next()), it.start, it.duration, it.chord, it.lyricIndex) },
        )

    private fun section(
        source: GraphSection,
        next: () -> String,
    ): Section =
        Section(
            SectionId(next()),
            source.name.trim(),
            source.repeats,
            SheetCommands.normalised(source.lyrics),
            SheetCommands.normalised(source.cue),
            source.measures.map { measure(it, next) },
            SheetCommands.normalised(source.performanceSetup),
        )

    private fun sheetRefusal(song: GraphSong): Refusal? =
        when {
            song.songKey != null && SongKey.parse(song.songKey) == null -> Refusal.INVALID_KEY

            song.sections.any {
                SheetCommands.normalised(it.lyrics).length > SheetCommands.MAX_LYRICS ||
                    SheetCommands.normalised(it.cue).length > SheetCommands.MAX_CUE ||
                    SheetCommands.normalised(it.performanceSetup).length > SheetCommands.MAX_PERFORMANCE_SETUP
            } -> Refusal.TEXT_TOO_LONG

            else -> song.sections.firstNotNullOfOrNull { FormRules.refusal(it) } ?: PartRules.refusal(song)
        }

    private fun attachments(
        song: GraphSong,
        facts: List<PdfFacts>,
        next: () -> String,
    ): List<Attachment> =
        song.attachments.zip(facts) { attachment, fact ->
            Attachment(AttachmentId(next()), attachment.name.trim(), fact.sha256, fact.bytes, fact.pages, 1)
        }

    private fun apply(
        library: Library,
        songs: List<Song>,
        set: MusicSet?,
    ): Library {
        val withHistory = songs.fold(library) { current, song -> current.recordRevision(song) }
        return withHistory.copy(songs = library.songs + songs, sets = library.sets + listOfNotNull(set))
    }

    private fun validate(
        graph: TransferGraph,
        facts: Map<String, List<PdfFacts>>,
    ): Refusal? {
        val keys = graph.songs.map { it.key }
        val names =
            graph.songs.map { it.name } + graph.songs.flatMap { s -> s.sections.map { it.name } } +
                graph.songs.flatMap { s -> s.attachments.map { it.name } } +
                graph.songs.flatMap { s ->
                    s.parts.map { it.name } + s.parts.flatMap { p -> p.phrases.map { it.name } } +
                        s.devices.map { it.name }
                } +
                listOfNotNull(graph.set?.name)
        return when {
            !SetArtwork.valid(graph.set?.artwork) -> {
                Refusal.INVALID_IMAGE
            }

            names.any { it.isBlank() } -> {
                Refusal.INVALID_NAME
            }

            graph.songs.any { s ->
                s.sections.any { it.repeats !in MIN_REPEATS..MAX_REPEATS }
            } -> {
                Refusal.INVALID_REPEATS
            }

            graph.songs.any { sheetRefusal(it) != null } -> {
                graph.songs.firstNotNullOf { sheetRefusal(it) }
            }

            graph.songs.any { pdfRefusal(it, facts[it.key].orEmpty()) != null } -> {
                graph.songs.firstNotNullOf { pdfRefusal(it, facts[it.key].orEmpty()) }
            }

            keys.toSet().size != keys.size -> {
                Refusal.DUPLICATE_KEY
            }

            graph.set != null && !keys.containsAll(graph.set.songKeys) -> {
                Refusal.DANGLING_REFERENCE
            }

            graph.set != null && graph.set.songKeys
                .toSet()
                .size != graph.set.songKeys.size -> {
                Refusal.DUPLICATE_MEMBER
            }

            else -> {
                null
            }
        }
    }

    /** Every attached PDF needs inspected facts within the same admission limits as a direct attach. */
    private fun pdfRefusal(
        song: GraphSong,
        facts: List<PdfFacts>,
    ): Refusal? =
        when {
            song.attachments.size != facts.size -> Refusal.PDF_UNSUPPORTED
            facts.any { it.bytes > PdfLimits.MAX_BYTES } -> Refusal.PDF_TOO_LARGE
            facts.any { it.bytes <= 0 || it.pages !in 1..PdfLimits.MAX_PAGES } -> Refusal.PDF_UNSUPPORTED
            else -> null
        }
}
