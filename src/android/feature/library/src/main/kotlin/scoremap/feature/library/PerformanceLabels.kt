package scoremap.feature.library

import scoremap.library.Hand
import scoremap.library.PerformedNote
import scoremap.music.KeySignature

private const val ACCIDENTAL_GROUP = 3

internal fun localizedChordLabel(
    label: String,
    notation: NoteNotation,
): String {
    val separator = label.lastIndexOf(": ")
    if (separator < 0) return performanceChord(label, notation)
    return label.substring(0, separator + 2) + performanceChord(label.substring(separator + 2), notation)
}

internal fun handNotes(
    notes: List<PerformedNote>,
    hand: Hand,
    notation: NoteNotation,
    keySignature: KeySignature? = null,
): String =
    notes
        .filter { it.hand == hand }
        .sortedBy { it.midi }
        .map { displayNoteLabel(it.midi, notation, includeOctave = false, keySignature = keySignature) }
        .joinToString(" · ")
        .ifEmpty { "—" }

internal fun performanceChord(
    symbol: String,
    notation: NoteNotation,
): String {
    if (notation == NoteNotation.ANGLO_AMERICAN) return symbol
    val latin =
        Regex("(^|[\\s/|])([A-G])([#b]*)").replace(symbol) { match ->
            val name =
                when (match.groupValues[2]) {
                    "C" -> "Do"
                    "D" -> "Re"
                    "E" -> "Mi"
                    "F" -> "Fa"
                    "G" -> "Sol"
                    "A" -> "La"
                    else -> "Si"
                }
            match.groupValues[1] + name + match.groupValues[ACCIDENTAL_GROUP].replace("b", "♭").replace("#", "♯")
        }
    return if (notation == NoteNotation.DUAL) "$symbol / $latin" else latin
}
