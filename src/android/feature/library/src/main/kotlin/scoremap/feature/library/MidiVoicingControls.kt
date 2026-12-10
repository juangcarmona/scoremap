package scoremap.feature.library

import android.media.midi.MidiManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import scoremap.library.Hand

@Composable
internal fun VoicingInputControls(
    piano: PianoEditorModel,
    zoom: @Composable () -> Unit,
) {
    val device = connectedMidiKeyboard(piano)
    val capture = piano.midi.active
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (capture != null) {
            val hand = if (capture.hand == Hand.LEFT) "left" else "right"
            if (capture.pitches.isNotEmpty()) {
                ActionButton("Keep $hand hand", "Keep MIDI $hand hand", style = ActionStyle.PRIMARY) {
                    piano.keepMidiCapture()
                }
            }
            ActionButton("Cancel capture", "Cancel MIDI capture") { piano.midi.cancel() }
        } else {
            ActionButton(
                "Left hand",
                "Enter left hand",
                chosen = piano.hand == Hand.LEFT,
            ) { piano.chooseHand(Hand.LEFT) }
            ActionButton("Right hand", "Enter right hand", chosen = piano.hand == Hand.RIGHT) {
                piano.chooseHand(Hand.RIGHT)
            }
            if (device != null) {
                ActionButton("Capture MIDI · $device", "Capture MIDI", style = ActionStyle.PRIMARY) {
                    piano.midi.start(piano.hand)
                }
            }
        }
        zoom()
    }
    if (capture != null) {
        val hand = if (capture.hand == Hand.LEFT) "left" else "right"
        Text("Play the $hand hand", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun connectedMidiKeyboard(piano: PianoEditorModel): String? {
    val context = LocalContext.current.applicationContext
    val source =
        LocalMidiNoteSource.current ?: remember(context) {
            context.getSystemService(MidiManager::class.java)?.let(::UsbMidiNoteSource)
        }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var device by remember(piano, source) { mutableStateOf<String?>(null) }
    DisposableEffect(lifecycle, piano, source) {
        var session: AutoCloseable? = null
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    session =
                        source?.observe({ name ->
                            if (device != null && name == null) piano.keepMidiCapture()
                            device = name
                        }, piano.midi::receive)
                } else if (event == Lifecycle.Event.ON_PAUSE) {
                    session?.close()
                    session = null
                    piano.keepMidiCapture()
                    device = null
                }
            }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            session?.close()
        }
    }
    return device
}
