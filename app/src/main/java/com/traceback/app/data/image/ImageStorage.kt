package com.traceback.app.data.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

/**
 * Copies images picked from the gallery into the app's private storage and
 * manages their lifecycle. Images are downsampled and compressed to keep the
 * app footprint reasonable.
 */
class ImageStorage(private val context: Context) {

    private val imagesDir: File
        get() = File(context.filesDir, "images").apply { mkdirs() }

    fun file(name: String): File? {
        if (!isSafeImageName(name)) return null
        return try {
            val dir = imagesDir.canonicalFile
            val candidate = File(dir, name).canonicalFile
            if (candidate.parentFile == dir) candidate else null
        } catch (error: IOException) {
            null
        }
    }

    /** Copies [uri] into app storage and returns the stored file name. */
    suspend fun save(uri: Uri): String = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Could not read the selected image.")
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_EDGE)
        }

        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IOException("Could not read the selected image.")

        val scaled = scaleDown(bitmap, MAX_EDGE)
        if (scaled !== bitmap) bitmap.recycle()

        val name = "${UUID.randomUUID()}.jpg"
        val target = file(name) ?: throw IOException("Could not create the image file.")
        try {
            FileOutputStream(target).use { output ->
                scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            }
        } finally {
            scaled.recycle()
        }
        name
    }

    /** Deletes a stored image, ignoring missing files. */
    fun delete(name: String?) {
        if (name.isNullOrBlank()) return
        file(name)?.delete()
    }

    companion object {
        const val MAX_EDGE = 1600
        const val JPEG_QUALITY = 85

        /** True only for a plain file name that stays inside the images directory. */
        fun isSafeImageName(name: String): Boolean =
            name.isNotBlank() &&
                name != "." &&
                name != ".." &&
                !name.contains('/') &&
                !name.contains('\\')

        /** Power-of-two sample size so the decoded bitmap stays near [maxEdge]. */
        fun sampleSize(width: Int, height: Int, maxEdge: Int): Int {
            var sample = 1
            while (width / sample > maxEdge || height / sample > maxEdge) {
                sample *= 2
            }
            return sample
        }

        private fun scaleDown(bitmap: Bitmap, maxEdge: Int): Bitmap {
            val longest = maxOf(bitmap.width, bitmap.height)
            if (longest <= maxEdge) return bitmap

            val ratio = maxEdge.toFloat() / longest
            val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
            val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(bitmap, width, height, true)
        }
    }
}
