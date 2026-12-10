package scoremap.feature.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun SongSheetSection(
    section: SheetSection,
    keyboards: @Composable () -> Unit,
) {
    var expanded by rememberSaveable(section.id) { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = if (expanded) "Collapse section" else "Expand section") {
                    expanded = !expanded
                }.semantics {
                    heading()
                    stateDescription = if (expanded) "Expanded" else "Collapsed"
                },
        ) {
            val loop = section.loop
            if (maxWidth < 840.dp && loop != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionTitle(section.title, expanded)
                    SectionChords(loop, TextAlign.Start)
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SectionTitle(section.title, expanded, Modifier.weight(1f))
                    if (loop != null) SectionChords(loop, TextAlign.End, Modifier.weight(2f))
                }
            }
        }
        if (expanded) {
            SectionMusic(section)
            keyboards()
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun SectionTitle(
    title: String,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionChevron(expanded)
        Text(title.uppercase(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SectionChords(
    loop: String,
    alignment: TextAlign,
    modifier: Modifier = Modifier,
) {
    Text(
        performanceChord(loop, LocalAppSettings.current.notation),
        modifier,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        textAlign = alignment,
    )
}

@Composable
private fun SectionMusic(section: SheetSection) {
    val notation = LocalAppSettings.current.notation
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        section.cue?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        section.performanceSetup?.let { Text("Setup: $it", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    section.lines.forEach { line ->
        if (line.chords.isNotEmpty()) {
            Text(
                performanceChord(line.chords, notation),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            )
        }
        if (line.lyrics.isNotBlank()) Text(line.lyrics, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun SectionChevron(expanded: Boolean) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.size(12.dp)) {
        val start = if (expanded) Offset(0f, size.height / 2) else Offset(size.width / 2, 0f)
        val tip = if (expanded) Offset(size.width / 2, size.height) else Offset(size.width, size.height / 2)
        val end = if (expanded) Offset(size.width, size.height / 2) else Offset(size.width / 2, size.height)
        drawLine(color, start, tip, 2.dp.toPx())
        drawLine(color, tip, end, 2.dp.toPx())
    }
}
