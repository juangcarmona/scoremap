package scoremap.feature.library

import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Build
import android.os.Handler
import android.os.Looper

/** Native MIDI input. The first output of the preferred USB keyboard provides its played notes. */
internal class UsbMidiNoteSource(
    private val manager: MidiManager,
) : MidiNoteSource {
    override fun observe(
        onConnection: (String?) -> Unit,
        onNote: (Int) -> Unit,
    ): AutoCloseable = UsbMidiSession(manager, onConnection, onNote).apply { start() }
}

private class UsbMidiSession(
    private val manager: MidiManager,
    private val onConnection: (String?) -> Unit,
    private val onNote: (Int) -> Unit,
) : AutoCloseable {
    private val main = Handler(Looper.getMainLooper())
    private var device: MidiDevice? = null
    private var port: MidiOutputPort? = null
    private var targetId: Int? = null
    private var generation = 0
    private var closed = false
    private var registered = false
    private val callback =
        object : MidiManager.DeviceCallback() {
            override fun onDeviceAdded(device: MidiDeviceInfo) = refresh()

            override fun onDeviceRemoved(device: MidiDeviceInfo) = refresh()
        }

    fun start() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.registerDeviceCallback(MidiManager.TRANSPORT_MIDI_BYTE_STREAM, { main.post(it) }, callback)
            } else {
                LegacyMidiDiscovery.register(manager, callback, main)
            }
            registered = true
            refresh()
        }
    }

    private fun refresh() {
        if (closed) return
        val available =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM)
            } else {
                LegacyMidiDiscovery.devices(manager)
            }
        val target =
            available
                .filter { it.type == MidiDeviceInfo.TYPE_USB && it.outputPortCount > 0 }
                .minWithOrNull(compareBy({ !displayName(it).contains("CK88", ignoreCase = true) }, { it.id }))
        if (target?.id == targetId) return
        val current = ++generation
        targetId = target?.id
        releaseDevice()
        onConnection(null)
        if (target != null) {
            runCatching { manager.openDevice(target, { opened -> attach(opened, target, current) }, main) }
        }
    }

    private fun attach(
        opened: MidiDevice?,
        info: MidiDeviceInfo,
        current: Int,
    ) {
        if (opened == null) return
        val output = opened.takeIf { current == generation }?.let { runCatching { it.openOutputPort(0) }.getOrNull() }
        if (output == null) {
            runCatching { opened.close() }
            return
        }
        device = opened
        port = output
        val receiver = NoteReceiver { pitch -> main.post { if (current == generation) onNote(pitch) } }
        if (runCatching { output.connect(receiver) }.isSuccess) {
            onConnection(displayName(info))
        } else {
            releaseDevice()
        }
    }

    private fun releaseDevice() {
        runCatching { port?.close() }
        runCatching { device?.close() }
        port = null
        device = null
    }

    override fun close() {
        closed = true
        generation++
        if (registered) runCatching { manager.unregisterDeviceCallback(callback) }
        releaseDevice()
    }
}

private class NoteReceiver(
    private val onNote: (Int) -> Unit,
) : MidiReceiver() {
    private val decoder = MidiNoteDecoder()

    override fun onSend(
        msg: ByteArray,
        offset: Int,
        count: Int,
        timestamp: Long,
    ) = decoder.receive(msg, offset, count, onNote)

    override fun onFlush() = decoder.reset()
}

private fun displayName(info: MidiDeviceInfo): String =
    info.properties.getString(MidiDeviceInfo.PROPERTY_PRODUCT)?.takeIf(String::isNotBlank)
        ?: info.properties.getString(MidiDeviceInfo.PROPERTY_NAME)?.takeIf(String::isNotBlank)
        ?: "USB MIDI"
