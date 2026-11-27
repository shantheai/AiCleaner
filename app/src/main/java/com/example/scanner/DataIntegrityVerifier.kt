package com.example.scanner

import com.example.data.database.DataIntegrityRecordEntity
import com.example.data.repository.CleanerHistoryRepository
import com.example.domain.model.IntegrityVerificationReport
import com.example.domain.model.ScannedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/**
 * NEW-21: Local SHA-256 Data Integrity Verifier.
 * Computes SHA-256 checksums for user-selected folders, compares against previously stored Room
 * baselines to detect bit-rot, unexpected modifications, or missing files, and generates a CSV report
 * exportable via SAF.
 */
class DataIntegrityVerifier(private val historyRepository: CleanerHistoryRepository) {

    suspend fun verifyOrRecordFolder(
        folderLabel: String,
        filesInFolder: List<ScannedFile>
    ): IntegrityVerificationReport = withContext(Dispatchers.IO) {
        val eligible = filesInFolder.filter { it.absolutePath != null && it.sizeBytes <= 80L * 1024L * 1024L }.take(250)
        val existingByPath = historyRepository.getIntegrityRecordsByFolder(folderLabel).associateBy { it.filePath }

        val modified = mutableListOf<String>()
        val missing = mutableListOf<String>()
        val updatedRecords = mutableListOf<DataIntegrityRecordEntity>()
        val csvLines = mutableListOf("file_path,size_bytes,sha256,status")
        val now = System.currentTimeMillis()
        var intactCount = 0
        var newRecorded = 0

        val seenPaths = HashSet<String>()
        for (sf in eligible) {
            val path = sf.absolutePath ?: continue
            val file = File(path)
            if (!file.exists() || !file.isFile) continue
            seenPaths.add(path)

            val sha = computeSha256(file) ?: continue
            val prev = existingByPath[path]
            val status = when {
                prev == null -> {
                    newRecorded++
                    "BASELINE_RECORDED"
                }
                prev.sha256 == sha -> {
                    intactCount++
                    "INTACT"
                }
                else -> {
                    modified.add(path)
                    "MODIFIED_OR_CORRUPTED"
                }
            }

            updatedRecords.add(
                DataIntegrityRecordEntity(
                    filePath = path,
                    folderLabel = folderLabel,
                    sha256 = sha,
                    sizeBytes = file.length(),
                    recordedAtMs = now
                )
            )
            csvLines.add("\"${path.replace("\"", "\"\"")}\",${file.length()},$sha,$status")
        }

        existingByPath.keys.forEach { prevPath ->
            if (prevPath !in seenPaths && !File(prevPath).exists()) {
                missing.add(prevPath)
                csvLines.add("\"${prevPath.replace("\"", "\"\"")}\",0,NONE,MISSING")
            }
        }

        if (updatedRecords.isNotEmpty()) {
            historyRepository.saveIntegrityRecords(updatedRecords)
        }

        IntegrityVerificationReport(
            folderLabel = folderLabel,
            totalChecked = seenPaths.size,
            intactCount = intactCount,
            modifiedPaths = modified,
            missingPaths = missing,
            newFilesRecorded = newRecorded,
            csvReport = csvLines.joinToString("\n")
        )
    }

    companion object {
        fun computeSha256(file: File): String? {
            return try {
                val digest = MessageDigest.getInstance("SHA-256")
                val buf = ByteArray(32 * 1024)
                FileInputStream(file).use { fis ->
                    var read = fis.read(buf)
                    while (read > 0) {
                        digest.update(buf, 0, read)
                        read = fis.read(buf)
                    }
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            } catch (_: Exception) {
                null
            }
        }
    }
}
