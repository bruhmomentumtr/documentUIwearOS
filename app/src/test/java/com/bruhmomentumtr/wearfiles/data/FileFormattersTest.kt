package com.bruhmomentumtr.wearfiles.data

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileFormattersTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun formatSize_formatsAcrossUnits() {
        assertEquals("0 B", FileFormatters.formatSize(0))
        assertEquals("512 B", FileFormatters.formatSize(512))
        assertEquals("1.0 KB", FileFormatters.formatSize(1024))
        assertEquals("1.5 MB", FileFormatters.formatSize((1.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun uniqueFile_avoidsCollisionsPreservingExtension() {
        val dir = tempFolder.newFolder("docs")
        File(dir, "report.txt").writeText("v1")
        File(dir, "report (1).txt").writeText("v2")

        val next = FileFormatters.uniqueFile(dir, "report.txt")
        assertEquals("report (2).txt", next.name)
    }

    @Test
    fun ensureExtensionForMime_appendsOnlyWhenMissing() {
        assertEquals("note.txt", FileFormatters.ensureExtensionForMime("note", "text/plain"))
        assertEquals("note.md", FileFormatters.ensureExtensionForMime("note.md", "text/plain"))
        assertEquals("untitled", FileFormatters.ensureExtensionForMime("..", "application/octet-stream"))
    }
}
