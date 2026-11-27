package com.example.scanner

import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Safely discovers and removes empty leftover folders in shared external storage,
 * skipping Android system directories and AI Cleaner's Safe Trash directory.
 */
object EmptyFolderSweeper {

    private val protectedFolderNames = setOf(
        "android", "dcim", "pictures", "movies", "music", "download", "downloads",
        "documents", "alarms", "notifications", "ringtones", "podcasts",
        "audiobooks", "recordings", ".ai_cleaner_trash"
    )

    suspend fun findEmptyFolders(maxFolders: Int = 300): List<String> = withContext(Dispatchers.IO) {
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

            val nameLower = dir.name.lowercase()
            if (depth == 1 && (nameLower == "android" || nameLower == ".ai_cleaner_trash")) {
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

    suspend fun deleteEmptyFolders(paths: List<String>): Int = withContext(Dispatchers.IO) {
        var deletedCount = 0
        // Sort deepest paths first so child directories are removed before parents
        val sorted = paths.sortedByDescending { it.length }
        for (path in sorted) {
            try {
                val dir = File(path)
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
