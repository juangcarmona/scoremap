package scoremap.feature.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val RENDER_LONG_EDGE = 2500
private const val ZOOM_STEP = 1.5f

/**
 * Shows one page of an attached PDF between page one and the last page, with previous, next and horizontal
 * swipe. The page last viewed is reported so it can be remembered; an unreadable file shows a recoverable message.
 */
@Composable
internal fun PdfViewer(
    attachment: AttachmentItem,
    bytes: ByteArray?,
    onPage: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var page by rememberSaveable(attachment.id) { mutableIntStateOf(attachment.lastPage.coerceIn(1, attachment.pages)) }
    val zoom = remember(attachment.id, page) { PdfPageZoom() }
    var image by remember(attachment.id, page, bytes) { mutableStateOf<ImageBitmap?>(null) }
    var unreadable by remember(attachment.id, page, bytes) { mutableStateOf(bytes == null) }
    LaunchedEffect(attachment.id, page, bytes) {
        if (bytes != null) {
            val rendered = withContext(Dispatchers.IO) { render(context, bytes, page) }
            image = rendered
            unreadable = rendered == null
        }
    }

    fun go(target: Int) {
        val clamped = target.coerceIn(1, attachment.pages)
        if (clamped != page) {
            page = clamped
            onPage(clamped)
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("${attachment.name}: page $page of ${attachment.pages}", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PdfButton("Previous page", page > 1) { go(page - 1) }
            PdfButton("Next page", page < attachment.pages) { go(page + 1) }
            PdfButton("−", zoom.isZoomed, "Zoom out") { zoom.scaleBy(1f / ZOOM_STEP) }
            PdfButton("+", image != null && zoom.canZoomIn, "Zoom in") { zoom.scaleBy(ZOOM_STEP) }
            PdfButton("Fit page", zoom.isZoomed) { zoom.reset() }
            PdfButton("Close PDF", true, onClick = onClose)
        }
        val rendered = image
        if (unreadable) {
            Text("This PDF cannot be shown. Your song and its other data are safe.")
        } else if (rendered == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        } else {
            PdfPageViewport(rendered, "Page $page of ${attachment.pages}", zoom, Modifier.weight(1f)) { go(page + it) }
        }
    }
}

@Composable
private fun PdfButton(
    label: String,
    enabled: Boolean,
    description: String? = null,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier =
            Modifier.heightIn(min = MinTarget).widthIn(min = MinTarget).semantics {
                description?.let { contentDescription = it }
            },
        shape = MaterialTheme.shapes.extraSmall,
    ) { Text(label) }
}

private fun render(
    context: Context,
    bytes: ByteArray,
    page: Int,
): ImageBitmap? {
    val file = File.createTempFile("view-", ".pdf", context.cacheDir)
    return try {
        file.writeBytes(bytes)
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer -> draw(renderer, page) }
        }
    } catch (failure: IOException) {
        failure.message
        null
    } catch (failure: IllegalArgumentException) {
        failure.message
        null
    } catch (failure: IllegalStateException) {
        failure.message
        null
    } finally {
        file.delete()
    }
}

private fun draw(
    renderer: PdfRenderer,
    page: Int,
): ImageBitmap =
    renderer.openPage(page - 1).use { pdfPage ->
        val longest = maxOf(pdfPage.width, pdfPage.height, 1)
        val width = (RENDER_LONG_EDGE.toLong() * pdfPage.width / longest).toInt().coerceAtLeast(1)
        val height = (RENDER_LONG_EDGE.toLong() * pdfPage.height / longest).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)
        pdfPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        bitmap.asImageBitmap()
    }
