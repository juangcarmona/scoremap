package scoremap.feature.library

import org.junit.Assert.assertEquals
import org.junit.Test

public class AppSettingsTest {
    @Test
    public fun fixedDoUsesSpanishPitchNamesWithoutChangingOctave() {
        assertEquals("Do4", displayNoteLabel(60, NoteNotation.FIXED_DO))
        assertEquals("Mi♭3", displayNoteLabel(51, NoteNotation.FIXED_DO))
        val signature = keySignatureOf("F# major")
        assertEquals(
            listOf("Do♯4", "Re♯4", "Fa♯4", "Sol♯4", "La♯4"),
            listOf(61, 63, 66, 68, 70).map { displayNoteLabel(it, NoteNotation.FIXED_DO, keySignature = signature) },
        )
        assertEquals("Sol♭4", displayNoteLabel(66, NoteNotation.FIXED_DO, keySignature = keySignatureOf("Gb major")))
    }

    @Test
    public fun dualNotationKeepsBothUsefulLabels() {
        assertEquals("Bb3 / Si♭3", displayNoteLabel(58, NoteNotation.DUAL))
        assertEquals("A#3 / La♯3", displayNoteLabel(58, NoteNotation.DUAL, keySignature = keySignatureOf("F# major")))
    }
}
