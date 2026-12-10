package scoremap.feature.library

import org.junit.Assert.assertEquals
import org.junit.Test
import scoremap.library.Hand
import scoremap.library.PerformedNote

public class PerformanceLabelsTest {
    @Test
    public fun summariesKeepHandsSeparateAndOmitOnlyTheDisplayOctave() {
        val notes =
            listOf(
                PerformedNote(51, Hand.LEFT),
                PerformedNote(58, Hand.LEFT),
                PerformedNote(63, Hand.RIGHT),
                PerformedNote(67, Hand.RIGHT),
                PerformedNote(70, Hand.RIGHT),
            )
        assertEquals("Mi♭ · Si♭", handNotes(notes, Hand.LEFT, NoteNotation.FIXED_DO))
        assertEquals("Mi♭ · Sol · Si♭", handNotes(notes, Hand.RIGHT, NoteNotation.FIXED_DO))
        assertEquals("Mi♭3", displayNoteLabel(notes.first().midi, NoteNotation.FIXED_DO))
        val sharpKey = keySignatureOf("F# major")
        assertEquals("Re♯ · La♯", handNotes(notes, Hand.LEFT, NoteNotation.FIXED_DO, sharpKey))
        val doubled = listOf(61, 68, 73).map { PerformedNote(it, Hand.RIGHT) }
        assertEquals("Do♯ · Sol♯ · Do♯", handNotes(doubled, Hand.RIGHT, NoteNotation.FIXED_DO, sharpKey))
    }

    @Test
    public fun chordFormattingRetainsQualityAndSpelledSlashBass() {
        assertEquals("Mi♭maj7/Si♭", performanceChord("Ebmaj7/Bb", NoteNotation.FIXED_DO))
        assertEquals("Eb / Mi♭", performanceChord("Eb", NoteNotation.DUAL))
        assertEquals("—", handNotes(emptyList(), Hand.LEFT, NoteNotation.FIXED_DO))
    }
}
