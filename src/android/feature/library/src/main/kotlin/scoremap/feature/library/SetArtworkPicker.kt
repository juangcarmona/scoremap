package scoremap.feature.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import scoremap.library.Mode
import scoremap.library.SetArtwork
import scoremap.library.SetDetails
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

private const val SOURCE_BYTES = 8 * 1024 * 1024
private const val SOURCE_EDGE = 16384
private const val THUMBNAIL_EDGE = 192
private const val PNG_QUALITY = 100

@Composable
internal fun SetArtworkPicker(
    holder: LibraryHolder,
    set: SetItem,
) {
    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                holder.act { mode ->
                    if (mode != Mode.EDIT) {
                        Notice.EDIT_MODE_REQUIRED
                    } else {
                        val image = readSetArtwork(context, uri)
                        if (image == null) {
                            Notice.INVALID_IMAGE
                        } else {
                            holder.models.sets
                                .updateDetails(set, SetDetails(set.name, image), mode)
                                .notice
                        }
                    }
                }
            }
        }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionButton(if (set.artwork == null) "Choose image" else "Replace image", "Choose image for ${set.name}") {
            picker.launch(arrayOf("image/png", "image/jpeg", "image/webp"))
        }
        if (set.artwork != null) {
            ActionButton("Remove image", "Remove image from ${set.name}") {
                holder.act { mode ->
                    holder.models.sets
                        .updateDetails(set, SetDetails(set.name, null), mode)
                        .notice
                }
            }
        }
    }
}

@Composable
internal fun SetArtworkThumbnail(set: SetItem) {
    val bitmap =
        remember(set.artwork) {
            set.artwork?.let { data ->
                runCatching { Base64.decode(data, Base64.NO_WRAP) }.getOrNull()?.let { bytes ->
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }
            }
        }
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        if (bitmap != null) {
            Image(
                bitmap,
                "Image for ${set.name}",
                Modifier.size(40.dp).padding(4.dp),
                contentScale = ContentScale.Fit,
            )
        } else {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Text(set.name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

private fun readSetArtwork(
    context: Context,
    uri: Uri,
): String? =
    runCatching {
        val bytes =
            context.contentResolver.openInputStream(uri)?.use { it.readBytesUpTo(SOURCE_BYTES) }
                ?: return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth !in 1..SOURCE_EDGE || bounds.outHeight !in 1..SOURCE_EDGE) return@runCatching null
        val options = BitmapFactory.Options()
        while (maxOf(bounds.outWidth, bounds.outHeight) / options.inSampleSize.coerceAtLeast(1) > THUMBNAIL_EDGE) {
            options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return@runCatching null
        try {
            encodeThumbnail(bitmap)
        } finally {
            bitmap.recycle()
        }
    }.getOrNull()

private fun encodeThumbnail(bitmap: Bitmap): String? {
    val scale = (THUMBNAIL_EDGE.toFloat() / maxOf(bitmap.width, bitmap.height)).coerceAtMost(1f)
    val small =
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).roundToInt().coerceAtLeast(1),
            (bitmap.height * scale).roundToInt().coerceAtLeast(1),
            true,
        )
    val bytes =
        ByteArrayOutputStream()
            .also {
                small.compress(
                    Bitmap.CompressFormat.PNG,
                    PNG_QUALITY,
                    it,
                )
            }.toByteArray()
    if (small !== bitmap) small.recycle()
    if (bytes.size > SetArtwork.MAX_BYTES) return null
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
}

private fun java.io.InputStream.readBytesUpTo(limit: Int): ByteArray? {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var count = read(buffer)
    while (count >= 0) {
        if (output.size() + count > limit) return null
        output.write(buffer, 0, count)
        count = read(buffer)
    }
    return output.toByteArray()
}
