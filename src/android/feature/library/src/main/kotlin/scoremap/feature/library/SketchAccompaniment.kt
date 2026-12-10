package scoremap.feature.library

import scoremap.library.ChordSpec
import scoremap.library.Hand
import scoremap.library.PerformedNote

private const val OCTAVE = 12
private const val LOWEST_BASS = 43 // G2
private const val MIDDLE_C = 60

/** A compact keyboard starting point derived from the chord, independent of stored played notes. */
internal fun sketchAccompaniment(chord: ChordSpec): Set<PerformedNote> {
    val harmony = chord.identity()
    val bass = (harmony.bass ?: harmony.root).pitchClass
    val left = LOWEST_BASS + Math.floorMod(bass - LOWEST_BASS, OCTAVE)
    return buildSet {
        add(PerformedNote(left, Hand.LEFT))
        harmony.tones().forEach { add(PerformedNote(MIDDLE_C + it.pitchClass, Hand.RIGHT)) }
    }
}
