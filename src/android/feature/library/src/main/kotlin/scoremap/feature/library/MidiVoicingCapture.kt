package scoremap.feature.library

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import scoremap.library.Hand
import scoremap.library.PerformedNote

private const val MAX_MIDI_PITCH = 127

internal data class MidiHandCapture(
    val hand: Hand,
    val pitches: Set<Int> = emptySet(),
    val lastPitch: Int? = null,
)

internal class MidiVoicingCapture {
    var active: MidiHandCapture? by mutableStateOf(null)
        private set

    fun start(hand: Hand) {
        active = MidiHandCapture(hand)
    }

    fun receive(midi: Int) {
        val current = active ?: return
        if (midi in 0..MAX_MIDI_PITCH) active = current.copy(pitches = current.pitches + midi, lastPitch = midi)
    }

    fun cancel() {
        active = null
    }

    fun applyHandTo(notes: List<PerformedNote>): List<PerformedNote> {
        val capture = active?.takeIf { it.pitches.isNotEmpty() } ?: return notes
        return notes.filterNot { it.hand == capture.hand } + capture.pitches.map { PerformedNote(it, capture.hand) }
    }
}
