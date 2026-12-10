package scoremap.app

import android.content.Context
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import scoremap.android.MainActivity
import scoremap.android.ScoreMapStores
import scoremap.feature.library.LibraryModels
import scoremap.feature.library.Notice
import scoremap.library.Mode
import java.util.UUID

/** Ordered sets and retained history on the real screen, backed by real Room on the managed device. */
@RunWith(AndroidJUnit4::class)
public class SetsAndHistoryTest {
    @get:Rule
    public val compose: ComposeTestRule = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = "and07-sets-${UUID.randomUUID()}.db"

    @After
    public fun removeOnlyTheOwnedDatabase() {
        context.deleteDatabase(databaseName)
    }

    @Test
    public fun anOrderedSetSurvivesReorderingDeletionRestoreAndARestart() {
        val first = launch()
        create("Song name", "Create song", "Autumn Leaves")
        create("Song name", "Create song", "Blue Bossa")
        create("Set name", "Create set", "Friday")
        click("Edit set Friday")
        click("Add Autumn Leaves to Friday")
        click("Add Blue Bossa to Friday")
        waitForText("2. Blue Bossa")
        click("Move up Blue Bossa in Friday")
        waitForText("1. Blue Bossa")
        click("Delete set Friday")
        click("Confirm Delete set Friday")
        waitForText("Set deleted. It can be restored.")
        click("Create in library")
        click("Recently deleted")
        click("Restore set Friday")
        waitForText("Set restored.")
        first.close()
        ScoreMapStores.close(databaseName)
        launch().use {
            click("Open set Friday")
            compose.waitForDescription("Open Blue Bossa from Friday")
            compose.waitForDescription("Open Autumn Leaves from Friday")
            val blue = compose.onNodeWithContentDescription("Open Blue Bossa from Friday").fetchSemanticsNode()
            val autumn = compose.onNodeWithContentDescription("Open Autumn Leaves from Friday").fetchSemanticsNode()
            org.junit.Assert.assertTrue(blue.positionInRoot.y < autumn.positionInRoot.y)
        }
    }

    @Test
    public fun everyRetainedRevisionCanBeInspectedAndRestoredAsANewOne() {
        launch().use { scenario ->
            lateinit var models: LibraryModels
            scenario.onActivity { models = it.models }
            create("Song name", "Create song", "Old title")
            editSong("Old title")
            create("New name", "Rename", "New title")
            waitForText("New title")
            create("Section name", "Add section", "Verse", shows = "Section: Verse x1")
            val song =
                models.songs
                    .load(Mode.EDIT)
                    .songs
                    .single()
            val current = checkNotNull(models.detail.load(song.id))
            assertEquals(listOf(1L, 2L, 3L), current.revisions.map { it.number }.sorted())
            val restored = checkNotNull(models.detail.restoreRevision(song.id, 1, Mode.EDIT))
            assertEquals("Old title", restored.name)
            assertEquals(listOf(1L, 2L, 3L, 4L), restored.revisions.map { it.number }.sorted())
        }
    }

    @Test
    public fun theKeyLyricsAndCueAreSavedPerSectionAndSurviveARestart() {
        val first = launch()
        create("Song name", "Create song", "Autumn Leaves")
        editSong("Autumn Leaves")
        create("Section name", "Add section", "Verse", shows = "Section: Verse x1")
        waitForText("Sin definir")
        waitForText("Lyrics: not entered")
        selectKey()
        waitForText("F# menor")
        type("Lyrics for Verse", "Autumn leaves")
        click("Save lyrics: Lyrics for Verse")
        waitForText("Lyrics: Autumn leaves")
        type("Cue for Verse", "Softly")
        click("Save cue: Cue for Verse")
        waitForText("Cue: Softly")
        first.close()
        ScoreMapStores.close(databaseName)
        launch().use {
            editSong("Autumn Leaves")
            waitForText("F# menor")
            waitForText("Lyrics: Autumn leaves")
            waitForText("Cue: Softly")
        }
    }

    @Test
    public fun measuresChordsAndLyricLinksAreEditedAndSurviveARestart() {
        val first = launch()
        create("Song name", "Create song", "Autumn Leaves")
        editSong("Autumn Leaves")
        create("Section name", "Add section", "Verse", shows = "Section: Verse x1")
        type("Lyrics for Verse", "Autumn leaves")
        click("Save lyrics: Lyrics for Verse")
        waitForText("Lyrics: Autumn leaves")
        create("Meter for a new measure of Verse", "Add measure", "3/4", shows = "Measure 1 (3/4): empty")
        create("Chord for measure 1 of Verse", "Add chord", "Dm7 2", shows = "Measure 1 (3/4): Dm7 at 0")
        create("Chord for measure 1 of Verse", "Add chord", "G7", shows = "Measure 1 (3/4): Dm7 at 0, G7 at 2")
        type("Lyric position of Dm7 in measure 1 of Verse", "7")
        click("Save link: Lyric position of Dm7 in measure 1 of Verse")
        waitForText("Dm7: 2 beats, lyric 7")
        first.close()
        ScoreMapStores.close(databaseName)
        launch().use {
            editSong("Autumn Leaves")
            waitForText("Measure 1 (3/4): Dm7 at 0, G7 at 2")
            waitForText("Dm7: 2 beats, lyric 7")
            waitForText("G7: 1 beats, lyric not linked")
        }
    }

    @Test
    public fun aVoicingIsPlayedOnTheKeyboardWithHandsAndSurvivesARestart() {
        val first = launch()
        create("Song name", "Create song", "Autumn Leaves")
        editSong("Autumn Leaves")
        create("Section name", "Add section", "Verse", shows = "Section: Verse x1")
        create("Meter for a new measure of Verse", "Add measure", "", shows = "Measure 1 (4/4): empty")
        create("Chord for measure 1 of Verse", "Add chord", "Dm7 4", shows = "Measure 1 (4/4): Dm7 at 0")
        create("Part name", "Add part", "Right hand", shows = "Part: Right hand")
        click("Edit voicing of Verse, measure 1: Dm7 in Right hand")
        waitForText("Voicing: Verse, measure 1: Dm7, part Right hand")
        click("Enter left hand")
        click("C4 key")
        click("Enter right hand")
        click("E4 key")
        waitForText("Selected: C4 (left), E4 (right)")
        compose.waitForDescription("Staff. Key signature not set. Treble: C4, E4. Bass: none. Durations are not shown.")
        click("Save voicing")
        waitForText("Voicing saved.")
        val summary = "Verse, measure 1: Dm7: C4 (left hand), E4 (right hand)"
        waitForText(summary)
        first.close()
        ScoreMapStores.close(databaseName)
        launch().use {
            editSong("Autumn Leaves")
            waitForText(summary)
        }
    }

    @Test
    public fun aPhraseIsPlayedInOrderWithRestsAndOnlySuppliedTimingAndSurvivesARestart() {
        val first = launch()
        create("Song name", "Create song", "Autumn Leaves")
        editSong("Autumn Leaves")
        create("Part name", "Add part", "Melody", shows = "Part: Melody")
        create("Phrase name for Melody", "Add phrase", "Theme", shows = "Phrase Theme: no steps yet")
        click("Edit phrase Theme of Melody")
        waitForText("Phrase: Theme")
        click("E4 key")
        waitForText("> 1. E4 (right hand), timing not set")
        type("Length in beats (empty if unknown)", "1/2")
        click("Enter left hand")
        compose.waitForDescription("C3 key")
        compose.onNodeWithContentDescription("C3 key").performSemanticsAction(SemanticsActions.OnClick)
        click("Add a rest")
        waitForText("2. C3 (left hand), 1/2 beats")
        waitForText("> 3. rest, 1/2 beats")
        click("Save phrase")
        waitForText("Phrase saved.")
        val summary =
            "Phrase Theme: 1. E4 (right hand), timing not set; 2. C3 (left hand), 1/2 beats; 3. rest, 1/2 beats"
        waitForText(summary)
        first.close()
        ScoreMapStores.close(databaseName)
        launch().use {
            editSong("Autumn Leaves")
            waitForText(summary)
        }
    }

    @Test
    public fun devicesHandsAndBindingsAreEditedAndSurviveARestart() {
        val first = launch()
        create("Song name", "Create song", "Autumn Leaves")
        editSong("Autumn Leaves")
        create("Part name", "Add part", "Melody", shows = "Part: Melody")
        create("Device name", "Add device", "Stage piano", shows = "Device: Stage piano, range A0-C8")
        click("Set hand of Melody to left")
        waitForText("Hand of Melody: left")
        create("Range of Melody on Stage piano", "Bind", "C3-C6", shows = "Binding: Melody on Stage piano, C3-C6")
        first.close()
        ScoreMapStores.close(databaseName)
        launch().use {
            editSong("Autumn Leaves")
            waitForText("Hand of Melody: left")
            waitForText("Binding: Melody on Stage piano, C3-C6")
            click("Remove binding of Melody on Stage piano C3-C6")
            click("Confirm Remove binding of Melody on Stage piano C3-C6")
            waitForText("Saved.")
        }
    }

    @Test
    public fun theSongSheetShowsKeyChordsAndAlignedLyricsInAFocusedView() {
        launch().use {
            create("Song name", "Create song", "Autumn Leaves")
            editSong("Autumn Leaves")
            create("Section name", "Add section", "Verse", shows = "Section: Verse x1")
            selectKey()
            type("Lyrics for Verse", "Autumn leaves")
            click("Save lyrics: Lyrics for Verse")
            waitForText("Lyrics: Autumn leaves")
            create("Meter for a new measure of Verse", "Add measure", "", shows = "Measure 1 (4/4): empty")
            create("Chord for measure 1 of Verse", "Add chord", "Dm7 2", shows = "Measure 1 (4/4): Dm7 at 0")
            create("Chord for measure 1 of Verse", "Add chord", "G7 2", shows = "Measure 1 (4/4): Dm7 at 0, G7 at 2")
            type("Lyric position of Dm7 in measure 1 of Verse", "0")
            click("Save link: Lyric position of Dm7 in measure 1 of Verse")
            waitForText("Dm7: 2 beats, lyric 0")
            type("Lyric position of G7 in measure 1 of Verse", "7")
            click("Save link: Lyric position of G7 in measure 1 of Verse")
            waitForText("G7: 2 beats, lyric 7")
            click("Open song sheet of Autumn Leaves")
            waitForText("F# menor")
            waitForText("| Dm7 G7 |")
            waitForText("Dm7    G7")
            waitForText("Autumn leaves")
            click("Close current view")
            waitForText("Autumn Leaves")
        }
    }

    @Test
    public fun cancellingTheKeyboardLeavesTheStoredVoicingUntouched() {
        launch().use {
            create("Song name", "Create song", "Autumn Leaves")
            editSong("Autumn Leaves")
            create("Section name", "Add section", "Verse", shows = "Section: Verse x1")
            create("Meter for a new measure of Verse", "Add measure", "", shows = "Measure 1 (4/4): empty")
            create("Chord for measure 1 of Verse", "Add chord", "C", shows = "Measure 1 (4/4): C at 0")
            create("Part name", "Add part", "Pad", shows = "Part: Pad")
            click("Edit voicing of Verse, measure 1: C in Pad")
            click("C4 key")
            waitForText("Selected: C4 (right)")
            click("Cancel voicing")
            waitForText("Verse, measure 1: C: not played")
        }
    }

    @Test
    public fun performanceModeRefusesToCreateASet() {
        launch().use { scenario ->
            lateinit var models: LibraryModels
            scenario.onActivity { models = it.models }
            val refused = models.sets.createSet("Refused", Mode.PERFORMANCE)
            assertEquals(Notice.EDIT_MODE_REQUIRED, refused.notice)
            assertEquals(emptyList<String>(), refused.sets.map { it.name })
        }
    }

    private fun launch(): ActivityScenario<MainActivity> =
        ActivityScenario.launch(
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_DATABASE, databaseName),
        )

    private fun create(
        label: String,
        button: String,
        text: String,
        shows: String = text,
    ) {
        when (button) {
            "Create song", "Create set" -> {
                click("Create in library")
                click(if (button == "Create song") "New song" else "New set")
            }
        }
        waitForText(label)
        compose.onNodeWithText(label).performTextInput(text)
        compose.onNodeWithText(button).performClick()
        waitForText(shows)
    }

    private fun click(description: String) = compose.clickControl(description)

    private fun editSong(name: String) {
        click("Open $name")
        click("Edit song $name")
    }

    private fun selectKey() {
        click("Show Song details")
        click("Tonalidad principal: Sin definir")
        click("F# menor")
        click("Save principal key")
        waitForText("Saved.")
        click("Show Music")
    }

    private fun type(
        label: String,
        text: String,
    ) {
        waitForText(label)
        compose.onNodeWithText(label).performTextInput(text)
    }

    private fun waitForText(text: String) = compose.waitForText(text)

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
    }
}
