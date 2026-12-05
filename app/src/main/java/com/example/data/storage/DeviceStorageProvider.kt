package com.example.data.storage

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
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

    /**
     * L-4 Multi-Volume Storage Summary:
     * Queries primary internal storage via StatFs and inspects mounted removable volumes
     * via StorageManager (API 30+ `StorageVolume.directory`) so SD cards are reflected
     * without double-counting the primary emulated volume.
     */
    fun getDeviceStorageSummary(): DeviceStorageSummary {
        return try {
            val dataDir = Environment.getDataDirectory()
            val primaryStat = StatFs(dataDir.path)
            var total = primaryStat.totalBytes
            var free = primaryStat.availableBytes
            var volumeCount = 1
            var hasRemovable = false

            try {
                val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
                if (storageManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val primaryCanonical = try {
                        Environment.getExternalStorageDirectory().canonicalPath
                    } catch (_: Exception) {
                        ""
                    }
                    for (vol in storageManager.storageVolumes) {
                        if (vol.isPrimary || vol.state != Environment.MEDIA_MOUNTED) continue
                        val dir = vol.directory ?: continue
                        val volPath = try {
                            dir.canonicalPath
                        } catch (_: Exception) {
                            dir.absolutePath
                        }
                        if (volPath.isBlank() || volPath == primaryCanonical) continue
                        try {
                            val volStat = StatFs(volPath)
                            if (volStat.totalBytes > 0L) {
                                total += volStat.totalBytes
                                free += volStat.availableBytes
                                volumeCount++
                                if (vol.isRemovable) hasRemovable = true
                            }
                        } catch (_: Exception) {
                            // Unreadable secondary volume; skip safely
                        }
                    }
                }
            } catch (_: Exception) {
                // Fallback to primary internal StatFs totals
            }

            val used = (total - free).coerceAtLeast(0L)
            DeviceStorageSummary(
                totalBytes = total,
                usedBytes = used,
                freeBytes = free,
                volumeCount = volumeCount,
                hasRemovableStorage = hasRemovable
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
     *
     * @return `true` if traversal stopped early because [maxFiles] was reached (M-7 truncation flag),
     *   `false` if traversal finished completely.
     */
    suspend fun enumerateExternalStorage(
        maxFiles: Int = 25_000,
        maxDepth: Int = 16,
        includeHiddenFiles: Boolean = true,
        onFileFound: (RawFileMetadata) -> Unit
    ): Boolean {
        val root = try {
            Environment.getExternalStorageDirectory()
        } catch (_: Exception) {
            null
        } ?: return false

        if (!root.exists() || !root.isDirectory || !root.canRead()) return false

        val rootPath = root.absolutePath.trimEnd('/')
        val stack = ArrayDeque<Pair<File, Int>>()
        stack.addLast(root to 0)
        var scannedCount = 0
        var truncated = false

        while (stack.isNotEmpty()) {
            if (scannedCount >= maxFiles) {
                truncated = true
                break
            }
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
                    if (scannedCount >= maxFiles) {
                        truncated = true
                        break
                    }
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
            if (truncated) break
        }
        return truncated
    }

    /**
     * Traverses a user-granted SAF document tree.
     * @return `true` if traversal stopped early because [maxFiles] or [maxDepth] was reached.
     */
    suspend fun enumerateSafTree(
        treeUri: Uri,
        folderLabel: String,
        maxFiles: Int = 5000,
        maxDepth: Int = 16,
        includeHiddenFiles: Boolean = true,
        onFileFound: (RawFileMetadata) -> Unit
    ): Boolean {
        val rootDocId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (_: Exception) {
            return false
        }
        var count = 0
        var truncated = false
        suspend fun traverse(parentDocId: String, currentLabel: String, depth: Int) {
            if (count >= maxFiles) {
                truncated = true
                return
            }
            if (depth > maxDepth) {
                truncated = true
                return
            }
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

                    while (cursor.moveToNext()) {
                        if (count >= maxFiles) {
                            truncated = true
                            break
                        }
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
                            } else {
                                truncated = true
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
        return truncated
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

    companion object {
        /**
         * L-10 Accurate MIME type inference by filename extension.
         */
        fun guessMimeFromName(name: String): String {
            val ext = name.substringAfterLast('.', "").lowercase()
            return when (ext) {
                "jpg", "jpeg" -> "image/jpeg"
                "png", "webp", "heic", "heif", "gif", "bmp" -> "image/$ext"
                "mp4", "mkv", "mov", "avi", "webm", "3gp" -> "video/$ext"
                "mp3" -> "audio/mpeg"
                "wav", "m4a", "flac", "ogg", "aac", "opus" -> "audio/$ext"
                "pdf" -> "application/pdf"
                "apk" -> "application/vnd.android.package-archive"
                "zip" -> "application/zip"
                "rar" -> "application/vnd.rar"
                "7z" -> "application/x-7z-compressed"
                "tar" -> "application/x-tar"
                "gz" -> "application/gzip"
                "bz2" -> "application/x-bzip2"
                "xz" -> "application/x-xz"
                "iso" -> "application/x-iso9660-image"
                "txt", "log", "tmp", "temp", "bak", "cache", "csv" -> "text/plain"
                else -> "application/octet-stream"
            }
        }
    }
}
