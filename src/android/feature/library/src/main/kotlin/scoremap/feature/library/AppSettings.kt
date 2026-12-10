package scoremap.feature.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import scoremap.music.KeySignature
import scoremap.music.PerformedPitch
import scoremap.music.Staff

/** Appearance choices owned by the application, not by a song. */
public enum class ThemePreference(
    public val label: String,
) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

/** Human-facing pitch naming; it never changes the stored pitch or chord identity. */
public enum class NoteNotation(
    public val label: String,
) {
    ANGLO_AMERICAN("C / Eb"),
    FIXED_DO("Do / Mib"),
    DUAL("C / Do"),
}

public enum class HandOrder(
    public val label: String,
) {
    RIGHT_ABOVE_LEFT("Right hand above"),
    LEFT_ABOVE_RIGHT("Left hand above"),
}

public enum class KeyboardLength(
    public val label: String,
    public val whiteKeys: Int,
) {
    FORTY_NINE("49 keys", WHITE_KEYS_49),
    SIXTY_ONE("61 keys", WHITE_KEYS_61),
    SEVENTY_SIX("76 keys", WHITE_KEYS_76),
    EIGHTY_EIGHT("88 keys", WHITE_KEYS_88),
}

private const val WHITE_KEYS_49 = 29
private const val WHITE_KEYS_61 = 36
private const val WHITE_KEYS_76 = 45
private const val WHITE_KEYS_88 = 52

public data class AppSettings(
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val notation: NoteNotation = NoteNotation.ANGLO_AMERICAN,
    val handOrder: HandOrder = HandOrder.RIGHT_ABOVE_LEFT,
    val octaveColors: Boolean = true,
    val markMiddleC: Boolean = true,
    val keyboardLength: KeyboardLength = KeyboardLength.EIGHTY_EIGHT,
)

public interface AppSettingsStore {
    public fun load(): AppSettings

    public fun save(settings: AppSettings)
}

internal val LocalAppSettings = staticCompositionLocalOf { AppSettings() }

@Composable
public fun AppSettingsProvider(
    settings: AppSettings,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalAppSettings provides settings, content = content)
}

internal fun displayNoteLabel(
    midi: Int,
    notation: NoteNotation,
    includeOctave: Boolean = true,
    keySignature: KeySignature? = null,
): String {
    val pitch =
        if (keySignature ==
            null
        ) {
            PerformedPitch.at(midi)
        } else {
            PerformedPitch.at(midi, Staff.spell(midi, keySignature))
        }
    val octave = if (includeOctave) pitch.octave.toString() else ""
    val anglo = "${pitch.spelling}$octave"
    val latin =
        buildString {
            append(
                when (pitch.spelling.letter) {
                    'C' -> "Do"
                    'D' -> "Re"
                    'E' -> "Mi"
                    'F' -> "Fa"
                    'G' -> "Sol"
                    'A' -> "La"
                    else -> "Si"
                },
            )
            repeat(kotlin.math.abs(pitch.spelling.accidentals)) {
                append(if (pitch.spelling.accidentals > 0) '♯' else '♭')
            }
            append(octave)
        }
    return when (notation) {
        NoteNotation.ANGLO_AMERICAN -> anglo
        NoteNotation.FIXED_DO -> latin
        NoteNotation.DUAL -> "$anglo / $latin"
    }
}
