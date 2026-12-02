package com.example.scanner

import android.os.Environment
import com.example.data.database.WhitelistEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Safely discovers and removes empty leftover folders in shared external storage,
 * skipping Android system directories, AI Cleaner's Safe Trash directory, and user Whitelist rules.
 */
object EmptyFolderSweeper {

    private val protectedFolderNames = setOf(
        "android", "dcim", "pictures", "movies", "music", "download", "downloads",
        "documents", "alarms", "notifications", "ringtones", "podcasts",
        "audiobooks", "recordings", ".ai_cleaner_trash", "ai_cleaner_trash"
    )

    fun isProtectedPath(path: String, whitelistRules: List<WhitelistEntity> = emptyList()): Boolean {
        val lower = path.lowercase(Locale.US).replace('\\', '/')
        if (lower.contains("/android/") || lower.endsWith("/android")) return true
        if (lower.contains("/ai_cleaner_trash") || lower.contains("/.ai_cleaner_trash")) return true
        if (StorageScannerEngine.matchesWhitelistPath(path, whitelistRules)) return true
        return false
    }

    suspend fun findEmptyFolders(
        maxFolders: Int = 300,
        whitelistRules: List<WhitelistEntity> = emptyList()
    ): List<String> = withContext(Dispatchers.IO) {
        val root = try {
            Environment.getExternalStorageDirectory()
        } catch (_: Exception) {
            null
        } ?: return@withContext emptyList()

        if (!root.exists() || !root.isDirectory || !root.canRead()) return@withContext emptyList()

        val emptyPaths = mutableListOf<String>()

        suspend fun walk(dir: File, depth: Int): Boolean {
            if (depth > 8 || emptyPaths.size >= maxFolders) return false
            currentCoroutineContext().ensureActive()

            val nameLower = dir.name.lowercase(Locale.US)
            if (depth >= 1 && isProtectedPath(dir.absolutePath, whitelistRules)) {
                return false
            }
            if (depth == 1 && (nameLower == "android" || nameLower == ".ai_cleaner_trash" || nameLower == "ai_cleaner_trash")) {
                return false
            }

            val children = dir.listFiles() ?: return false
            if (children.isEmpty()) {
                val isRootProtected = depth <= 1 && nameLower in protectedFolderNames
                if (!isRootProtected && depth >= 1) {
                    emptyPaths.add(dir.absolutePath)
                    return true
                }
                return false
            }

            var allChildrenEmpty = true
            for (child in children) {
                if (child.isDirectory) {
                    val childEmpty = walk(child, depth + 1)
                    if (!childEmpty) allChildrenEmpty = false
                } else {
                    allChildrenEmpty = false
                }
            }

            if (allChildrenEmpty && depth > 1 && nameLower !in protectedFolderNames && emptyPaths.size < maxFolders) {
                emptyPaths.add(dir.absolutePath)
                return true
            }
            return allChildrenEmpty
        }

        try {
            walk(root, 0)
        } catch (_: Exception) {
            // Skip unreadable subtrees safely
        }
        emptyPaths
    }

    suspend fun deleteEmptyFolders(
        paths: List<String>,
        whitelistRules: List<WhitelistEntity> = emptyList()
    ): Int = withContext(Dispatchers.IO) {
        var deletedCount = 0
        // Sort deepest paths first so child directories are removed before parents
        val sorted = paths.sortedByDescending { it.length }
        for (path in sorted) {
            try {
                if (isProtectedPath(path, whitelistRules)) continue
                val dir = File(path)
                if (dir.name.lowercase(Locale.US) in protectedFolderNames) continue
                if (dir.exists() && dir.isDirectory && (dir.listFiles()?.isEmpty() == true)) {
                    if (dir.delete()) {
                        deletedCount++
                    }
                }
            } catch (_: Exception) {
                // Skip protected or busy folders
            }
        }
        deletedCount
    }
}
