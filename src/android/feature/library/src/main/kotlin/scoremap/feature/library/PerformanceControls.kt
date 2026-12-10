package scoremap.feature.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun ConsoleToggle(
    label: String?,
    active: Boolean,
    onToggle: () -> Unit,
) {
    ActionButton(
        description = if (label == null) "Show performed notes" else "Split keyboards at middle C",
        chosen = active,
        onClick = onToggle,
    ) {
        if (label == null) PianoControlIcon() else Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun PianoControlIcon() {
    val color = androidx.compose.material3.LocalContentColor.current
    Canvas(Modifier.size(width = 28.dp, height = 20.dp)) {
        drawRect(color, style = Stroke(1.dp.toPx()))
        val keyWidth = size.width / ICON_WHITE_KEYS
        for (index in 1 until ICON_WHITE_KEYS) {
            val x = keyWidth * index
            drawLine(color, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
            if (ICON_BLACK_KEYS[index - 1] == '1') {
                drawRect(color, Offset(x - keyWidth / 2, 0f), Size(keyWidth, size.height * ICON_BLACK_HEIGHT))
            }
        }
    }
}

@Composable
internal fun ClosePerformanceButton(
    description: String = "Close song sheet",
    onClose: () -> Unit,
) {
    val color = MaterialTheme.colorScheme.error
    IconButton(
        onClick = onClose,
        modifier =
            Modifier.size(48.dp).semantics {
                contentDescription = description
            },
    ) {
        Canvas(Modifier.size(18.dp).padding(2.dp)) {
            drawLine(color, Offset.Zero, Offset(size.width, size.height), 2.dp.toPx())
            drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), 2.dp.toPx())
        }
    }
}

private const val ICON_WHITE_KEYS = 7
private const val ICON_BLACK_KEYS = "110111"
private const val ICON_BLACK_HEIGHT = 0.6f

@Composable
internal fun SongReadout(
    title: String,
    key: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.extraSmall,
    ) {
        FlowRow(
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.align(Alignment.CenterVertically)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(
                    principalKeyLabel(key, LocalAppSettings.current.notation),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            KeySignatureStaff(key, Modifier.align(Alignment.CenterVertically))
        }
    }
}
