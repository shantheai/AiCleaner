package com.example.scanner

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.CleanerDatabase
import com.example.data.database.TrashItemEntity
import com.example.data.repository.CleanerHistoryRepository
import com.example.domain.model.FileCategory
import com.example.domain.model.FileSource
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Robolectric regression tests for v2.3.1 Safe Trash hardening:
 * 1. Atomic DB-before-delete ordering in `moveSafFileToTrash` + clean rollback on delete failure.
 * 2. Automatic SAF `CreateDocument` ("Save As") restore fallback on Android 7-10 & SAF-only devices.
 * 3. Streaming `restoreFromTrashToUri` round-trip integrity and cleanup.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrashVaultSafRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: CleanerDatabase
    private lateinit var repository: CleanerHistoryRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CleanerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CleanerHistoryRepository(database.cleanerDao())
    }

    @After
    fun tearDown() {
        database.close()
        File(context.filesDir, "ai_cleaner_trash").deleteRecursively()
    }

    private fun createTempSourceFile(name: String, content: String): File {
        return File(context.cacheDir, name).apply {
            writeText(content)
        }
    }

    private fun safScannedFile(sourceFile: File): ScannedFile {
        return ScannedFile(
            id = "saf_${sourceFile.name}",
            name = sourceFile.name,
            uriString = Uri.fromFile(sourceFile).toString(),
            absolutePath = null,
            sizeBytes = sourceFile.length(),
            lastModifiedMs = sourceFile.lastModified(),
            mimeType = "text/plain",
            extension = "txt",
            category = FileCategory.DOCUMENTS,
            riskLevel = RiskLevel.REVIEW_FIRST,
            reason = "SAF test doc",
            confidencePercent = 90,
            source = FileSource.SAF_FOLDER,
            folderLabel = "SAF",
            canDeleteDirectly = true
        )
    }

    @Test
    fun moveSafFileToTrash_insertsDbRowBeforeDeletingSourceAndSucceeds(): Unit = runBlocking {
        val src = createTempSourceFile("saf_order_ok.txt", "hello saf trash")
        var dbRowExistedDuringDelete = false
        var trackedPathDuringDelete: String? = null

        val manager = TrashVaultManager(
            context = context,
            historyRepository = repository,
            safDocumentDeleter = { _, _ ->
                // Verify Room row is ALREADY persisted before source delete executes
                val rows = runBlocking { repository.getTrashItemsOnce() }
                dbRowExistedDuringDelete = rows.size == 1 && rows.first().fileName == src.name
                trackedPathDuringDelete = rows.firstOrNull()?.trashPath
                src.delete()
            }
        )

        val ok = manager.moveSafFileToTrash(safScannedFile(src), retentionDays = 15)
        assertTrue(ok)
        assertTrue("DB row must be inserted BEFORE deleteDocument runs", dbRowExistedDuringDelete)
        assertFalse("Source should be removed", src.exists())

        val finalRows = repository.getTrashItemsOnce()
        assertEquals(1, finalRows.size)
        val trashFile = File(trackedPathDuringDelete!!)
        assertTrue(trashFile.exists())
        assertEquals("hello saf trash", trashFile.readText())
    }

    @Test
    fun moveSafFileToTrash_rollsBackDbRowAndCopyWhenDeleteDocumentFails(): Unit = runBlocking {
        val src = createTempSourceFile("saf_order_fail.txt", "keep me intact")
        var trashPathBeforeRollback: String? = null

        val manager = TrashVaultManager(
            context = context,
            historyRepository = repository,
            safDocumentDeleter = { _, _ ->
                val rows = runBlocking { repository.getTrashItemsOnce() }
                trashPathBeforeRollback = rows.firstOrNull()?.trashPath
                false // Simulate SAF deleteDocument denial/failure
            }
        )

        val ok = manager.moveSafFileToTrash(safScannedFile(src), retentionDays = 15)
        assertFalse(ok)
        assertTrue("Source file must stay intact", src.exists())
        assertTrue("DB row must be rolled back on delete failure", repository.getTrashItemsOnce().isEmpty())
        assertFalse(
            "Copied trash file must be deleted on rollback",
            File(trashPathBeforeRollback!!).exists()
        )
        src.delete()
    }

    @Test
    fun restoreFromTrashDetailed_requestsSafSaveAsOnApi29AndSafOnlyMode(): Unit = runBlocking {
        val trashDir = File(context.filesDir, "ai_cleaner_trash").apply { mkdirs() }
        val trashedFile = File(trashDir, "12345_note.txt").apply { writeText("restore payload") }
        val rowId = repository.insertTrashItem(
            TrashItemEntity(
                fileName = "note.txt",
                originalPath = "/storage/emulated/0/Download/AiCleaner_Restored/note.txt",
                trashPath = trashedFile.absolutePath,
                sizeBytes = trashedFile.length(),
                categoryName = "Documents",
                deletedAtMs = System.currentTimeMillis(),
                expiresAtMs = System.currentTimeMillis() + 86_400_000L
            )
        )
        val storedItem = repository.getTrashItemsOnce().first { it.id == rowId }

        // 1. Android 10 (API 29) without legacy storage permissions -> must trigger SAF Save-As
        val api29Manager = TrashVaultManager(
            context = context,
            historyRepository = repository,
            sdkIntProvider = { 29 },
            allFilesAccessProvider = { false }
        )
        val api29Result = api29Manager.restoreFromTrashDetailed(storedItem)
        assertTrue(api29Result is TrashRestoreResult.RequiresSafSaveAs)
        assertEquals("note.txt", (api29Result as TrashRestoreResult.RequiresSafSaveAs).suggestedFileName)
        assertTrue("Trashed file must stay safe until Save-As completes", trashedFile.exists())
        assertEquals(1, repository.getTrashItemsOnce().size)

        // 2. Android 15 (API 35) in SAF-Only mode (no All Files Access) -> must also trigger SAF Save-As
        val safOnlyManager = TrashVaultManager(
            context = context,
            historyRepository = repository,
            sdkIntProvider = { 35 },
            allFilesAccessProvider = { false }
        )
        val safOnlyResult = safOnlyManager.restoreFromTrashDetailed(storedItem)
        assertTrue(safOnlyResult is TrashRestoreResult.RequiresSafSaveAs)

        // 3. Completing SAF Save-As streams bytes to target URI and cleans up trash copy + Room row
        val pickedOutput = File(context.cacheDir, "picked_restored_note.txt")
        val restoredToUri = api29Manager.restoreFromTrashToUri(storedItem, Uri.fromFile(pickedOutput))
        assertTrue(restoredToUri)
        assertEquals("restore payload", pickedOutput.readText())
        assertFalse("Internal trash copy should be cleaned after verified restore", trashedFile.exists())
        assertTrue("Room row should be removed after verified restore", repository.getTrashItemsOnce().isEmpty())
        pickedOutput.delete()
    }
}
