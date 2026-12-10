package scoremap.library

import java.nio.ByteBuffer
import java.util.Base64
import java.util.zip.CRC32

/** A bounded app-owned PNG thumbnail, embedded in the set's atomic durable content. */
public object SetArtwork {
    public const val MAX_BYTES: Int = 256 * 1024
    public const val MAX_EDGE: Int = 512
    private const val SIGNATURE_SIZE = 8
    private const val CHUNK_OVERHEAD = 12
    private const val HEADER_LENGTH = 13
    private const val CHANNEL_BITS = 8
    private const val UNSIGNED_INT = 0xffffffffL

    public fun valid(data: String?): Boolean =
        data == null || (
            data.length <= MAX_BYTES * 2 &&
                runCatching {
                    val bytes = Base64.getDecoder().decode(data)
                    require(bytes.size <= MAX_BYTES && data.startsWith("iVBORw0KGgo"))
                    chunksValid(bytes)
                }.getOrDefault(false)
        )

    private fun chunksValid(bytes: ByteArray): Boolean {
        val input = ByteBuffer.wrap(bytes)
        require(input.remaining() >= SIGNATURE_SIZE)
        input.position(SIGNATURE_SIZE)
        var first = true
        var pixels = false
        while (input.remaining() >= CHUNK_OVERHEAD) {
            val length = input.int
            require(length >= 0 && length <= input.remaining() - SIGNATURE_SIZE)
            val type = ByteArray(Int.SIZE_BYTES).also(input::get)
            val content = ByteArray(length).also(input::get)
            val crc =
                CRC32()
                    .apply {
                        update(type)
                        update(content)
                    }.value
            require(crc == (input.int.toLong() and UNSIGNED_INT))
            val name = type.toString(Charsets.US_ASCII)
            require(!first || headerValid(name, content))
            first = false
            if (name == "IDAT") pixels = true
            if (name == "IEND") return length == 0 && !input.hasRemaining() && pixels
        }
        return false
    }

    private fun headerValid(
        name: String,
        data: ByteArray,
    ): Boolean {
        if (name != "IHDR" || data.size != HEADER_LENGTH) return false
        val header = ByteBuffer.wrap(data)
        return header.int in 1..MAX_EDGE && header.int in 1..MAX_EDGE && data[SIGNATURE_SIZE].toInt() == CHANNEL_BITS
    }
}

public data class SetDetails(
    val name: String,
    val artwork: String?,
)
