package scoremap.feature.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp

private const val INLINE_ENTRY_FONT_LIMIT = 1.3f

internal val MinTarget = 48.dp

internal enum class ActionStyle { SECONDARY, PRIMARY, DESTRUCTIVE, EDIT }

/** A button at least 48dp high whose spoken name says which item it acts on. */
@Composable
internal fun ActionButton(
    label: String,
    description: String,
    style: ActionStyle = ActionStyle.SECONDARY,
    chosen: Boolean? = null,
    onClick: () -> Unit,
) {
    ActionButton(description, style, chosen, onClick) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun ActionButton(
    description: String,
    style: ActionStyle = ActionStyle.SECONDARY,
    chosen: Boolean? = null,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val accent = if (style == ActionStyle.EDIT) colors.tertiary else colors.primary
    val foreground = actionForeground(style, chosen)
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        contentColor = foreground,
        modifier =
            Modifier.heightIn(min = MinTarget).widthIn(min = MinTarget).semantics {
                contentDescription = description
                chosen?.let {
                    selected = it
                    stateDescription = if (it) "On" else "Off"
                }
                if (style == ActionStyle.EDIT) toggleableState = ToggleableState(chosen == true)
            },
    ) {
        Surface(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
            color = if (chosen == true) accent else colors.surfaceContainerHigh,
            contentColor = foreground,
            shape = MaterialTheme.shapes.extraSmall,
            border = BorderStroke(1.dp, if (chosen == true || style == ActionStyle.PRIMARY) accent else colors.outline),
            shadowElevation = if (chosen == true) 0.dp else 2.dp,
        ) {
            Row(
                Modifier.buttonBevel(foreground, pressed = chosen == true).padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (chosen != null) {
                    Canvas(Modifier.size(width = 8.dp, height = 4.dp)) {
                        val radius = CornerRadius(1.dp.toPx())
                        if (chosen) {
                            drawRoundRect(foreground, cornerRadius = radius)
                        } else {
                            drawRoundRect(foreground, cornerRadius = radius, style = Stroke(1.dp.toPx()))
                        }
                    }
                }
                content()
            }
        }
    }
}

private fun Modifier.buttonBevel(
    foreground: Color,
    pressed: Boolean,
): Modifier =
    drawBehind {
        val inset = 2.dp.toPx()
        val edge = if (pressed) Color.Black.copy(alpha = 0.32f) else foreground.copy(alpha = 0.14f)
        drawLine(edge, Offset(inset, inset), Offset(size.width - inset, inset), strokeWidth = 1.dp.toPx())
    }

@Composable
private fun actionForeground(
    style: ActionStyle,
    chosen: Boolean?,
): Color {
    val colors = MaterialTheme.colorScheme
    return when {
        chosen == true && style == ActionStyle.EDIT -> colors.onTertiary
        chosen == true -> colors.onPrimary
        style == ActionStyle.DESTRUCTIVE -> colors.error
        style == ActionStyle.PRIMARY -> colors.primary
        else -> colors.onSurface
    }
}

@Composable
internal fun NameEntry(
    label: String,
    button: String,
    onSubmit: (String) -> Unit,
) {
    var text by rememberSaveable(label) { mutableStateOf("") }
    EntryLayout(field = { fieldModifier ->
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(label) },
            singleLine = true,
            modifier = fieldModifier,
        )
    }) {
        ActionButton(button, button, style = ActionStyle.PRIMARY) {
            // Capture the text now: the action runs later, after the field has been cleared.
            val submitted = text
            text = ""
            onSubmit(submitted)
        }
    }
}

@Composable
internal fun NamedRow(
    name: String,
    content: @Composable () -> Unit,
) {
    FlowRow(
        Modifier.fillMaxWidth().heightIn(min = MinTarget),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        content()
    }
}

/** A saved-value editor: it starts from [initial], keeps the text after saving and follows later stored values. */
@Composable
internal fun SheetEntry(
    label: String,
    initial: String,
    button: String,
    multiline: Boolean,
    onSave: (String) -> Unit,
) {
    var text by rememberSaveable(label, initial) { mutableStateOf(initial) }
    EntryLayout(field = { fieldModifier ->
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(label) },
            supportingText = if (text != initial) ({ Text("Unsaved changes") }) else null,
            singleLine = !multiline,
            minLines = if (multiline) 2 else 1,
            modifier = fieldModifier,
        )
    }) {
        ActionButton(button, "$button: $label", style = ActionStyle.PRIMARY) { onSave(text) }
    }
}

/** Destructive actions retain an explicit, cancellable native confirmation. */
@Composable
internal fun DestructiveButton(
    label: String,
    description: String,
    onClick: () -> Unit,
) {
    var confirming by rememberSaveable(description) { mutableStateOf(false) }
    ActionButton(label, description, style = ActionStyle.DESTRUCTIVE) { confirming = true }
    if (confirming) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            onDismissRequest = { confirming = false },
            title = { Text("$description?") },
            text = {
                Text(
                    if (label == "Delete") {
                        "This item moves to Recently deleted and can be restored."
                    } else {
                        "This changes the selected musical content. Check the item before continuing."
                    },
                )
            },
            confirmButton = {
                ActionButton("Confirm $label", "Confirm $description", style = ActionStyle.DESTRUCTIVE) {
                    confirming = false
                    onClick()
                }
            },
            dismissButton = { ActionButton("Cancel", "Cancel $description") { confirming = false } },
        )
    }
}

@Composable
private fun EntryLayout(
    field: @Composable (Modifier) -> Unit,
    action: @Composable () -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 480.dp && fontScale <= INLINE_ENTRY_FONT_LIMIT) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                field(Modifier.weight(1f))
                action()
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                field(Modifier.fillMaxWidth())
                action()
            }
        }
    }
}
