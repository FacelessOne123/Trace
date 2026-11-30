package com.traceback.app.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionCompareTest {

    @Test
    fun newerPatchIsDetected() {
        assertTrue(AppUpdater.isNewerVersion("1.0.9", "1.0.8"))
    }

    @Test
    fun olderVersionIsRejected() {
        assertFalse(AppUpdater.isNewerVersion("1.0.7", "1.0.8"))
    }

    @Test
    fun sameVersionIsRejected() {
        assertFalse(AppUpdater.isNewerVersion("1.0.8", "1.0.8"))
    }

    @Test
    fun tagPrefixAndMissingPartsAreHandled() {
        assertTrue(AppUpdater.isNewerVersion("v1.0.9", "1.0"))
        assertFalse(AppUpdater.isNewerVersion("v1.0", "1.0.0"))
        assertTrue(AppUpdater.isNewerVersion("v2.0", "1.9.9"))
    }
}
