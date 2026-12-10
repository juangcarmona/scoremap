package scoremap.feature.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import scoremap.library.SongKey

internal val principalKeys: List<String> =
    listOf("C", "Db", "D", "Eb", "E", "F", "F#", "Gb", "G", "Ab", "A", "Bb", "B", "Cb", "C#")
        .map { "$it major" } +
        listOf("A", "Bb", "B", "C", "C#", "D", "D#", "Eb", "E", "F", "F#", "G", "G#", "Ab", "A#")
            .map { "$it minor" }

internal fun principalKeyLabel(
    value: String?,
    notation: NoteNotation,
): String {
    if (value.isNullOrEmpty()) return "Sin definir"
    val key = SongKey.parse(value)
    return if (key ==
        null
    ) {
        value
    } else {
        performanceChord(key.tonic.toString(), notation) + if (key.minor) " menor" else " mayor"
    }
}

@Composable
internal fun PrincipalKeySelector(
    holder: LibraryHolder,
    detail: SongDetailState,
) {
    val notation = LocalAppSettings.current.notation
    val stored = detail.key.orEmpty()
    val chosen = holder.keyDrafts[detail.id] ?: stored
    var expanded by remember(detail.id) { mutableStateOf(false) }
    LaunchedEffect(stored) {
        if (holder.keyDrafts[detail.id] == stored) holder.keyDrafts.remove(detail.id)
    }
    Column {
        Text("Tonalidad principal", style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = holder.editMode,
                shape = MaterialTheme.shapes.extraSmall,
                modifier =
                    Modifier.fillMaxWidth().heightIn(min = MinTarget).semantics {
                        contentDescription = "Tonalidad principal: ${principalKeyLabel(chosen, notation)}"
                    },
            ) {
                Text(principalKeyLabel(chosen, notation), Modifier.weight(1f))
                val color = MaterialTheme.colorScheme.onSurface
                Canvas(Modifier.size(12.dp)) {
                    drawLine(color, Offset.Zero, Offset(size.width / 2, size.height / 2), 2.dp.toPx())
                    drawLine(color, Offset(size.width / 2, size.height / 2), Offset(size.width, 0f), 2.dp.toPx())
                }
            }
            DropdownMenu(
                expanded && holder.editMode,
                onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = 360.dp),
            ) {
                val options =
                    listOf("") + principalKeys + listOf(stored).filter { it.isNotBlank() && it !in principalKeys }
                options.forEach { key ->
                    DropdownMenuItem(text = { Text(principalKeyLabel(key, notation)) }, onClick = {
                        holder.keyDrafts[detail.id] = key
                        expanded = false
                    })
                }
            }
        }
        KeySignatureStaff(chosen)
        if (holder.editMode) PrincipalKeyActions(holder, detail, chosen)
    }
}

@Composable
private fun PrincipalKeyActions(
    holder: LibraryHolder,
    detail: SongDetailState,
    chosen: String,
) {
    val stored = detail.key.orEmpty()
    Row {
        ActionButton("Save key", "Save principal key") {
            holder.act { mode ->
                holder.models.detail
                    .setKey(detail.id, chosen, mode)
                    ?.notice
            }
        }
        if (chosen != stored) {
            ActionButton("Discard", "Discard principal key draft") {
                holder.keyDrafts.remove(detail.id)
            }
        }
    }
}
