package scoremap.app

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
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

/** The real library screen on the managed device, backed by real Room. */
@RunWith(AndroidJUnit4::class)
public class LibraryScreenTest {
    @get:Rule
    public val compose: androidx.compose.ui.test.junit4.ComposeTestRule = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = "and07-screen-${UUID.randomUUID()}.db"

    @After
    public fun removeOnlyTheOwnedDatabase() {
        context.deleteDatabase(databaseName)
    }

    @Test
    public fun aCreatedSongSurvivesRecreationAndARestartOfTheActivity() {
        val first = launch()
        createSong("Autumn Leaves")
        first.recreate()
        waitForText("Autumn Leaves")
        first.close()
        ScoreMapStores.close(databaseName)
        launch().use {
            waitForText("Autumn Leaves")
            compose.onNodeWithText("Autumn Leaves").assertIsDisplayed()
        }
    }

    @Test
    public fun deletingIsRecoverableAndRestoreBringsTheSongBack() {
        launch().use {
            createSong("Blue Bossa")
            compose.clickControl("Open Blue Bossa")
            compose.clickControl("Edit song Blue Bossa")
            compose.clickControl("Show Song details")
            compose.clickControl("Delete Blue Bossa")
            compose.clickControl("Confirm Delete Blue Bossa")
            waitForText("Song deleted. It can be restored.")
            compose.clickControl("Create in library")
            compose.clickControl("Recently deleted")
            compose.clickControl("Restore Blue Bossa")
            waitForText("Song restored.")
            compose.clickControl("Close current view")
            compose.clickControl("Show library")
            compose.onNodeWithContentDescription("Open Blue Bossa").assertIsDisplayed()
        }
    }

    @Test
    public fun aSharedSongOpensItsProtectedChordsDirectlyAndSearchListsItOnce() {
        launch().use {
            lateinit var models: LibraryModels
            it.onActivity { activity -> models = activity.models }
            val mode = Mode.EDIT
            val song =
                models.songs
                    .createSong("Blue Bossa", mode)
                    .songs
                    .single()
            models.songs.createSong("Loose song", mode)
            val section =
                models.detail
                    .addSection(song.id, "Verse", mode)!!
                    .sections
                    .single()
            assertEquals(Notice.MEASURE_ADDED, models.editors.form.addMeasure(song.id, section.id, "4/4", mode))
            val measure =
                models.detail
                    .load(song.id)!!
                    .sections
                    .single()
                    .measures
                    .single()
            models.editors.form.addChord(song.id, section.id, measure.id, "Cm7 4", mode)
            val first =
                models.sets
                    .createSet("Combo", mode)
                    .sets
                    .single()
            val second =
                models.sets
                    .createSet("Friday", mode)
                    .sets
                    .last()
            models.sets.addMember(first.id, song.id, mode)
            models.sets.addMember(second.id, song.id, mode)
            it.recreate()
            compose.clickControl("Open set Combo")
            compose.clickControl("Open Blue Bossa from Combo")
            waitForText("VERSE")
            waitForText("| Cm7 |")
            compose.onNodeWithContentDescription("Show Music").assertDoesNotExist()
            compose.onNodeWithContentDescription("Show performed notes").assertDoesNotExist()
            compose.clickControl("Close current view")
            compose.waitForDescription("Open Blue Bossa from Combo")
            compose.clickControl("Open set Friday")
            compose.waitForDescription("Open Blue Bossa from Friday")
            compose.onNodeWithContentDescription("Search songs or sets").performTextInput("bossa")
            compose.waitForDescription("Open Blue Bossa")
            assertEquals(1, compose.onAllNodes(hasContentDescription("Open Blue Bossa")).fetchSemanticsNodes().size)
            compose.clickControl("Show songs without a set")
            compose.waitForDescription("Open Loose song")
            compose.onNodeWithContentDescription("Open Blue Bossa").assertDoesNotExist()
            assertEquals(Notice.EDIT_MODE_REQUIRED, models.songs.createSong("Refused", Mode.PERFORMANCE).notice)
        }
    }

    @Test
    public fun theActionTargetsAreAtLeastFortyEightDipHigh() {
        launch().use {
            createSong("Reachable")
            compose.onNodeWithContentDescription("Create in library").assertHeightIsAtLeast(48.dp)
            compose.onNodeWithContentDescription("Open Reachable").assertHeightIsAtLeast(48.dp)
        }
    }

    private fun launch(): ActivityScenario<MainActivity> =
        ActivityScenario.launch(
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_DATABASE, databaseName),
        )

    private fun createSong(name: String) {
        compose.clickControl("Create in library")
        compose.clickControl("New song")
        waitForText("Song name")
        compose.onNodeWithText("Song name").performTextInput(name)
        compose.onNodeWithText("Create song").performClick()
        waitForText("Song created.")
        waitForText(name)
    }

    private fun waitForText(text: String) = compose.waitForText(text)
}
