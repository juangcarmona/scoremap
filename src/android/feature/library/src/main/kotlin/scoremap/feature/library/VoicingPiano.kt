package scoremap.feature.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import scoremap.music.KeySignature

@Composable
internal fun VoicingPiano(
    piano: PianoEditorModel,
    signature: KeySignature?,
) {
    var overview by rememberSaveable(piano) { mutableStateOf(false) }
    var anchor by rememberSaveable(piano) { mutableIntStateOf((piano.window.lowest + piano.window.highest) / 2) }
    VoicingInputControls(piano) {
        if (overview) {
            ActionButton("Zoom in", "Zoom in on piano") { overview = false }
        } else {
            ActionButton("88 keys", "Fit all 88 piano keys") { overview = true }
        }
    }
    if (overview) {
        PianoOverview(piano.preview, signature) { pitch ->
            anchor = pitch
            overview = false
        }
    } else {
        PianoKeyboard(
            piano.fullKeyboard(),
            presentation =
                PianoPresentation(
                    signature,
                    centerMidi = anchor,
                    markMiddleC = true,
                    followMidi = piano.midi.active?.lastPitch,
                ),
            onKey = if (piano.midi.active == null) piano::toggle else null,
        )
    }
}
