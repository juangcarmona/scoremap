package scoremap.android

import android.content.SharedPreferences
import scoremap.feature.library.AppSettings
import scoremap.feature.library.AppSettingsStore
import scoremap.feature.library.HandOrder
import scoremap.feature.library.KeyboardLength
import scoremap.feature.library.NoteNotation
import scoremap.feature.library.ThemePreference

internal class AndroidAppSettingsStore(
    private val preferences: SharedPreferences,
) : AppSettingsStore {
    override fun load(): AppSettings =
        AppSettings(
            theme = enumValue(preferences.getString("theme", null), ThemePreference.SYSTEM),
            notation = enumValue(preferences.getString("notation", null), NoteNotation.ANGLO_AMERICAN),
            handOrder = enumValue(preferences.getString("handOrder", null), HandOrder.RIGHT_ABOVE_LEFT),
            octaveColors = preferences.getBoolean("octaveColors", true),
            markMiddleC = preferences.getBoolean("markMiddleC", true),
            keyboardLength = enumValue(preferences.getString("keyboardLength", null), KeyboardLength.EIGHTY_EIGHT),
        )

    override fun save(settings: AppSettings) {
        preferences
            .edit()
            .putString("theme", settings.theme.name)
            .putString("notation", settings.notation.name)
            .putString("handOrder", settings.handOrder.name)
            .putBoolean("octaveColors", settings.octaveColors)
            .putBoolean("markMiddleC", settings.markMiddleC)
            .putString("keyboardLength", settings.keyboardLength.name)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumValue(
        value: String?,
        fallback: T,
    ): T = value?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
}
