package com.bruhmomentumtr.wearfiles.provider

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DocumentIdCodecTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun encodeAndDecode_roundTripsRootAndNestedFile() {
        val primary = tempFolder.newFolder("primary")
        val appFiles = tempFolder.newFolder("app_files")
        val nestedDir = File(primary, "Documents/notes").apply { mkdirs() }
        val file = File(nestedDir, "todo.txt").apply { writeText("hello") }

        val codec = DocumentIdCodec(
            mapOf(
                DocumentIdCodec.ROOT_PRIMARY to primary,
                DocumentIdCodec.ROOT_APP_FILES to appFiles
            )
        )

        assertEquals("primary:", codec.encode(primary))
        assertEquals("primary:Documents/notes/todo.txt", codec.encode(file))
        assertEquals(primary.canonicalFile, codec.decode("primary:"))
        assertEquals(file.canonicalFile, codec.decode("primary:Documents/notes/todo.txt"))
    }

    @Test
    fun decode_rejectsPathTraversalAndUnknownRoot() {
        val primary = tempFolder.newFolder("primary")
        val outside = tempFolder.newFile("secret.txt")
        val codec = DocumentIdCodec(mapOf(DocumentIdCodec.ROOT_PRIMARY to primary))

        assertNull(codec.decode("primary:../secret.txt"))
        assertNull(codec.decode("primary:sub/../../secret.txt"))
        assertNull(codec.decode("unknown:file.txt"))
        assertNull(codec.decode("malformed_no_colon"))
        assertNull(codec.encode(outside))
    }

    @Test
    fun isChildDocument_enforcesTreeContainment() {
        val primary = tempFolder.newFolder("primary")
        val docs = File(primary, "Documents").apply { mkdirs() }
        val docs2 = File(primary, "DocumentsBackup").apply { mkdirs() }
        val child = File(docs, "sub/file.txt").apply {
            parentFile?.mkdirs()
            writeText("ok")
        }
        val sibling = File(docs2, "other.txt").apply { writeText("nope") }

        val codec = DocumentIdCodec(mapOf(DocumentIdCodec.ROOT_PRIMARY to primary))
        val docsId = codec.encode(docs)!!
        val childId = codec.encode(child)!!
        val siblingId = codec.encode(sibling)!!

        assertTrue(codec.isChildDocument(docsId, docsId))
        assertTrue(codec.isChildDocument(docsId, childId))
        assertFalse(codec.isChildDocument(docsId, siblingId))
        assertFalse(codec.isChildDocument(childId, docsId))
    }
}
