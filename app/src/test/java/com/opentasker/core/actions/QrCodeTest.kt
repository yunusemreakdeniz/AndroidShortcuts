package com.opentasker.core.actions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class QrCodeTest {
    @Test
    fun aMadeCodeReadsBackWithTurkishText() {
        val text = "https://örnek.com/çay?şeker=1 ğüİı"
        val (pixels, side) = qrPixels(text, 300)!!
        assertEquals(text, decodeQrPixels(pixels, side, side))
    }

    @Test
    fun wifiDetailsFit() {
        assertNotNull(qrPixels("WIFI:T:WPA;S:Ev;P:gizli-parola;;", 256))
    }

    @Test
    fun aBlankImageHasNoCode() {
        assertNull(decodeQrPixels(IntArray(100 * 100) { -1 }, 100, 100))
    }

    @Test
    fun textBeyondTheLargestCodeIsRefused() {
        assertNull(qrPixels("x".repeat(5000), 256))
    }
}
