package scoremap.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import scoremap.android.MainActivity
import scoremap.android.ScoreMapStores
import scoremap.feature.library.LibraryModels
import scoremap.feature.library.LibraryScreen
import scoremap.feature.library.MidiNoteSource
import scoremap.feature.library.MidiNoteSourceProvider
import scoremap.feature.library.ScoreMapTheme
import scoremap.library.Hand
import scoremap.library.Mode
import scoremap.library.PerformedNote
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
public class CompactConsoleTest {
    @get:Rule
    public val compose: androidx.compose.ui.test.junit4.ComposeTestRule = createEmptyComposeRule()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = "compact-console-${UUID.randomUUID()}.db"

    @After
    public fun removeOnlyOwnedSyntheticData() {
        ScoreMapStores.close(databaseName)
        context.deleteDatabase(databaseName)
        context.deleteSharedPreferences("scoremap-settings-$databaseName")
    }

    @Test
    public fun principalKeySurvivesRestartAndHistoryIsAbsent() {
        val scenario = launch()
        openSyntheticSong()
        compose.onNodeWithText("History").assertDoesNotExist()
        chooseKey()
        scenario.close()
        ScoreMapStores.close(databaseName)
        launch().use {
            compose.waitForDescription("Open Synthetic console")
            compose.onNodeWithContentDescription("Open Synthetic console").performClick()
            compose.clickControl("Edit song Synthetic console")
            compose.waitForDescription("Show Song details")
            compose.onNodeWithContentDescription("Show Song details").performClick()
            compose.waitForDescription("Tonalidad principal: Eb mayor")
            capture("compact-details")
            lateinit var models: LibraryModels
            it.onActivity { activity -> models = activity.models }
            seedKeyboards(models)
            disableOctaveColorsInDarkAppearance()
            compose.clickControl("Open Synthetic console")
            compose.waitForText("INTRO")
            compose.waitForText("| Eb | Bb | Ab | Bb |")
            compose.onAllNodes(hasContentDescription("Choose voicing for Bb")).assertCountEquals(1)
            capture("compact-sheet")
            compose.clickControl("Choose voicing for Bb")
            compose.waitForText("Bar 4, chord 1")
            compose.clickControl("Voicing 2")
            compose.waitForDescription("D6 key, right hand")
            compose.onNodeWithContentDescription("Split keyboards at middle C").performClick()
            capture("compact-sheet-split")
        }
    }

    @Test
    public fun preferencesAndProtectedModeDoNotChangeTheKey() {
        launch().use {
            openSyntheticSong()
            chooseKey()
            backToLibrary()
            compose.onNodeWithContentDescription("Open application settings").performClick()
            compose.waitForDescription("Note names: Do / Mib")
            compose.onNodeWithContentDescription("Note names: Do / Mib").performClick()
            compose.onNodeWithContentDescription("Appearance: Light").performClick()
            capture("compact-settings-light")
            compose.onNodeWithContentDescription("Appearance: Dark").performClick()
            capture("compact-settings-dark")
            compose.onNodeWithContentDescription("Close current view").performClick()
            compose.clickControl("Open Synthetic console")
            compose.waitForText("Mi♭ mayor")
            compose.onNodeWithContentDescription("Tonalidad principal: Mi♭ mayor").assertDoesNotExist()
            capture("compact-protected")
        }
    }

    @Test
    public fun sketchEditsAChordDirectlyAndClearsAKeyAssignedToBothHands() {
        launch().use { scenario ->
            lateinit var models: LibraryModels
            scenario.onActivity { models = it.models }
            val songId = seedTwoHandedSketch(models)
            scenario.recreate()
            compose.clickControl("Open application settings")
            compose.clickControl("Note names: Do / Mib")
            compose.clickControl("Close current view")
            compose.clickControl("Open Micro intro")
            compose.clickControl("Edit song Micro intro")
            compose.onNodeWithContentDescription("Show Music").assertDoesNotExist()
            compose.onNodeWithContentDescription("Show Parts").assertDoesNotExist()
            compose.clickControl("Edit sketch section Intro")
            compose.onNodeWithText("Repeats").performTextReplacement("2")
            compose.onNodeWithText("Notes").performTextInput("Cut after the first time")
            compose.clickControl("Save sketch section")
            compose.clickControl("Add chord to Intro")
            compose.onNodeWithText("Chord").performTextInput("Sim")
            compose.clickControl("Save sketch chord")
            compose.waitForDescription("Edit piano for Sim, chord 4 of Intro")
            editSecondOccurrence()
            val reopened = models.detail.load(songId)!!
            assertEquals(2, reopened.sections.single().repeats)
            assertEquals("Cut after the first time", reopened.sections.single().cue)
            val events =
                reopened.sections
                    .single()
                    .measures
                    .flatMap { it.events }
            assertEquals(listOf("F#sus2", "F#sus2", "F#sus2", "Bm"), events.map { it.symbol })
            val saved =
                reopened.parts.single().voicings.associate {
                    it.eventId to
                        it.notes.map { n -> n.midi to n.hand }
                }
            assertEquals(listOf(66 to Hand.LEFT, 66 to Hand.RIGHT), saved.getValue(events[0].id))
            assertEquals(listOf(61 to Hand.RIGHT, 66 to Hand.LEFT), saved.getValue(events[1].id))
            assertEquals(listOf(66 to Hand.RIGHT), saved.getValue(events[2].id))
        }
    }

    private fun editSecondOccurrence() {
        compose.onNodeWithText("Fa♯sus2\u00a0[1]\u00a0×2  ·  Fa♯sus2\u00a0[2]  ·  Sim").assertIsDisplayed()
        val piano = compose.onNodeWithContentDescription("Edit piano for Fa♯sus2 [1], chords 1, 2 of Intro")
        piano.assertIsDisplayed()
        piano.assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Left hand: Fa♯4. Right hand: Fa♯4"),
        )
        compose.onNodeWithContentDescription("Edit piano for Fa♯sus2 [2], chord 3 of Intro").assertIsDisplayed()
        capture("sketch-grouped-pianos")
        piano.performClick()
        compose.onNodeWithText("Chord 2").performClick()
        editBothHands()
        compose.waitForDescription("Edit piano for Fa♯sus2 [2], chord 2 of Intro")
        val edited = compose.onNodeWithContentDescription("Edit piano for Fa♯sus2 [2], chord 2 of Intro")
        edited.assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Left hand: Fa♯4. Right hand: Do♯4"),
        )
    }

    @Test
    public fun midiCaptureKeepsBothHandsBelowMiddleCAndReturnsToTouchOnDisconnect() {
        val midi = TestMidiKeyboard()
        launch().use { scenario ->
            lateinit var models: LibraryModels
            scenario.onActivity { models = it.models }
            val songId = seedTwoHandedSketch(models)
            scenario.onActivity { activity ->
                activity.setContent {
                    MidiNoteSourceProvider(midi) {
                        ScoreMapTheme { LibraryScreen(models, ColorPainter(Color.Transparent), {}) }
                    }
                }
            }
            compose.clickControl("Open Micro intro")
            compose.clickControl("Edit song Micro intro")
            compose.clickControl("Edit piano for F#sus2 [2], chord 3 of Intro")
            compose.onNodeWithContentDescription("Capture MIDI").assertDoesNotExist()
            compose.clickControl("Fit all 88 piano keys")
            compose.waitForDescription("Full 88-key piano. Selected: F#4")
            capture("voicing-88-keys")
            compose.clickControl("Zoom in on piano")
            compose.onNodeWithContentDescription("A0 key").performScrollTo().performClick()
            compose.waitForDescription("A0 key, right hand")
            captureMidiHands(scenario, midi)
            compose.onNodeWithContentDescription("Capture MIDI").assertDoesNotExist()
            compose.onNodeWithContentDescription("F3 key").performScrollTo().performClick()
            compose.clickControl("Save voicing")
            compose.waitForDescription("Edit piano for F#sus2 [2], chord 3 of Intro")
            val reopened = models.detail.load(songId)!!
            val third = reopened.chords[2].eventId
            val saved =
                reopened.parts
                    .single()
                    .voicings
                    .single { it.eventId == third }
                    .notes
            assertEquals(
                listOf(48 to Hand.LEFT, 48 to Hand.RIGHT, 52 to Hand.LEFT, 53 to Hand.RIGHT, 55 to Hand.RIGHT),
                saved.map { it.midi to it.hand },
            )
        }
    }

    private fun captureMidiHands(
        scenario: ActivityScenario<MainActivity>,
        midi: TestMidiKeyboard,
    ) {
        scenario.onActivity { midi.connection?.invoke("CK88 test source") }
        compose.clickControl("Enter left hand")
        compose.clickControl("Capture MIDI")
        scenario.onActivity { listOf(48, 52, 48).forEach { midi.note?.invoke(it) } }
        compose.waitForText("Left hand: C3 · E3")
        capture("voicing-midi-left")
        compose.clickControl("Keep MIDI left hand")
        compose.clickControl("Enter right hand")
        compose.clickControl("Capture MIDI")
        scenario.onActivity { listOf(48, 55).forEach { midi.note?.invoke(it) } }
        compose.waitForText("Right hand: C3 · G3")
        scenario.onActivity { midi.connection?.invoke(null) }
        compose.waitForDescription("Enter right hand")
    }

    private class TestMidiKeyboard : MidiNoteSource {
        var connection: ((String?) -> Unit)? = null
        var note: ((Int) -> Unit)? = null

        override fun observe(
            onConnection: (String?) -> Unit,
            onNote: (Int) -> Unit,
        ): AutoCloseable {
            connection = onConnection
            note = onNote
            return AutoCloseable {
                connection = null
                note = null
            }
        }
    }

    @Test
    public fun anUnvoicedSlashChordShowsAnEditableSuggestionWithoutSavingUntilAsked() {
        launch().use { scenario ->
            lateinit var models: LibraryModels
            scenario.onActivity { models = it.models }
            val songId = seedTwoHandedSketch(models)
            scenario.recreate()
            compose.clickControl("Open application settings")
            compose.clickControl("Note names: Do / Mib")
            compose.clickControl("Close current view")
            compose.clickControl("Open Micro intro")
            compose.clickControl("Edit song Micro intro")
            compose.clickControl("Add chord to Intro")
            compose.onNodeWithText("Chord").performTextInput("La#7/Sol#")
            compose.clickControl("Save sketch chord")
            val preview = "Edit piano for La♯7/Sol♯, chord 4 of Intro"
            compose.waitForDescription(preview)
            compose.onNodeWithText("* Suggested voicing").assertIsDisplayed()
            compose.onNodeWithText("La♯7/Sol♯\u00a0*").assertIsDisplayed()
            capture("sketch-suggested-piano")
            compose.clickControl(preview)
            compose.onNodeWithText("Suggested voicing · Save to keep it").assertIsDisplayed()
            compose.waitForDescription("Sol♯2 key, left hand")
            compose.clickControl("Cancel voicing")
            assertEquals(
                3,
                models.detail
                    .load(songId)!!
                    .parts
                    .single()
                    .voicings.size,
            )
            compose.clickControl(preview)
            compose.clickControl("Save voicing")
            compose.waitForDescription(preview)
            compose.onNodeWithText("La♯7/Sol♯\u00a0*").assertDoesNotExist()
            val saved =
                models.detail
                    .load(songId)!!
                    .parts
                    .single()
                    .voicings
                    .single { it.chord == "A#7/G#" }
            assertEquals(listOf(44), saved.notes.filter { it.hand == Hand.LEFT }.map { it.midi })
            assertEquals(listOf(62, 65, 68, 70), saved.notes.filter { it.hand == Hand.RIGHT }.map { it.midi })
        }
    }

    private fun editBothHands() {
        compose.onNodeWithContentDescription("Fa♯4 key, left hand").performScrollTo().performClick()
        compose.waitForDescription("Fa♯4 key")
        compose.onNodeWithContentDescription("Do♯4 key").performScrollTo().performClick()
        compose.waitForDescription("Do♯4 key, right hand")
        compose.clickControl("Enter left hand")
        compose.onNodeWithContentDescription("Fa♯4 key").performScrollTo().performClick()
        compose.waitForDescription("Fa♯4 key, left hand")
        capture("sketch-edit-mini-piano")
        compose.clickControl("Save voicing")
    }

    private fun seedTwoHandedSketch(models: LibraryModels): String {
        val mode = Mode.EDIT
        val song =
            models.songs
                .createSong("Micro intro", mode)
                .songs
                .single()
        val section =
            models.detail
                .addSection(song.id, "Intro", mode)!!
                .sections
                .single()
        models.detail.setKey(song.id, "F# major", mode)
        repeat(3) {
            models.editors.form.addMeasure(song.id, section.id, "4/4", mode)
            val bar =
                models.detail
                    .load(song.id)!!
                    .sections
                    .single()
                    .measures
                    .last()
            models.editors.form.addChord(song.id, section.id, bar.id, "F#sus2 4", mode)
        }
        models.editors.parts.addPart(song.id, "Piano", mode)
        val detail = models.detail.load(song.id)!!
        val part = detail.parts.single().id
        detail.chords.forEachIndexed { index, chord ->
            val hands = if (index < 2) Hand.entries else listOf(Hand.RIGHT)
            models.editors.parts.saveVoicing(song.id, part, chord.eventId, hands.map { PerformedNote(66, it) }, mode)
        }
        return song.id
    }

    private fun launch(): ActivityScenario<MainActivity> =
        ActivityScenario.launch(
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_DATABASE, databaseName),
        )

    private fun openSyntheticSong() {
        compose.clickControl("Create in library")
        compose.clickControl("New song")
        compose.waitForText("Song name")
        compose.onNodeWithText("Song name").performTextInput("Synthetic console")
        compose.onNodeWithText("Create song").performClick()
        compose.waitForDescription("Open Synthetic console")
        compose.onNodeWithContentDescription("Open Synthetic console").performClick()
        compose.clickControl("Edit song Synthetic console")
        compose.waitForDescription("Show Song details")
        compose.onNodeWithContentDescription("Show Song details").performClick()
    }

    private fun chooseKey() {
        compose.waitForDescription("Tonalidad principal: Sin definir")
        compose.onNodeWithContentDescription("Tonalidad principal: Sin definir").performClick()
        compose.onNodeWithText("Eb mayor").performClick()
        compose.onNodeWithContentDescription("Save principal key").performClick()
        compose.waitForText("Saved.")
    }

    private fun disableOctaveColorsInDarkAppearance() {
        backToLibrary()
        compose.onNodeWithContentDescription("Open application settings").performClick()
        compose.waitForDescription("Appearance: Dark")
        compose.onNodeWithContentDescription("Appearance: Dark").performClick()
        compose.onNodeWithContentDescription("Octave colors").performClick()
        compose.onNodeWithContentDescription("Close current view").performClick()
    }

    private fun backToLibrary() {
        repeat(2) { compose.clickControl("Close current view") }
    }

    private fun seedKeyboards(models: LibraryModels) {
        val mode = Mode.EDIT
        val id =
            models.songs
                .load(mode)
                .songs
                .single()
                .id
        models.detail.addSection(id, "Intro", mode)
        val section =
            models.detail
                .load(id)!!
                .sections
                .single()
                .id
        models.detail.setPerformanceSetup(id, section, "Left: Rhodes · Right: Brass", mode)
        models.editors.parts.addPart(id, "Keys", mode)
        val part =
            models.detail
                .load(id)!!
                .parts
                .single()
                .id
        listOf("Eb 4", "Bb 4", "Ab 4", "Bb 4").forEachIndexed { index, chord ->
            models.editors.form.addMeasure(id, section, "4/4", mode)
            val measure =
                models.detail
                    .load(id)!!
                    .sections
                    .single()
                    .measures
                    .last()
                    .id
            models.editors.form.addChord(id, section, measure, chord, mode)
            val event =
                models.detail
                    .load(id)!!
                    .chords
                    .last()
                    .eventId
            val root = listOf(51, 46, 44, 46)[index]
            val rightOctave = if (index == 3) 12 else 0
            models.editors.parts.saveVoicing(
                id,
                part,
                event,
                listOf(
                    PerformedNote(root, Hand.LEFT),
                    PerformedNote(root + 7, Hand.LEFT),
                    PerformedNote(root + 24 + rightOctave, Hand.RIGHT),
                    PerformedNote(root + 28 + rightOctave, Hand.RIGHT),
                ),
                mode,
            )
        }
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        android.os.SystemClock.sleep(700)
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(context.getExternalFilesDir(null), "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }
}
