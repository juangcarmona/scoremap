package scoremap.feature.library

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import scoremap.library.Mode

internal sealed interface LibraryScope {
    data object All : LibraryScope

    data object Unassigned : LibraryScope

    data class Set(
        val id: String,
    ) : LibraryScope
}

internal enum class Creation { SONG, SET }

/** The models one screen uses. */
public class LibraryModels(
    public val songs: LibraryScreenModel,
    public val sets: SetsScreenModel,
    public val detail: SongDetailModel,
    public val attachments: AttachmentsModel,
    public val editors: EditorModels,
)

/** The models of the musical editors: form, performed parts and prepared phrases. */
public class EditorModels(
    public val form: FormModel,
    public val parts: PartsModel,
    public val phrases: PhrasesModel,
    public val arrangement: ArrangementModel,
    public val sheet: SheetModel,
) {
    internal val sketch: SketchModel get() = form.sketch
}

/**
 * Screen-level state. Every action runs off the main thread through the models and is followed by a reload of
 * everything shown, so the screen only ever displays what the store acknowledged.
 */
internal class LibraryHolder(
    val models: LibraryModels,
    private val scope: CoroutineScope,
) {
    var workspaceTab by mutableStateOf("Sketch")
    var sketchPartId by mutableStateOf<String?>(null)
    var collection by mutableStateOf<LibraryScope>(LibraryScope.All)
        private set
    val searchField = TextFieldState()
    val search: String get() = searchField.text.toString()
    var creating by mutableStateOf<Creation?>(null)
    var recovering by mutableStateOf(false)
    var editingSet by mutableStateOf(false)
    var editingSong by mutableStateOf(false)
        private set
    val keyDrafts = mutableStateMapOf<String, String>()
    var songs by mutableStateOf<LibraryScreenState?>(null)
    var sets by mutableStateOf<SetsScreenState?>(null)
    var detail by mutableStateOf<SongDetailState?>(null)
    var openSongId by mutableStateOf<String?>(null)
        private set
    var viewing by mutableStateOf<AttachmentItem?>(null)
    var sheetSongId by mutableStateOf<String?>(null)
    var settingsOpen by mutableStateOf(false)
    internal var editing by mutableStateOf<VoicingEdit?>(null)
    internal var composing by mutableStateOf<PhraseEdit?>(null)
    var busy by mutableStateOf(false)
    var notice by mutableStateOf<Notice?>(null)

    val editMode: Boolean get() = editingSong || editingSet || recovering || creating != null
    val mode: Mode get() = if (editMode) Mode.EDIT else Mode.PERFORMANCE
    val hasOpenSurface: Boolean get() = settingsOpen || openSongId != null || editingSet || recovering

    private val order = Mutex()

    fun openSong(songId: String) {
        if (openSongId == songId) return
        sketchPartId = null
        editingSong = false
        openSongId = songId
        sheetSongId = songId
        detail = null
        notice = null
        refreshSong(songId)
    }

    fun openSheet(songId: String) {
        editingSong = false
        sheetSongId = songId
        // Show the loaded sheet immediately, then pick up edits acknowledged through another model.
        refreshSong(songId, recheck = true)
    }

    fun openSongWorkspace(
        tab: String,
        edit: Boolean,
    ) {
        editingSong = edit
        workspaceTab = tab
        sheetSongId = null
        notice = null
    }

    fun selectCollection(selection: LibraryScope) {
        collection = selection
        searchField.clearText()
        editingSet = false
        notice = null
    }

    fun create(
        kind: Creation,
        name: String,
    ) {
        if (creating != kind || busy) return
        val before =
            sets
                ?.sets
                .orEmpty()
                .map { it.id }
                .toSet()
        act(onLoaded = { result ->
            when (result) {
                Notice.CREATED -> {
                    creating = null
                    selectCollection(LibraryScope.Unassigned)
                    notice = result
                }

                Notice.SET_CREATED -> {
                    creating = null
                    sets?.sets?.firstOrNull { it.id !in before }?.let { selectCollection(LibraryScope.Set(it.id)) }
                    notice = result
                }

                else -> {
                    // The creation dialog retains its input to let the musician retry.
                }
            }
        }) { current ->
            when (kind) {
                Creation.SONG -> models.songs.createSong(name, current).notice
                Creation.SET -> models.sets.createSet(name, current).notice
            }
        }
    }

    private fun refreshSong(
        songId: String,
        recheck: Boolean = false,
    ) {
        scope.launch {
            order.withLock {
                if (openSongId != songId || (!recheck && detail?.id == songId)) return@withLock
                val song = withContext(Dispatchers.IO) { models.detail.loadCurrent(songId) }
                if (openSongId == songId) adoptDetail(song)
            }
        }
    }

    fun closeSurface() {
        when {
            settingsOpen -> {
                settingsOpen = false
            }

            sheetSongId != null -> {
                editingSong = false
                openSongId = null
                detail = null
                sheetSongId = null
                notice = null
            }

            editing != null -> {
                editing = null
            }

            composing != null -> {
                composing = null
            }

            viewing != null -> {
                viewing = null
            }

            editingSet -> {
                editingSet = false
            }

            recovering -> {
                recovering = false
            }

            else -> {
                openSongId?.let(::openSheet)
            }
        }
    }

    private fun adoptDetail(song: SongDetailState?) {
        detail = song
        if (song == null) {
            editingSong = false
            openSongId = null
            sheetSongId = null
        }
    }

    /**
     * Runs [action] with the current mode, then reloads the screen; the action returns what to tell the musician.
     * Actions run one at a time in the order they were requested, so a slow earlier reload can never overwrite
     * the result of a later action.
     */
    fun act(
        onLoaded: (Notice?) -> Unit = {},
        action: (Mode) -> Notice?,
    ) {
        val current = mode
        scope.launch {
            order.withLock {
                busy = true
                notice = null
                try {
                    val open = openSongId
                    val loaded =
                        withContext(Dispatchers.IO) {
                            val result = action(current)
                            Loaded(
                                result,
                                models.songs.load(current),
                                models.sets.load(),
                                open?.let { models.detail.loadCurrent(it) },
                            )
                        }
                    notice = loaded.notice
                    songs = loaded.songs
                    sets = loaded.sets
                    if (openSongId == open) adoptDetail(loaded.detail)
                    val selectedSet = collection as? LibraryScope.Set
                    if (selectedSet != null && loaded.sets.sets.none { it.id == selectedSet.id }) {
                        collection = LibraryScope.All
                        editingSet = false
                    }
                    onLoaded(loaded.notice)
                } finally {
                    busy = false
                }
            }
        }
    }

    private class Loaded(
        val notice: Notice?,
        val songs: LibraryScreenState,
        val sets: SetsScreenState,
        val detail: SongDetailState?,
    )
}
