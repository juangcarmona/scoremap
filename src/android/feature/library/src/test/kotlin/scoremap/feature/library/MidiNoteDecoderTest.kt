package scoremap.feature.library

import org.junit.Assert.assertEquals
import org.junit.Test

public class MidiNoteDecoderTest {
    @Test
    public fun onlyNoteOnWithVelocitySurvivesSplitMessagesRunningStatusAndOtherMidiData() {
        val decoder = MidiNoteDecoder()
        val notes = mutableListOf<Int>()
        val first = midiBytes(0, 0x92, 48)
        decoder.receive(first, 1, 2, notes::add)
        val rest =
            midiBytes(
                0xF8,
                100,
                52,
                90,
                52,
                0,
                0x82,
                48,
                50,
                0xC2,
                4,
                0xB2,
                64,
                127,
                0xF0,
                70,
                100,
                0xF7,
                53,
                80,
                0x9F,
                75,
                1,
            )
        decoder.receive(rest, 0, rest.size, notes::add)
        decoder.reset()
        val unframed = midiBytes(48, 100)
        decoder.receive(unframed, 0, unframed.size, notes::add)
        assertEquals(listOf(48, 52, 75), notes)
    }

    private fun midiBytes(vararg values: Int): ByteArray = ByteArray(values.size) { values[it].toByte() }
}
