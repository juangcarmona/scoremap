package scoremap.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import scoremap.library.SetDetails

internal fun LazyListScope.setEditorSection(holder: LibraryHolder) {
    val state = holder.sets ?: return
    val selection = holder.collection as? LibraryScope.Set
    val set = state.sets.firstOrNull { it.id == selection?.id } ?: return
    val model = holder.models.sets
    item {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SetArtworkThumbnail(set)
            Text(set.name, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            ActionButton("Done", "Close set editor", style = ActionStyle.PRIMARY) { holder.editingSet = false }
        }
        SheetEntry("Set name: ${set.name}", set.name, "Save name", multiline = false) { name ->
            holder.act { mode -> model.updateDetails(set, SetDetails(name, set.artwork), mode).notice }
        }
        SetArtworkPicker(holder, set)
    }
    itemsIndexed(set.members, key = { _, member -> "member-${member.id}" }) { index, member ->
        NamedRow("${index + 1}. ${member.name}") {
            if (index > 0) {
                ActionButton("Up", "Move up ${member.name} in ${set.name}") {
                    holder.act { mode -> model.moveMember(set.id, member.id, -1, mode).notice }
                }
            }
            if (index < set.members.lastIndex) {
                ActionButton("Down", "Move down ${member.name} in ${set.name}") {
                    holder.act { mode -> model.moveMember(set.id, member.id, 1, mode).notice }
                }
            }
            DestructiveButton("Remove", "Remove ${member.name} from ${set.name}") {
                holder.act { mode -> model.removeMember(set.id, member.id, mode).notice }
            }
        }
    }
    val memberIds = set.members.map { it.id }.toSet()
    val available = state.songs.filterNot { it.id in memberIds }
    if (available.isNotEmpty()) item { Text("Add existing songs", style = MaterialTheme.typography.titleMedium) }
    items(available, key = { "available-${it.id}" }) { song ->
        NamedRow(song.name) {
            ActionButton("Add", "Add ${song.name} to ${set.name}") {
                holder.act { mode -> model.addMember(set.id, song.id, mode).notice }
            }
        }
    }
    item {
        DestructiveButton("Delete set", "Delete set ${set.name}") {
            holder.act { mode -> model.deleteSet(set.id, mode).notice }
        }
    }
}

internal fun LazyListScope.recoverySection(holder: LibraryHolder) {
    item { Text("Recently deleted", style = MaterialTheme.typography.headlineSmall) }
    items(holder.songs?.deleted.orEmpty(), key = { "song-${it.id}" }) { song ->
        NamedRow(song.name) {
            ActionButton("Restore song", "Restore ${song.name}") {
                holder.act { mode ->
                    holder.models.songs
                        .restoreSong(song.id, mode)
                        .notice
                }
            }
        }
    }
    items(holder.sets?.deleted.orEmpty(), key = { "set-${it.id}" }) { set ->
        NamedRow(set.name) {
            ActionButton("Restore set", "Restore set ${set.name}") {
                holder.act { mode ->
                    holder.models.sets
                        .restoreSet(set.id, mode)
                        .notice
                }
            }
        }
    }
}
