package com.bruhmomentumtr.wearfiles.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MimeTypeMatcherTest {

    @Test
    fun mimeTypeForFileName_mapsCommonExtensionsAndDirectories() {
        assertEquals(MimeTypeMatcher.MIME_TYPE_DIR, MimeTypeMatcher.mimeTypeForFileName("Docs", isDirectory = true))
        assertEquals("text/plain", MimeTypeMatcher.mimeTypeForFileName("readme.TXT"))
        assertEquals("application/json", MimeTypeMatcher.mimeTypeForFileName("config.json"))
        assertEquals("image/png", MimeTypeMatcher.mimeTypeForFileName("watchface.png"))
        assertEquals("application/vnd.android.package-archive", MimeTypeMatcher.mimeTypeForFileName("app.apk"))
        assertEquals(MimeTypeMatcher.MIME_TYPE_OCTET_STREAM, MimeTypeMatcher.mimeTypeForFileName("no_extension"))
    }

    @Test
    fun matches_handlesExactWildcardAndMultiMimeFilters() {
        assertTrue(MimeTypeMatcher.matches("image/png", emptyList()))
        assertTrue(MimeTypeMatcher.matches("image/png", listOf("*/*")))
        assertTrue(MimeTypeMatcher.matches("image/png", listOf("image/*")))
        assertTrue(MimeTypeMatcher.matches("application/pdf", listOf("text/plain", "application/pdf")))
        assertFalse(MimeTypeMatcher.matches("audio/mpeg", listOf("image/*", "video/*")))
    }

    @Test
    fun previewClassification_identifiesTextAndImages() {
        assertTrue(MimeTypeMatcher.isTextPreviewable("notes.md", "text/markdown"))
        assertTrue(MimeTypeMatcher.isTextPreviewable("data.json", "application/json"))
        assertFalse(MimeTypeMatcher.isTextPreviewable("archive.zip", "application/zip"))
        assertTrue(MimeTypeMatcher.isImagePreviewable("image/jpeg"))
        assertFalse(MimeTypeMatcher.isImagePreviewable("application/pdf"))
    }
}
