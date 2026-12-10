package scoremap.exchange

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import scoremap.library.GraphSection
import scoremap.library.GraphSet
import scoremap.library.GraphSong
import scoremap.library.IdSource
import scoremap.library.ImportCommands
import scoremap.library.Library
import scoremap.library.Mode
import scoremap.library.Outcome
import scoremap.library.TransferGraph

public class TransferArtworkCodecTest {
    private val graph =
        TransferGraph(
            listOf(
                GraphSong(
                    "song",
                    "Example",
                    listOf(GraphSection("Intro", 1, performanceSetup = "Rhodes / Brass")),
                ),
            ),
            GraphSet("Band", listOf("song"), LOGO),
        )

    @Test
    public fun completeSetImageAndSetupTravelThroughTheVersionedPackageAndIndependentImport() {
        val encoded = TransferCodec.encode(graph)
        assertTrue(encoded.contains("\"version\":8"))
        assertEquals(DecodeOutcome.Decoded(graph), TransferCodec.decode(encoded))
        var id = 0
        val imported =
            (
                ImportCommands.importGraph(Library.empty(), Mode.EDIT, graph, IdSource { "copy-${id++}" })
                    as Outcome.Accepted
            ).value
        assertEquals(LOGO, imported.sets.single().artwork)
        assertEquals(
            "Rhodes / Brass",
            imported.songs
                .single()
                .sections
                .single()
                .performanceSetup,
        )
        assertEquals(listOf(imported.songs.single().id), imported.sets.single().songIds)
    }

    @Test
    public fun unsupportedVersionOrCorruptArtworkIsRefusedBeforeActivation() {
        val encoded = TransferCodec.encode(graph)
        assertTrue(TransferCodec.decode(encoded.replace("\"version\":8", "\"version\":7")) is DecodeOutcome.Rejected)
        assertTrue(TransferCodec.decode(encoded.replace(LOGO, "invalid")) is DecodeOutcome.Rejected)
        assertTrue(TransferCodec.decode(encoded.replace("\"version\":8", "\"version\":99")) is DecodeOutcome.Rejected)
    }
}

private const val LOGO =
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAAAXNSR0IArs4c6QAAAARnQU1BAACxjwv8YQU" +
        "AAAAJcEhZcwAADsMAAA7DAcdvqGQAAAALSURBVBhXY2AAAgAABQABqtXIUQAAAABJRU5ErkJggg=="
