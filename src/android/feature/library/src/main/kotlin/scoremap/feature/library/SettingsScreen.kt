package scoremap.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun SettingsScreen(onChange: (AppSettings) -> Unit) {
    val settings = LocalAppSettings.current
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.titleLarge)
        BoxWithConstraints {
            if (maxWidth >= 640.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) { ScreenSettings(settings, onChange) }
                    Column(Modifier.weight(1f)) { ReadingSettings(settings, onChange) }
                }
            } else {
                Column {
                    ScreenSettings(settings, onChange)
                    ReadingSettings(settings, onChange)
                }
            }
        }
    }
}

@Composable
private fun ScreenSettings(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
) {
    SettingsBankTitle("Screen")
    SettingChoices("Appearance", settings.theme, ThemePreference.entries) { onChange(settings.copy(theme = it)) }
    SettingToggle("Octave colors", settings.octaveColors) { onChange(settings.copy(octaveColors = it)) }
    SettingToggle("Mark middle C", settings.markMiddleC) { onChange(settings.copy(markMiddleC = it)) }
}

@Composable
private fun ReadingSettings(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
) {
    SettingsBankTitle("Musical reading")
    SettingChoices("Note names", settings.notation, NoteNotation.entries) { onChange(settings.copy(notation = it)) }
    SettingChoices("Hand order", settings.handOrder, HandOrder.entries) { onChange(settings.copy(handOrder = it)) }
    SettingChoices("Keyboard size", settings.keyboardLength, KeyboardLength.entries) {
        onChange(settings.copy(keyboardLength = it))
    }
}

@Composable
private fun SettingsBankTitle(title: String) {
    Text(title, Modifier.padding(top = 8.dp, bottom = 4.dp), style = MaterialTheme.typography.titleSmall)
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun <T> SettingChoices(
    title: String,
    selected: T,
    options: List<T>,
    onSelect: (T) -> Unit,
) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        FlowRow {
            options.forEach { option ->
                val label =
                    (option as? ThemePreference)?.label
                        ?: (option as? NoteNotation)?.label
                        ?: (option as? HandOrder)?.label
                        ?: (option as? KeyboardLength)?.label
                        ?: option.toString()
                ActionButton(label, "$title: $label", chosen = option == selected) { onSelect(option) }
            }
        }
    }
}

@Composable
private fun SettingToggle(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        ActionButton(if (checked) "On" else "Off", title, chosen = checked) { onChange(!checked) }
    }
}
