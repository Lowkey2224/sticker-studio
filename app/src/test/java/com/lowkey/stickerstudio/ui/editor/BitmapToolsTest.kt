package com.lowkey.stickerstudio.ui.editor

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BitmapToolsTest {

    @Test
    fun floodFillRemovesOnlyConnectedMatchingColorWithoutMutatingSource() {
        val white = Color.WHITE
        val red = Color.RED
        val source = bitmap(3, 3, IntArray(9) { if (it == 4) red else white })

        val result = removeColorFloodFill(source, Offset(0f, 0f), 0f)

        assertEquals(Color.TRANSPARENT, result.asAndroidBitmap().getPixel(0, 0))
        assertEquals(Color.TRANSPARENT, result.asAndroidBitmap().getPixel(2, 2))
        assertEquals(red, result.asAndroidBitmap().getPixel(1, 1))
        assertEquals(white, source.asAndroidBitmap().getPixel(0, 0))
    }

    @Test
    fun floodFillDoesNotCrossDifferentColorBarrier() {
        val source = bitmap(
            3,
            1,
            intArrayOf(Color.WHITE, Color.RED, Color.WHITE)
        )

        val result = removeColorFloodFill(source, Offset(0f, 0f), 0f)

        assertEquals(Color.TRANSPARENT, result.asAndroidBitmap().getPixel(0, 0))
        assertEquals(Color.RED, result.asAndroidBitmap().getPixel(1, 0))
        assertEquals(Color.WHITE, result.asAndroidBitmap().getPixel(2, 0))
    }

    @Test
    fun floodFillToleranceIncludesNearbyColors() {
        val nearRed = Color.rgb(250, 0, 0)
        val source = bitmap(
            3,
            1,
            intArrayOf(Color.RED, nearRed, Color.BLUE)
        )

        val exact = removeColorFloodFill(source, Offset(0f, 0f), 0f)
        val tolerant = removeColorFloodFill(source, Offset(0f, 0f), 0.03f)

        assertEquals(nearRed, exact.asAndroidBitmap().getPixel(1, 0))
        assertEquals(Color.TRANSPARENT, tolerant.asAndroidBitmap().getPixel(1, 0))
        assertEquals(Color.BLUE, tolerant.asAndroidBitmap().getPixel(2, 0))
    }

    @Test
    fun floodFillIgnoresOutsideTap() {
        val source = bitmap(1, 1, intArrayOf(Color.WHITE))

        assertSame(source, removeColorFloodFill(source, Offset(2f, 2f), 0.5f))
    }

    @Test
    fun cropBitmapUsesNormalizedBoundsAndPreservesPixels() {
        val colors = IntArray(16) { Color.rgb(it * 10, 0, 0) }
        val source = bitmap(4, 4, colors)

        val result = cropBitmap(source, Rect(1f, 1f, 3f, 3f))

        assertEquals(2, result.width)
        assertEquals(2, result.height)
        assertEquals(colors[5], result.asAndroidBitmap().getPixel(0, 0))
        assertEquals(colors[10], result.asAndroidBitmap().getPixel(1, 1))
        assertSame(source, cropBitmap(source, Rect(0f, 0f, 4f, 4f)))
    }

    @Test
    fun cropBitmapClampsInvertedRectAndKeepsMinimumSize() {
        val source = bitmap(4, 4, IntArray(16) { Color.WHITE })

        val clamped = cropBitmap(source, Rect(3f, 3f, -1f, -1f))
        val minimum = cropBitmap(source, Rect(2f, 2f, 2f, 2f))

        assertEquals(3, clamped.width)
        assertEquals(3, clamped.height)
        assertEquals(1, minimum.width)
        assertEquals(1, minimum.height)
    }

    @Test
    fun cropCornerHitTestingAndDragUseViewToBitmapScale() {
        val crop = Rect(10f, 10f, 90f, 80f)
        val bottomRight = cropCornerPosition(
            crop,
            CropCorner.BOTTOM_RIGHT,
            200f,
            200f,
            100,
            100
        )

        assertEquals(Offset(180f, 160f), bottomRight)
        assertEquals(
            CropCorner.BOTTOM_RIGHT,
            hitTestCropCorner(bottomRight, crop, 200f, 200f, 100, 100, 48f)
        )
        assertNull(
            hitTestCropCorner(
                bottomRight + Offset(48f, 0f),
                crop,
                200f,
                200f,
                100,
                100,
                48f
            )
        )
        assertEquals(
            Rect(10f, 10f, 80f, 70f),
            dragCropCorner(
                crop,
                CropCorner.BOTTOM_RIGHT,
                Offset(-20f, -20f),
                200f,
                200f,
                100,
                100
            )
        )
    }

    private fun bitmap(width: Int, height: Int, colors: IntArray): ImageBitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(colors, 0, width, 0, 0, width, height)
        return bitmap.asImageBitmap()
    }
}
