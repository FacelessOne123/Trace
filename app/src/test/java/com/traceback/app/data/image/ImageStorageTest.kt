package com.traceback.app.data.image

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageStorageTest {

    @Test
    fun smallImagesUseNoSampling() {
        assertEquals(1, ImageStorage.sampleSize(100, 100, 1600))
        assertEquals(1, ImageStorage.sampleSize(1600, 900, 1600))
    }

    @Test
    fun largeImagesAreDownsampledByPowersOfTwo() {
        assertEquals(2, ImageStorage.sampleSize(3200, 1600, 1600))
        assertEquals(4, ImageStorage.sampleSize(6400, 4800, 1600))
    }

    @Test
    fun samplingRoundsUpWhenSlightlyOverLimit() {
        assertEquals(2, ImageStorage.sampleSize(1601, 100, 1600))
    }
}
