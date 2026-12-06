package com.traceback.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.traceback.app.data.image.ImageStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Small, rounded preview of an item photo. Renders nothing when the item has
 * no image or the image can no longer be read, so callers can lay it out
 * conditionally without reserving empty space.
 */
@Composable
fun ItemThumbnail(
    imagePath: String?,
    imageStorage: ImageStorage,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    cornerRadius: Dp = 12.dp,
    contentDescription: String? = null,
    maxSizePx: Int = 256
) {
    if (imagePath.isNullOrBlank()) return

    val bitmap by produceState<ImageBitmap?>(
        initialValue = null,
        imagePath,
        imageStorage,
        maxSizePx
    ) {
        value = withContext(Dispatchers.IO) {
            imageStorage.file(imagePath)?.let {
                ImagePreview.loadFile(it, maxSize = maxSizePx)
            }
        }
    }

    val image = bitmap ?: return

    Image(
        bitmap = image,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
    )
}
