package scoremap.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

public class SetArtworkTest {
    private val setId = SetId("set")
    private val song = Song(SongId("song"), "Example", emptyList())
    private val initial =
        Library.restore(
            DurableState(
                listOf(song),
                listOf(MusicSet(setId, "Band", listOf(song.id))),
                emptyList(),
                emptyList(),
                emptySet(),
                emptyMap(),
            ),
        )

    @Test
    public fun onlyBoundedCompletePngImagesAreAdmitted() {
        assertTrue(SetArtwork.valid(null))
        assertTrue(SetArtwork.valid(LOGO))
        assertFalse(SetArtwork.valid("file:///somewhere/logo.png"))
        assertFalse(SetArtwork.valid(LOGO.dropLast(4)))
        assertFalse(SetArtwork.valid(LOGO.replace("qtXIUQ", "atXIUQ")))
        assertFalse(SetArtwork.valid("A".repeat(SetArtwork.MAX_BYTES * 3)))
    }

    @Test
    public fun editGuardStaleRevisionAndInvalidImageRefuseWithoutChangingSet() {
        val details = SetDetails("Renamed", LOGO)
        assertEquals(
            Outcome.Refused(Refusal.PERFORMANCE_MODE),
            SetCommands.updateDetails(initial, Mode.PERFORMANCE, setId, 1, details),
        )
        assertEquals(
            Outcome.Refused(Refusal.STALE_REVISION),
            SetCommands.updateDetails(initial, Mode.EDIT, setId, 0, details),
        )
        assertEquals(
            Outcome.Refused(Refusal.INVALID_IMAGE),
            SetCommands.updateDetails(initial, Mode.EDIT, setId, 1, details.copy(artwork = "bad")),
        )
        assertEquals("Band", initial.sets.single().name)
    }

    @Test
    public fun renamedSetRetainsLogoAcrossDeletionAndRestoreWithoutChangingSongs() {
        val updated =
            (
                SetCommands.updateDetails(initial, Mode.EDIT, setId, 1, SetDetails("Renamed", LOGO))
                    as Outcome.Accepted
            ).value
        assertEquals(initial.songs, updated.songs)
        assertEquals(initial.sets.single().songIds, updated.sets.single().songIds)
        val deleted = (SetCommands.deleteSet(updated, Mode.EDIT, setId, 2) as Outcome.Accepted).value
        val restored =
            (
                SetCommands.restoreSet(deleted, Mode.EDIT, setId, 2, Confirmation.Confirmed)
                    as Outcome.Accepted
            ).value
        assertEquals(LOGO, restored.sets.single().artwork)
        val removed =
            (
                SetCommands.updateDetails(restored, Mode.EDIT, setId, 3, SetDetails("Renamed", null))
                    as Outcome.Accepted
            ).value
        assertEquals(null, removed.sets.single().artwork)
        assertEquals(LOGO, restored.sets.single().artwork)
    }

    @Test
    public fun failedAtomicCommitKeepsTheExistingSetAndImage() {
        val kept = initial.copy(sets = initial.sets.map { it.copy(artwork = LOGO) })
        val store =
            object : LibraryStore {
                override fun load(): StoredLibrary = StoredLibrary(kept, 1)

                override fun acknowledged(commandId: String): Long? = null

                override fun commit(
                    commandId: String,
                    expectedRevision: Long,
                    library: Library,
                ): CommitOutcome = CommitOutcome.Failed("disk full")
            }
        val service = LibraryService(store)
        val result =
            service.execute("failed-image") {
                SetCommands.updateDetails(it, Mode.EDIT, setId, 1, SetDetails("Renamed", null))
            }
        assertEquals(ServiceResult.StorageFailed("disk full"), result)
        assertEquals(kept, LibraryService(store).current().library)
    }
}

private const val LOGO =
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAAAXNSR0IArs4c6QAAAARnQU1BAACxjwv8YQU" +
        "AAAAJcEhZcwAADsMAAA7DAcdvqGQAAAALSURBVBhXY2AAAgAABQABqtXIUQAAAABJRU5ErkJggg=="
