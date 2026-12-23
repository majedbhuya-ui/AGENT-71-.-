package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Encodes a gallery image picked via zero-permission Android Photo Picker into a compact
 * Base64 JPEG thumbnail (< 18 KB) so it syncs cleanly inside Firestore with zero Storage cost
 * and survives app reinstall when signed back in.
 */
object AvatarHelper {
    private const val TARGET_SIZE = 96
    const val MAX_BASE64_LEN = 22_000

    suspend fun encodeGalleryUri(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Could not read image")
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                ?: error("Unsupported image format")

            // Center-crop square
            val edge = min(decoded.width, decoded.height)
            val x = (decoded.width - edge) / 2
            val y = (decoded.height - edge) / 2
            val cropped = Bitmap.createBitmap(decoded, x, y, edge, edge)
            val scaled = Bitmap.createScaledBitmap(cropped, TARGET_SIZE, TARGET_SIZE, true)

            var quality = 78
            var encoded = ""
            while (quality >= 32) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= MAX_BASE64_LEN) break
                quality -= 12
            }
            if (cropped !== decoded) cropped.recycle()
            if (scaled !== cropped) scaled.recycle()
            decoded.recycle()

            check(encoded.isNotEmpty() && encoded.length <= MAX_BASE64_LEN) {
                "Selected image is too large. Please pick a smaller photo."
            }
            encoded
        }
    }

    fun decodeBase64(data: String): Bitmap? {
        if (data.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(data, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}
