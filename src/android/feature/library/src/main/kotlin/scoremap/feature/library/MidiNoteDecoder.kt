package scoremap.feature.library

private const val STATUS_BIT = 0x80
private const val SYSTEM_STATUS = 0xF0
private const val REALTIME_STATUS = 0xF8
private const val CHANNEL_MESSAGE_MASK = 0xF0
private const val NOTE_ON = 0x90
private const val PROGRAM_CHANGE = 0xC0
private const val CHANNEL_PRESSURE = 0xD0

/** A MIDI 1.0 byte stream can split messages across reads and omit repeated channel status bytes. */
internal class MidiNoteDecoder {
    private var command = 0
    private var firstData: Int? = null

    fun receive(
        bytes: ByteArray,
        offset: Int,
        count: Int,
        onNote: (Int) -> Unit,
    ) {
        for (index in offset until offset + count) {
            val value = bytes[index].toUByte().toInt()
            when {
                value >= REALTIME_STATUS -> Unit
                value >= SYSTEM_STATUS -> updateCommand(0)
                value >= STATUS_BIT -> updateCommand(value and CHANNEL_MESSAGE_MASK)
                else -> data(value, onNote)
            }
        }
    }

    fun reset() = updateCommand(0)

    private fun updateCommand(message: Int) {
        command = message
        firstData = null
    }

    private fun data(
        value: Int,
        onNote: (Int) -> Unit,
    ) {
        if (command == 0 || command == PROGRAM_CHANGE || command == CHANNEL_PRESSURE) return
        val first = firstData
        if (first == null) {
            firstData = value
        } else {
            firstData = null
            if (command == NOTE_ON && value > 0) onNote(first)
        }
    }
}
