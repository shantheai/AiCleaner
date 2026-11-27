package com.example.data.storage

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.FileSource
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File

data class RawFileMetadata(
    val id: String,
    val name: String,
    val uriString: String,
    val absolutePath: String?,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val mimeType: String,
    val source: FileSource,
    val folderLabel: String,
    val canDeleteDirectly: Boolean
)

class DeviceStorageProvider(private val context: Context) {

    fun getDeviceStorageSummary(): DeviceStorageSummary {
        return try {
            val dataDir = Environment.getDataDirectory()
            val stat = StatFs(dataDir.path)
            val total = stat.totalBytes
            val free = stat.availableBytes
            val used = (total - free).coerceAtLeast(0L)
            DeviceStorageSummary(
                totalBytes = total,
                usedBytes = used,
                freeBytes = free
            )
        } catch (_: Exception) {
            DeviceStorageSummary(totalBytes = 0L, usedBytes = 0L, freeBytes = 0L)
        }
    }

    suspend fun enumerateAppCacheFiles(onFileFound: (RawFileMetadata) -> Unit) {
        val dirs = listOfNotNull(
            context.cacheDir to "App Cache",
            context.externalCacheDir to "External Cache",
            context.codeCacheDir to "Code Cache"
        )
        for ((dir, label) in dirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            walkLocalDir(dir, label, onFileFound)
        }
    }

    private suspend fun walkLocalDir(
        dir: File,
        folderLabel: String,
        onFileFound: (RawFileMetadata) -> Unit
    ) {
        currentCoroutineContext().ensureActive()
        val children = dir.listFiles() ?: return
        for (child in children) {
            currentCoroutineContext().ensureActive()
            if (child.isDirectory) {
                walkLocalDir(child, folderLabel, onFileFound)
            } else if (child.isFile) {
                val uri = Uri.fromFile(child).toString()
                onFileFound(
                    RawFileMetadata(
                        id = "file:${child.absolutePath}",
                        name = child.name,
                        uriString = uri,
                        absolutePath = child.absolutePath,
                        sizeBytes = child.length().coerceAtLeast(0L),
                        lastModifiedMs = child.lastModified(),
                        mimeType = guessMimeFromName(child.name),
                        source = FileSource.APP_CACHE,
                        folderLabel = folderLabel,
                        canDeleteDirectly = true
                    )
                )
            }
        }
    }

    /**
     * Iteratively traverses all accessible files across shared internal storage (/storage/emulated/0)
     * when Full Storage Access has been granted by the user.
     * Respects [maxDepth] and [includeHiddenFiles], while ALWAYS allowing `.thumbnails` / `.thumbdata`
     * so hidden gallery thumbnail bloat is detected even during Normal scans.
     */
    suspend fun enumerateExternalStorage(
        maxFiles: Int = 25_000,
        maxDepth: Int = 16,
        includeHiddenFiles: Boolean = true,
        onFileFound: (RawFileMetadata) -> Unit
    ) {
        val root = try {
            Environment.getExternalStorageDirectory()
        } catch (_: Exception) {
            null
        } ?: return

        if (!root.exists() || !root.isDirectory || !root.canRead()) return

        val rootPath = root.absolutePath.trimEnd('/')
        val stack = ArrayDeque<Pair<File, Int>>()
        stack.addLast(root to 0)
        var scannedCount = 0

        while (stack.isNotEmpty() && scannedCount < maxFiles) {
            currentCoroutineContext().ensureActive()
            val (currentDir, depth) = stack.removeLast()
            val children = try {
                currentDir.listFiles()
            } catch (_: SecurityException) {
                null
            } catch (_: Exception) {
                null
            } ?: continue

            for (child in children) {
                if (scannedCount >= maxFiles) break
                currentCoroutineContext().ensureActive()
                val childName = child.name
                val lowerName = childName.lowercase()
                val isHidden = childName.startsWith(".")
                val isThumbnailsSpecial = lowerName == ".thumbnails" || lowerName.startsWith(".thumbdata")

                if (isHidden && !includeHiddenFiles && !isThumbnailsSpecial) {
                    continue
                }

                val childPath = child.absolutePath
                val relativePath = childPath.removePrefix(rootPath).trimStart('/')

                if (child.isDirectory) {
                    val lowerRel = relativePath.lowercase()
                    if (lowerRel == "android/data" || lowerRel == "android/obb") {
                        continue
                    }
                    if (depth < maxDepth) {
                        stack.addLast(child to (depth + 1))
                    }
                } else if (child.isFile) {
                    val parentRel = relativePath.substringBeforeLast('/', "Internal Storage")
                    scannedCount++
                    onFileFound(
                        RawFileMetadata(
                            id = "ext:$childPath",
                            name = childName,
                            uriString = Uri.fromFile(child).toString(),
                            absolutePath = childPath,
                            sizeBytes = child.length().coerceAtLeast(0L),
                            lastModifiedMs = child.lastModified(),
                            mimeType = guessMimeFromName(childName),
                            source = FileSource.EXTERNAL_STORAGE,
                            folderLabel = parentRel.ifBlank { "Internal Storage" },
                            canDeleteDirectly = child.canWrite()
                        )
                    )
                }
            }
        }
    }

    suspend fun enumerateSafTree(
        treeUri: Uri,
        folderLabel: String,
        maxFiles: Int = 5000,
        maxDepth: Int = 16,
        includeHiddenFiles: Boolean = true,
        onFileFound: (RawFileMetadata) -> Unit
    ) {
        val rootDocId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (_: Exception) {
            return
        }
        var count = 0
        suspend fun traverse(parentDocId: String, currentLabel: String, depth: Int) {
            if (count >= maxFiles || depth > maxDepth) return
            currentCoroutineContext().ensureActive()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_FLAGS
            )
            try {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    val flagsIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_FLAGS)

                    while (cursor.moveToNext() && count < maxFiles) {
                        currentCoroutineContext().ensureActive()
                        val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "Unnamed" else "Unnamed"
                        val lowerName = name.lowercase()
                        val isHidden = name.startsWith(".")
                        val isThumbnailsSpecial = lowerName == ".thumbnails" || lowerName.startsWith(".thumbdata")
                        if (isHidden && !includeHiddenFiles && !isThumbnailsSpecial) continue

                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < maxDepth) {
                                traverse(docId, "$currentLabel/$name", depth + 1)
                            }
                        } else {
                            val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                            val lastMod = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                            val flags = if (flagsIdx >= 0 && !cursor.isNull(flagsIdx)) cursor.getInt(flagsIdx) else 0
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            val deletable = (flags and DocumentsContract.Document.FLAG_SUPPORTS_DELETE) != 0
                            count++
                            onFileFound(
                                RawFileMetadata(
                                    id = "saf:$docUri",
                                    name = name,
                                    uriString = docUri.toString(),
                                    absolutePath = null,
                                    sizeBytes = size.coerceAtLeast(0L),
                                    lastModifiedMs = lastMod,
                                    mimeType = mime.ifBlank { guessMimeFromName(name) },
                                    source = FileSource.SAF_FOLDER,
                                    folderLabel = currentLabel,
                                    canDeleteDirectly = deletable
                                )
                            )
                        }
                    }
                }
            } catch (_: SecurityException) {
                // Permission may have been revoked by the user
            } catch (_: Exception) {
                // Skip unreadable document nodes safely
            }
        }
        traverse(rootDocId, folderLabel, 0)
    }

    fun readPhotoPickerUriMetadata(uri: Uri): RawFileMetadata? {
        return try {
            var name = uri.lastPathSegment ?: "media_item"
            var size = 0L
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
            val mime = context.contentResolver.getType(uri) ?: guessMimeFromName(name)
            RawFileMetadata(
                id = "picker:$uri",
                name = name,
                uriString = uri.toString(),
                absolutePath = null,
                sizeBytes = size.coerceAtLeast(0L),
                lastModifiedMs = System.currentTimeMillis(),
                mimeType = mime,
                source = FileSource.PHOTO_PICKER,
                folderLabel = "Photo Picker Selection",
                canDeleteDirectly = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
            )
        } catch (_: Exception) {
            null
        }
    }

    fun getSafFolderDisplayName(treeUri: Uri): String {
        val raw = treeUri.lastPathSegment ?: return "Selected Folder"
        val afterColon = raw.substringAfter(':', raw)
        return afterColon.ifBlank { "Internal Storage Folder" }
    }

    private fun guessMimeFromName(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg", "png", "webp", "heic", "gif", "bmp" -> "image/$ext"
            "mp4", "mkv", "mov", "avi", "webm", "3gp" -> "video/$ext"
            "mp3", "wav", "m4a", "flac", "ogg", "aac" -> "audio/$ext"
            "pdf" -> "application/pdf"
            "apk" -> "application/vnd.android.package-archive"
            "zip", "rar", "7z", "tar", "gz" -> "application/zip"
            "txt", "log", "tmp", "temp", "bak", "cache" -> "text/plain"
            else -> "application/octet-stream"
        }
    }
}
