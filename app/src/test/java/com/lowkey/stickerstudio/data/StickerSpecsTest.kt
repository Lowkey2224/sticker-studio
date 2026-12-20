package com.lowkey.stickerstudio.data

import org.junit.Assert.assertEquals
import org.junit.Test

class StickerSpecsTest {
    @Test
    fun targetSize_scalesLandscapeToLongestEdge512() {
        assertEquals(512 to 384, StickerSpecs.targetSize(1024, 768))
    }

    @Test
    fun targetSize_scalesPortraitToLongestEdge512() {
        assertEquals(384 to 512, StickerSpecs.targetSize(768, 1024))
    }

    @Test
    fun targetSize_scalesSquareTo512() {
        assertEquals(512 to 512, StickerSpecs.targetSize(400, 400))
    }

    @Test
    fun targetSize_scalesSmallerImagesToLongestEdge512() {
        assertEquals(512 to 256, StickerSpecs.targetSize(256, 128))
    }

    @Test(expected = IllegalArgumentException::class)
    fun targetSize_rejectsZeroWidth() {
        StickerSpecs.targetSize(0, 512)
    }

    @Test(expected = IllegalArgumentException::class)
    fun targetSize_rejectsNegativeHeight() {
        StickerSpecs.targetSize(512, -1)
    }
}
