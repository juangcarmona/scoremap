package scoremap.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
private fun sectionSheet(
    holder: LibraryHolder,
    songId: String,
    section: SectionItem,
) {
    val models = holder.models.detail
    val notation = LocalAppSettings.current.notation
    var editing by rememberSaveable(section.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Section: ${section.name} x${section.repeats}", style = MaterialTheme.typography.titleLarge)
        Text("Lyrics: ${section.lyrics.ifEmpty { "not entered" }}", style = MaterialTheme.typography.bodyLarge)
        Text("Cue: ${section.cue.ifEmpty { "not entered" }}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "Instrument setup: ${section.performanceSetup.ifEmpty { "not entered" }}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        section.measures.forEachIndexed { index, measure ->
            Text(
                "Measure ${index + 1} (${measure.meter}): " +
                    measure.events
                        .joinToString(", ") {
                            "${performanceChord(it.symbol, notation)} at ${it.start}"
                        }.ifEmpty { "empty" },
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (!editing) {
            ActionButton("Edit section", "Edit section ${section.name}") { editing = true }
        } else {
            SheetEntry("Lyrics for ${section.name}", section.lyrics, "Save lyrics", multiline = true) { text ->
                holder.act { mode -> models.setLyrics(songId, section.id, text, mode)?.notice }
            }
            SheetEntry("Cue for ${section.name}", section.cue, "Save cue", multiline = false) { text ->
                holder.act { mode -> models.setCue(songId, section.id, text, mode)?.notice }
            }
            SheetEntry(
                "Instrument setup for ${section.name}",
                section.performanceSetup,
                "Save setup",
                multiline = false,
            ) { text ->
                holder.act { mode -> models.setPerformanceSetup(songId, section.id, text, mode)?.notice }
            }
            formSheet(holder, songId, section)
            ActionButton("Done", "Close section editor ${section.name}") { editing = false }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

internal fun LazyListScope.songDetailSection(holder: LibraryHolder) {
    val detail = holder.detail ?: return
    item {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SongReadout(
                detail.name,
                detail.key,
                Modifier.weight(1f),
            )
            if (holder.editMode) {
                ActionButton("Done", "Open song sheet of ${detail.name}") { holder.openSheet(detail.id) }
            } else {
                ActionButton("Edit song", "Edit song ${detail.name}", style = ActionStyle.PRIMARY) {
                    holder.openSongWorkspace("PDFs", edit = true)
                }
            }
        }
        if (holder.editMode) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Sketch", "PDFs", "Song details").forEach { tab ->
                    ActionButton(tab, "Show $tab", chosen = holder.workspaceTab == tab) {
                        holder.workspaceTab = tab
                    }
                }
                AdvancedSongControls(holder)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
    when (holder.workspaceTab) {
        "Sketch" -> {
            sketchSections(holder, detail)
        }

        "Music" -> {
            items(detail.sections, key = { "section-${it.id}" }) { section -> sectionSheet(holder, detail.id, section) }
            item {
                NameEntry("Section name", "Add section") { name ->
                    holder.act { mode ->
                        holder.models.detail
                            .addSection(detail.id, name, mode)
                            ?.notice
                    }
                }
            }
        }

        "Parts" -> {
            partsSection(holder)
        }

        "PDFs" -> {
            attachmentsSection(holder)
        }

        "Song details" -> {
            songProperties(holder, detail)
        }
    }
}

@Composable
private fun AdvancedSongControls(holder: LibraryHolder) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        val advanced = holder.workspaceTab in setOf("Music", "Parts")
        ActionButton("Advanced", "Show advanced editors", chosen = advanced) { expanded = true }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            listOf("Music" to "Measures & lyrics", "Parts" to "Instruments & phrases").forEach { (tab, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    modifier = Modifier.semantics { contentDescription = "Show $tab" },
                    onClick = {
                        expanded = false
                        holder.workspaceTab = tab
                    },
                )
            }
        }
    }
}

private fun LazyListScope.songProperties(
    holder: LibraryHolder,
    detail: SongDetailState,
) {
    item {
        NameEntry("New name", "Rename") { name ->
            holder.act { mode ->
                holder.models.detail
                    .rename(detail.id, name, mode)
                    ?.notice
            }
        }
    }
    item {
        PrincipalKeySelector(holder, detail)
    }
    item {
        if (holder.editMode) {
            DestructiveButton("Delete", "Delete ${detail.name}") {
                holder.act { mode ->
                    holder.models.songs
                        .deleteSong(detail.id, mode)
                        .notice
                }
            }
        }
    }
}
