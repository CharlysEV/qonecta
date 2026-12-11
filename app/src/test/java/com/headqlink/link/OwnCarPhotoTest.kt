package com.headqlink.link

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/** «Mía» en Mi coche (#155): el recorte apaisado centrado y el submuestreo de las fotos grandes de la cámara. */
class OwnCarPhotoTest {
    @Test
    fun portraitPhotoKeepsTheMiddleBand() {
        assertArrayEquals(intArrayOf(0, 1156, 3000, 1688), OwnCarPhoto.cropRect(3000, 4000, OwnCarPhoto.ASPECT))
    }

    @Test
    fun wideLandscapeIsCutAtTheSides() {
        assertArrayEquals(intArrayOf(1111, 0, 1778, 1000), OwnCarPhoto.cropRect(4000, 1000, OwnCarPhoto.ASPECT))
    }

    @Test
    fun alreadyWidescreenIsUntouchedAndEmptyDoesNotCrash() {
        assertArrayEquals(intArrayOf(0, 0, 1920, 1080), OwnCarPhoto.cropRect(1920, 1080, OwnCarPhoto.ASPECT))
        assertArrayEquals(intArrayOf(0, 0, 0, 0), OwnCarPhoto.cropRect(0, 0, OwnCarPhoto.ASPECT))
    }

    @Test
    fun sampleKeepsTheLongSideAboveTheLimit() {
        assertEquals(1, OwnCarPhoto.sampleFor(4000, 3000, 2560))
        assertEquals(2, OwnCarPhoto.sampleFor(8000, 6000, 2560))
        assertEquals(1, OwnCarPhoto.sampleFor(800, 600, 2560))
    }
}
