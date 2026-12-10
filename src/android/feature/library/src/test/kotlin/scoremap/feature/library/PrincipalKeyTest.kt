package scoremap.feature.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import scoremap.library.SongKey
import scoremap.music.Clef

public class PrincipalKeyTest {
    @Test
    public fun catalogueRetainsDistinctEnharmonicSpellingsAndValidDomainValues() {
        principalKeys.forEach { assertNotNull(SongKey.parse(it)) }
        assertEquals(principalKeys.size, principalKeys.distinct().size)
        assertFalse(SongKey.parse("C# major") == SongKey.parse("Db major"))
    }

    @Test
    public fun displayFollowsNotationWithoutRewritingTheStoredKey() {
        val original = SongKey.parse("Eb minor")!!
        assertEquals("Eb menor", principalKeyLabel(original.label, NoteNotation.ANGLO_AMERICAN))
        assertEquals("Mi♭ menor", principalKeyLabel(original.label, NoteNotation.FIXED_DO))
        assertEquals("Eb minor", original.label)
        assertEquals("Sin definir", principalKeyLabel(null, NoteNotation.FIXED_DO))
        val eFlat = keySignatureOf("Eb major")!!
        assertEquals(listOf(4, 7, 3), eFlat.positions(Clef.TREBLE))
        assertEquals("Armadura: Si♭, Mi♭, La♭", keySignatureDescription(eFlat, NoteNotation.FIXED_DO))
        assertEquals(
            "Armadura: F♯, C♯",
            keySignatureDescription(keySignatureOf("B minor")!!, NoteNotation.ANGLO_AMERICAN),
        )
        assertEquals(
            "Armadura: sin alteraciones",
            keySignatureDescription(keySignatureOf("C major")!!, NoteNotation.FIXED_DO),
        )
    }
}
