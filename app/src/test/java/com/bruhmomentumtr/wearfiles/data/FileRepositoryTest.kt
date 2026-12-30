package com.bruhmomentumtr.wearfiles.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val repository = FileRepository(ioDispatcher = Dispatchers.Unconfined)

    @Test
    fun listDirectory_sortsFoldersFirstAndFiltersHiddenAndMime() = runTest {
        val root = tempFolder.newFolder("storage")
        File(root, "z_folder").mkdirs()
        File(root, ".hidden.txt").writeText("secret")
        File(root, "alpha.png").writeBytes(byteArrayOf(1, 2, 3))
        File(root, "beta.txt").writeText("hello")

        val filtered = repository.listDirectory(
            directory = root,
            sortOption = SortOption.NAME_ASC,
            showHidden = false,
            mimeFilters = listOf("text/*"),
            enforceMimeFilter = true
        ).getOrThrow()

        assertEquals(listOf("z_folder", "beta.txt"), filtered.map { it.name })

        val withHidden = repository.listDirectory(
            directory = root,
            sortOption = SortOption.NAME_ASC,
            showHidden = true
        ).getOrThrow()
        assertEquals(4, withHidden.size)
    }

    @Test
    fun crudAndClipboardOperations_workEndToEnd() = runTest {
        val root = tempFolder.newFolder("work")
        val sub = repository.createFolder(root, "Sub").getOrThrow()
        val created = repository.createEmptyFile(root, "memo", "text/plain").getOrThrow()
        assertEquals("memo.txt", created.name)
        created.writeText("wear os files")

        // Copy into Sub
        repository.paste(ClipboardState(ClipboardMode.COPY, listOf(created)), sub).getOrThrow()
        val copied = File(sub, "memo.txt")
        assertTrue(copied.exists())
        assertEquals("wear os files", copied.readText())

        // Rename copied file
        val renamed = repository.rename(copied, "renamed.txt").getOrThrow()
        assertTrue(renamed.exists())
        assertFalse(copied.exists())

        // Read text preview
        val preview = repository.readTextPreview(renamed).getOrThrow()
        assertFalse(preview.isBinary)
        assertFalse(preview.isTruncated)
        assertEquals("wear os files", preview.content)

        // Delete original
        val deletedCount = repository.delete(listOf(created)).getOrThrow()
        assertEquals(1, deletedCount)
        assertFalse(created.exists())
    }
}
