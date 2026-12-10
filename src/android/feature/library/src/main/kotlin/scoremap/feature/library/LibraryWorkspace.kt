package scoremap.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.text.Normalizer
import java.util.Locale

@Composable
internal fun LibraryWorkspace(
    holder: LibraryHolder,
    list: LazyListState,
    rail: LazyListState,
    strip: LazyListState,
) {
    val sets = holder.sets?.sets.orEmpty()
    val destinations =
        remember(sets) {
            listOf(Destination(LibraryScope.All, "Library", "Show library")) +
                sets.map { Destination(LibraryScope.Set(it.id), it.name, "Open set ${it.name}", it) } +
                Destination(LibraryScope.Unassigned, "No set", "Show songs without a set")
        }
    BoxWithConstraints(Modifier.fillMaxHeight()) {
        if (maxWidth >= 840.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyColumn(Modifier.width(196.dp), state = rail, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(destinations) { target ->
                        DestinationButton(holder, target, Modifier.fillMaxWidth())
                    }
                }
                VerticalDivider()
                LibrarySongs(holder, sets, list, Modifier.weight(1f))
            }
        } else {
            Column {
                LazyRow(state = strip, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(destinations) { target -> DestinationButton(holder, target) }
                }
                HorizontalDivider()
                LibrarySongs(holder, sets, list, Modifier.weight(1f))
            }
        }
    }
}

private data class Destination(
    val scope: LibraryScope,
    val name: String,
    val description: String,
    val set: SetItem? = null,
)

@Composable
private fun DestinationButton(
    holder: LibraryHolder,
    target: Destination,
    modifier: Modifier = Modifier,
) {
    val active = holder.collection == target.scope && holder.search.isBlank()
    Surface(
        onClick = { holder.selectCollection(target.scope) },
        modifier =
            modifier.heightIn(min = MinTarget).semantics {
                contentDescription = target.description
                selected = active
            },
        shape = MaterialTheme.shapes.extraSmall,
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            target.set?.let { SetArtworkThumbnail(it) }
            Column {
                Text(target.name, style = MaterialTheme.typography.titleSmall)
                target.set?.let { Text(songCount(it.members.size), style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@Composable
private fun LibrarySongs(
    holder: LibraryHolder,
    sets: List<SetItem>,
    list: LazyListState,
    modifier: Modifier,
) {
    val all = holder.songs?.songs.orEmpty()
    val memberships =
        remember(sets) {
            buildMap<String, List<String>> {
                sets.forEach { set ->
                    set.members.forEach { song -> put(song.id, get(song.id).orEmpty() + set.name) }
                }
            }
        }
    val collection = holder.collection
    val memberSet = (collection as? LibraryScope.Set)?.let { scope -> sets.firstOrNull { it.id == scope.id } }
    val filter = remember(holder.search) { searchText(holder.search.trim()) }
    val searching = filter.isNotEmpty()
    val displayedSet = memberSet?.takeUnless { searching }
    val unassigned = collection == LibraryScope.Unassigned
    val songs =
        remember(all, displayedSet, memberships, filter, unassigned) {
            displayedSet?.members ?: matchSongs(all, memberships, filter, unassigned)
        }
    val title =
        when {
            searching -> "Search results"
            displayedSet != null -> displayedSet.name
            unassigned -> "No set"
            else -> "Library"
        }
    LazyColumn(modifier.fillMaxWidth(), state = list) {
        item("heading") {
            LibraryListHeading(holder, title, songs.size, displayedSet)
        }
        if (searching) {
            items(sets.filter { searchText(it.name).contains(filter) }, key = { "match-${it.id}" }) { set ->
                DestinationButton(
                    holder,
                    Destination(LibraryScope.Set(set.id), set.name, "Open matching set ${set.name}", set),
                    Modifier.fillMaxWidth(),
                )
            }
        }
        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
            val position = (index + 1).takeIf { displayedSet != null }
            SongListButton(holder, song, displayedSet, position, memberships[song.id].orEmpty())
        }
        if (holder.songs != null && songs.isEmpty()) {
            item {
                Text(
                    emptyMessage(searching, displayedSet != null, unassigned),
                    Modifier.padding(8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun matchSongs(
    songs: List<SongItem>,
    memberships: Map<String, List<String>>,
    filter: String,
    unassigned: Boolean,
): List<SongItem> =
    songs
        .filter { song ->
            when {
                filter.isNotEmpty() -> {
                    searchText(song.name).contains(filter) ||
                        memberships[song.id].orEmpty().any { searchText(it).contains(filter) }
                }

                unassigned -> {
                    song.id !in memberships
                }

                else -> {
                    true
                }
            }
        }.sortedBy { searchText(it.name) }

private fun emptyMessage(
    searching: Boolean,
    inSet: Boolean,
    unassigned: Boolean,
): String =
    when {
        searching -> "No matching songs."
        inSet -> "Add songs in Edit set."
        unassigned -> "All songs are in a set."
        else -> "Create a song to start your library."
    }

@Composable
private fun LibraryListHeading(
    holder: LibraryHolder,
    title: String,
    count: Int,
    set: SetItem?,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            if (holder.songs != null) {
                Text(
                    songCount(count),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        set?.let {
            ActionButton("Edit set", "Edit set ${it.name}", style = ActionStyle.PRIMARY) {
                holder.editingSet = true
            }
        }
    }
    HorizontalDivider()
}

private fun searchText(value: String): String =
    Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD).filterNot {
        Character.getType(it) == Character.NON_SPACING_MARK.toInt()
    }

private fun songCount(count: Int): String = if (count == 1) "1 song" else "$count songs"

@Composable
private fun SongListButton(
    holder: LibraryHolder,
    song: SongItem,
    set: SetItem?,
    position: Int?,
    memberships: List<String>,
) {
    Surface(
        onClick = { holder.openSong(song.id) },
        modifier =
            Modifier.fillMaxWidth().heightIn(min = MinTarget).semantics {
                contentDescription = if (set == null) "Open ${song.name}" else "Open ${song.name} from ${set.name}"
            },
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (position != null) {
                Text(position.toString(), Modifier.width(28.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.weight(1f)) {
                Text(song.name, style = MaterialTheme.typography.titleSmall)
                if (set == null && memberships.isNotEmpty()) {
                    Text(
                        memberships.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            song.key?.takeIf { set != null }?.let { key ->
                Text(
                    principalKeyLabel(key, LocalAppSettings.current.notation),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
    HorizontalDivider()
}
