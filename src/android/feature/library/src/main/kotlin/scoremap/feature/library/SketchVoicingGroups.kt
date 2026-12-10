package scoremap.feature.library

import scoremap.library.PerformedNote

internal data class SketchVoicingKey(
    val symbol: String,
    val notes: Set<PerformedNote>,
)

internal data class SketchVoicingGroup(
    val voicing: SketchVoicingKey,
    val occurrences: List<IndexedValue<EventItem>>,
    val variant: Int?,
) {
    val suggested =
        if (voicing.notes.isEmpty()) {
            occurrences
                .first()
                .value.harmony
                ?.let(
                    ::sketchAccompaniment,
                ).orEmpty()
        } else {
            emptySet()
        }

    fun label(notation: NoteNotation): String {
        val chord = performanceChord(voicing.symbol, notation)
        return variant?.let { "$chord\u00a0[$it]" } ?: chord
    }
}

internal fun sketchVoicingGroups(
    events: List<EventItem>,
    notesByEvent: Map<String, Set<PerformedNote>>,
): List<SketchVoicingGroup> {
    val grouped = events.withIndex().groupBy { SketchVoicingKey(it.value.symbol, notesByEvent[it.value.id].orEmpty()) }
    val variants = grouped.keys.groupingBy { it.symbol }.eachCount()
    val seen = mutableMapOf<String, Int>()
    return grouped.map { (voicing, occurrences) ->
        val variant = if (variants.getValue(voicing.symbol) > 1) seen.merge(voicing.symbol, 1, Int::plus) else null
        SketchVoicingGroup(voicing, occurrences, variant)
    }
}

internal fun sketchChordSequence(
    groups: List<SketchVoicingGroup>,
    notation: NoteNotation,
): String {
    val ordered = groups.flatMap { group -> group.occurrences.map { it.index to group } }.sortedBy { it.first }
    val runs = mutableListOf<Pair<SketchVoicingGroup, Int>>()
    ordered.forEach { (_, group) ->
        val last = runs.lastOrNull()
        if (last != null && last.first == group) {
            runs[runs.lastIndex] = group to last.second + 1
        } else {
            runs.add(group to 1)
        }
    }
    return runs.joinToString("  ·  ") { (group, count) ->
        val label = group.label(notation)
        if (count > 1) "$label\u00a0×$count" else label
    }
}
