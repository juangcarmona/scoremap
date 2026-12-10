package scoremap.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import scoremap.data.local.AndroidPdfInspector
import scoremap.data.local.FileBlobStore
import scoremap.feature.library.AppSettingsProvider
import scoremap.feature.library.ArrangementModel
import scoremap.feature.library.AttachmentsModel
import scoremap.feature.library.EditorModels
import scoremap.feature.library.FormModel
import scoremap.feature.library.LibraryModels
import scoremap.feature.library.LibraryScreen
import scoremap.feature.library.LibraryScreenModel
import scoremap.feature.library.PartsModel
import scoremap.feature.library.PhrasesModel
import scoremap.feature.library.ScoreMapTheme
import scoremap.feature.library.SetsScreenModel
import scoremap.feature.library.SheetModel
import scoremap.feature.library.SongDetailModel
import scoremap.library.AttachmentService
import scoremap.library.IdSource
import scoremap.library.LibraryService
import java.util.UUID

/** Composition root: it wires the local Room store and the library service into the screen. */
public class MainActivity : ComponentActivity() {
    /** The models behind the screen; instrumented tests use them to act below the system document picker. */
    public lateinit var models: LibraryModels
        private set

    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val databaseName = intent.getStringExtra(EXTRA_DATABASE) ?: DEFAULT_DATABASE
        val opened =
            try {
                ScoreMapStores.open(this, databaseName)
            } catch (_: IllegalStateException) {
                showLibraryUnavailable()
                return
            }
        val random = IdSource { UUID.randomUUID().toString() }
        val service = LibraryService(opened)
        val blobs = FileBlobStore(java.io.File(filesDir, "attachments-$databaseName"))
        val attachments =
            AttachmentService(service, AndroidPdfInspector(java.io.File(cacheDir, "inspect")), blobs, random)
        models =
            LibraryModels(
                LibraryScreenModel(service, random, random),
                SetsScreenModel(service, random, random),
                SongDetailModel(service, random, random),
                AttachmentsModel(attachments, service, random),
                EditorModels(
                    FormModel(service, random, random),
                    PartsModel(service, random, random),
                    PhrasesModel(service, random, random),
                    ArrangementModel(service, random, random),
                    SheetModel(service),
                ),
            )
        showLibrary(databaseName)
    }

    private fun showLibrary(databaseName: String) {
        setContent {
            val settingsStore =
                remember {
                    val preferences =
                        if (databaseName ==
                            DEFAULT_DATABASE
                        ) {
                            "scoremap-settings"
                        } else {
                            "scoremap-settings-$databaseName"
                        }
                    AndroidAppSettingsStore(getSharedPreferences(preferences, MODE_PRIVATE))
                }
            var settings by remember { mutableStateOf(settingsStore.load()) }
            AppSettingsProvider(settings) {
                ScoreMapTheme {
                    Surface {
                        LibraryScreen(
                            models,
                            brand = painterResource(R.drawable.scoremap_icon),
                            onSettingsChange = {
                                settingsStore.save(it)
                                settings = it
                            },
                            modifier = Modifier.safeDrawingPadding(),
                        )
                    }
                }
            }
        }
    }

    private fun showLibraryUnavailable() {
        setContent {
            ScoreMapTheme {
                Surface(Modifier.safeDrawingPadding()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Library unavailable")
                        Text(
                            "This version cannot open the library. Your stored data has not been reset. " +
                                "Install a compatible version of ScoreMap.",
                        )
                        Button(onClick = { finish() }) { Text("Close") }
                    }
                }
            }
        }
    }

    public companion object {
        /** Lets instrumented tests use their own database instead of the musician's. */
        public const val EXTRA_DATABASE: String = "scoremap.database"
        private const val DEFAULT_DATABASE = "scoremap-library.db"
    }
}
