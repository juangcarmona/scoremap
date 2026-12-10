package scoremap.feature.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

/** Supplies connection and note-on events on the UI thread for one editor session. */
public fun interface MidiNoteSource {
    public fun observe(
        onConnection: (String?) -> Unit,
        onNote: (Int) -> Unit,
    ): AutoCloseable
}

internal val LocalMidiNoteSource = staticCompositionLocalOf<MidiNoteSource?> { null }

@Composable
public fun MidiNoteSourceProvider(
    source: MidiNoteSource,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalMidiNoteSource provides source, content = content)
}
