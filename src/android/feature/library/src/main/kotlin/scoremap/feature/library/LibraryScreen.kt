package scoremap.feature.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val PROGRESS_DELAY_MS = 200L

/** Adaptive native library and focused editors, backed by acknowledged local storage. */
@Composable
public fun LibraryScreen(
    models: LibraryModels,
    brand: Painter,
    onSettingsChange: (AppSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val holder = remember(models) { LibraryHolder(models, scope) }
    val list = rememberLazyListState()
    val rail = rememberLazyListState()
    val strip = rememberLazyListState()
    val sheetList = key(holder.openSongId) { rememberLazyListState() }
    val detailsList = key(holder.openSongId, holder.workspaceTab) { rememberLazyListState() }
    LaunchedEffect(holder) { holder.act { null } }
    LaunchedEffect(holder.collection, holder.search) { list.scrollToItem(0) }
    BackHandler(holder.hasOpenSurface) { holder.closeSurface() }
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        LibraryHeader(holder, brand) { holder.settingsOpen = true }
        if (holder.creating == null) holder.notice?.let { NoticeBanner(it) }
        LibraryProgress(holder.songs == null || holder.busy || (holder.openSongId != null && holder.detail == null))
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            LibraryContent(holder, sheetList, detailsList, onSettingsChange) {
                LibraryWorkspace(holder, list, rail, strip)
            }
        }
    }
    holder.creating?.let { CreateEntryDialog(holder, it) }
}

@Composable
private fun LibraryContent(
    holder: LibraryHolder,
    sheetList: LazyListState,
    detailsList: LazyListState,
    onSettingsChange: (AppSettings) -> Unit,
    workspace: @Composable () -> Unit,
) {
    val sheet = holder.sheetSongId
    val editing = holder.editing
    val composing = holder.composing
    val viewing = holder.viewing
    when {
        holder.settingsOpen -> {
            SettingsScreen(onSettingsChange)
        }

        sheet != null && holder.detail != null -> {
            SongSheetScreen(holder, sheet, sheetList)
        }

        sheet != null -> {
            // The progress indicator owns the loading state while the sheet is read.
        }

        editing != null -> {
            VoicingEditor(holder, editing)
        }

        composing != null -> {
            PhraseEditor(holder, composing)
        }

        viewing != null -> {
            PdfViewerHost(holder, viewing)
        }

        holder.recovering -> {
            LazyColumn { recoverySection(holder) }
        }

        holder.editingSet -> {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                setEditorSection(holder)
            }
        }

        holder.openSongId != null -> {
            LazyColumn(state = detailsList, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                songDetailSection(holder)
            }
        }

        else -> {
            workspace()
        }
    }
}

@Composable
private fun LibraryProgress(pending: Boolean) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(pending) {
        if (pending) delay(PROGRESS_DELAY_MS)
        visible = pending
    }
    Box(Modifier.fillMaxWidth().height(2.dp)) {
        if (visible && pending) LinearProgressIndicator(Modifier.fillMaxSize())
    }
}

@Composable
private fun LibraryHeader(
    holder: LibraryHolder,
    brand: Painter,
    onSettings: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            val wideSearch = maxWidth >= 560.dp
            val inLibrary = !holder.hasOpenSurface
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Image(brand, contentDescription = null, modifier = Modifier.size(32.dp))
                    if (wideSearch) Text("ScoreMap", style = MaterialTheme.typography.titleMedium)
                    if (inLibrary && wideSearch) {
                        Box(Modifier.weight(1f)) {
                            SearchLibrary(holder, Modifier.widthIn(max = 360.dp).fillMaxWidth())
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    if (inLibrary) {
                        CreateMenu(holder)
                        ActionButton("Settings", "Open application settings", onClick = onSettings)
                    } else {
                        ClosePerformanceButton("Close current view") { holder.closeSurface() }
                    }
                }
                if (inLibrary && !wideSearch) SearchLibrary(holder, Modifier.fillMaxWidth())
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun SearchLibrary(
    holder: LibraryHolder,
    modifier: Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge
    val label = "Search songs or sets"
    BasicTextField(
        state = holder.searchField,
        modifier = modifier.semantics { contentDescription = label },
        textStyle = style.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        interactionSource = interaction,
        lineLimits = TextFieldLineLimits.SingleLine,
        decorator = { input ->
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = colors.background,
                border = BorderStroke(1.dp, if (focused) colors.primary else colors.outline),
            ) {
                Row(
                    Modifier.heightIn(min = MinTarget).padding(start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f).padding(end = 8.dp, top = 4.dp, bottom = 4.dp)) {
                        if (holder.search.isEmpty()) {
                            Text(
                                label,
                                color = colors.onSurfaceVariant,
                                style = style,
                                maxLines = 1,
                            )
                        }
                        input()
                    }
                    if (holder.search.isNotEmpty()) {
                        ClosePerformanceButton(
                            "Clear search",
                        ) { holder.searchField.clearText() }
                    }
                }
            }
        },
    )
}

@Composable
private fun CreateMenu(holder: LibraryHolder) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        ActionButton("+ Create", "Create in library", style = ActionStyle.PRIMARY) { expanded = true }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("New song") }, onClick = {
                expanded = false
                holder.creating = Creation.SONG
            })
            DropdownMenuItem(text = { Text("New set") }, onClick = {
                expanded = false
                holder.creating = Creation.SET
            })
            if (holder.songs
                    ?.deleted
                    .orEmpty()
                    .isNotEmpty() ||
                holder.sets
                    ?.deleted
                    .orEmpty()
                    .isNotEmpty()
            ) {
                DropdownMenuItem(text = { Text("Recently deleted") }, onClick = {
                    expanded = false
                    holder.recovering = true
                })
            }
        }
    }
}

@Composable
private fun CreateEntryDialog(
    holder: LibraryHolder,
    kind: Creation,
) {
    var name by rememberSaveable(kind) { mutableStateOf("") }
    val song = kind == Creation.SONG
    AlertDialog(
        onDismissRequest = { holder.creating = null },
        title = { Text(if (song) "New song" else "New set") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    name,
                    { name = it },
                    label = { Text(if (song) "Song name" else "Set name") },
                    singleLine = true,
                )
                holder.notice?.let { NoticeBanner(it) }
            }
        },
        confirmButton = {
            if (!holder.busy) {
                val label = if (song) "Create song" else "Create set"
                ActionButton(label, label, style = ActionStyle.PRIMARY) { holder.create(kind, name) }
            }
        },
        dismissButton = { ActionButton("Cancel", "Cancel creation") { holder.creating = null } },
    )
}

@Composable
internal fun NoticeBanner(notice: Notice) {
    val (surface, text) = feedbackColors(notice)
    Surface(color = surface) {
        Text(
            notice.text,
            Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            color = text,
        )
    }
}

@Composable
private fun PdfViewerHost(
    holder: LibraryHolder,
    attachment: AttachmentItem,
) {
    val songId = holder.openSongId
    var bytes by remember(attachment.id) { mutableStateOf<ByteArray?>(null) }
    var loaded by remember(attachment.id) { mutableStateOf(false) }
    LaunchedEffect(attachment.id) {
        bytes = withContext(Dispatchers.IO) { holder.models.attachments.bytes(attachment.sha256) }
        loaded = true
    }
    if (loaded) {
        PdfViewer(
            attachment,
            bytes,
            onPage = { page ->
                if (songId !=
                    null
                ) {
                    holder.act {
                        holder.models.attachments
                            .rememberPage(songId, attachment.id, page)
                            .notice
                    }
                }
            },
            onClose = {
                holder.viewing = null
            },
        )
    }
}
