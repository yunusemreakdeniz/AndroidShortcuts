package com.opentasker.core.actions

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickLookTest {
    @Test
    fun filesAreShownByTheirKind() {
        assertEquals(PreviewKind.IMAGE, previewKindOf("Photos/photo_1.JPG"))
        assertEquals(PreviewKind.PDF, previewKindOf("Files/notlar.pdf"))
        assertEquals(PreviewKind.TEXT, previewKindOf("Files/liste.csv"))
        assertEquals(PreviewKind.OTHER, previewKindOf("Recordings/recording_1.m4a"))
        assertEquals(PreviewKind.OTHER, previewKindOf("README"))
    }
}
