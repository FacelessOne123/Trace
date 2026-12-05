package com.traceback.app.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.traceback.app.data.image.ImageStorage
import java.io.File

/** Small helpers to decode images for Compose without an image library. */
object ImagePreview {

    fun loadFile(file: File, maxSize: Int = 512): ImageBitmap? =
        if (file.exists()) decodeFile(file, maxSize) else null

    fun loadUri(context: Context, uri: Uri, maxSize: Int = 512): ImageBitmap? = try {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            null
        } else {
            val options = BitmapFactory.Options().apply {
                inSampleSize = ImageStorage.sampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    maxSize
                )
            }
            resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }?.asImageBitmap()
        }
    } catch (error: Exception) {
        null
    }

    private fun decodeFile(file: File, maxSize: Int): ImageBitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = ImageStorage.sampleSize(
                bounds.outWidth,
                bounds.outHeight,
                maxSize
            )
        }
        return BitmapFactory.decodeFile(file.path, options)?.asImageBitmap()
    }
}
