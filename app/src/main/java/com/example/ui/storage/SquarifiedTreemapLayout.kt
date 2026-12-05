package com.example.ui.storage

import androidx.compose.runtime.Immutable
import com.example.domain.model.FolderSizeInfo
import kotlin.math.max
import kotlin.math.min

@Immutable
data class TreemapNode(
    val id: String,
    val label: String,
    val fullPath: String,
    val bytes: Long,
    val recoverableBytes: Long,
    val fileCount: Int,
    val hasChildren: Boolean = false
) {
    val recoverableRatio: Float
        get() = if (bytes > 0L) (recoverableBytes.toFloat() / bytes.toFloat()).coerceIn(0f, 1f) else 0f
}

@Immutable
data class TreemapTileRect(
    val node: TreemapNode,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val area: Float get() = width * height
}

/**
 * Pure-Kotlin Squarified Treemap layout engine (Bruls–Huizing–van Wijk algorithm).
 * Produces non-overlapping proportional rectangles minimizing aspect ratios,
 * plus hierarchical folder aggregation and deterministic hit-testing.
 */
object SquarifiedTreemapLayout {

    /**
     * Groups flat [FolderSizeInfo] summaries at a given path prefix (empty string = root level)
     * so users can interactively drill down into nested folder trees.
     */
    fun buildLevelNodes(
        folders: List<FolderSizeInfo>,
        prefix: String = "",
        maxTiles: Int = 14
    ): List<TreemapNode> {
        val cleanPrefix = prefix.trim('/')
        val grouped = LinkedHashMap<String, MutableList<FolderSizeInfo>>()

        for (folder in folders) {
            if (folder.totalBytes <= 0L) continue
            val normalized = folder.folderPath.trim('/')
            if (normalized.isBlank()) continue

            val relative = if (cleanPrefix.isEmpty()) {
                normalized
            } else if (normalized == cleanPrefix) {
                ""
            } else if (normalized.startsWith("$cleanPrefix/")) {
                normalized.removePrefix("$cleanPrefix/")
            } else {
                continue
            }

            if (relative.isBlank()) {
                val leafKey = if (cleanPrefix.isEmpty()) normalized else "$cleanPrefix/(files)"
                grouped.getOrPut(leafKey) { mutableListOf() }.add(folder)
            } else {
                val nextSeg = relative.substringBefore('/')
                val childPath = if (cleanPrefix.isEmpty()) nextSeg else "$cleanPrefix/$nextSeg"
                grouped.getOrPut(childPath) { mutableListOf() }.add(folder)
            }
        }

        val nodes = grouped.map { (groupPath, items) ->
            val label = groupPath.substringAfterLast('/')
            val totalBytes = items.sumOf { it.totalBytes }
            val recoverableBytes = items.sumOf { it.recoverableBytes }
            val fileCount = items.sumOf { it.fileCount }
            val hasChildren = !groupPath.endsWith("/(files)") && items.any {
                val norm = it.folderPath.trim('/')
                norm.startsWith("$groupPath/") && norm != groupPath
            }
            TreemapNode(
                id = groupPath,
                label = label,
                fullPath = groupPath,
                bytes = totalBytes,
                recoverableBytes = recoverableBytes,
                fileCount = fileCount,
                hasChildren = hasChildren
            )
        }.sortedByDescending { it.bytes }

        if (nodes.size <= maxTiles) return nodes

        val top = nodes.take(maxTiles - 1)
        val tail = nodes.drop(maxTiles - 1)
        val otherNode = TreemapNode(
            id = "${cleanPrefix.ifEmpty { "root" }}::__other__",
            label = "Other (${tail.size})",
            fullPath = cleanPrefix.ifEmpty { "Other Folders" },
            bytes = tail.sumOf { it.bytes },
            recoverableBytes = tail.sumOf { it.recoverableBytes },
            fileCount = tail.sumOf { it.fileCount },
            hasChildren = false
        )
        return top + otherNode
    }

    /**
     * Computes squarified treemap rectangles within `[0..width] x [0..height]`.
     */
    fun compute(
        nodes: List<TreemapNode>,
        width: Float,
        height: Float
    ): List<TreemapTileRect> {
        if (nodes.isEmpty() || width <= 0f || height <= 0f) return emptyList()
        val positive = nodes.filter { it.bytes > 0L }.sortedByDescending { it.bytes }
        if (positive.isEmpty()) return emptyList()

        val totalBytes = positive.sumOf { it.bytes }.toDouble()
        if (totalBytes <= 0.0) return emptyList()

        val totalArea = width.toDouble() * height.toDouble()
        val scaledAreas = positive.map { (it.bytes.toDouble() / totalBytes) * totalArea }

        val output = ArrayList<TreemapTileRect>(positive.size)
        var x = 0.0
        var y = 0.0
        var remW = width.toDouble()
        var remH = height.toDouble()

        var idx = 0
        while (idx < positive.size && remW > 0.001 && remH > 0.001) {
            val shortSide = min(remW, remH)
            val rowIndices = mutableListOf<Int>()
            var rowSum = 0.0
            var bestWorst = Double.POSITIVE_INFINITY

            while (idx < positive.size) {
                val candidateArea = scaledAreas[idx]
                val candidateSum = rowSum + candidateArea
                val candidateWorst = worstAspectRatio(
                    rowIndices = rowIndices,
                    extraArea = candidateArea,
                    areas = scaledAreas,
                    rowSum = candidateSum,
                    shortSide = shortSide
                )
                if (rowIndices.isEmpty() || candidateWorst <= bestWorst) {
                    rowIndices.add(idx)
                    rowSum = candidateSum
                    bestWorst = candidateWorst
                    idx++
                } else {
                    break
                }
            }

            if (remW >= remH) {
                // Lay out a vertical strip on the left side of remaining rect
                val stripWidth = (rowSum / remH).coerceIn(0.0, remW)
                var curY = y
                for (rIdx in rowIndices) {
                    val tileHeight = if (stripWidth > 0.0) (scaledAreas[rIdx] / stripWidth) else 0.0
                    val nextY = (curY + tileHeight).coerceAtMost(y + remH)
                    output.add(
                        TreemapTileRect(
                            node = positive[rIdx],
                            left = x.toFloat(),
                            top = curY.toFloat(),
                            right = (x + stripWidth).toFloat(),
                            bottom = nextY.toFloat()
                        )
                    )
                    curY = nextY
                }
                x += stripWidth
                remW = (remW - stripWidth).coerceAtLeast(0.0)
            } else {
                // Lay out a horizontal strip across the top of remaining rect
                val stripHeight = (rowSum / remW).coerceIn(0.0, remH)
                var curX = x
                for (rIdx in rowIndices) {
                    val tileWidth = if (stripHeight > 0.0) (scaledAreas[rIdx] / stripHeight) else 0.0
                    val nextX = (curX + tileWidth).coerceAtMost(x + remW)
                    output.add(
                        TreemapTileRect(
                            node = positive[rIdx],
                            left = curX.toFloat(),
                            top = y.toFloat(),
                            right = nextX.toFloat(),
                            bottom = (y + stripHeight).toFloat()
                        )
                    )
                    curX = nextX
                }
                y += stripHeight
                remH = (remH - stripHeight).coerceAtLeast(0.0)
            }
        }
        return output
    }

    fun hitTest(rects: List<TreemapTileRect>, x: Float, y: Float): TreemapTileRect? {
        return rects.firstOrNull { r ->
            x >= r.left && x <= r.right && y >= r.top && y <= r.bottom
        }
    }

    private fun worstAspectRatio(
        rowIndices: List<Int>,
        extraArea: Double,
        areas: List<Double>,
        rowSum: Double,
        shortSide: Double
    ): Double {
        if (rowSum <= 0.0 || shortSide <= 0.0) return Double.POSITIVE_INFINITY
        var minArea = extraArea
        var maxArea = extraArea
        for (i in rowIndices) {
            val a = areas[i]
            if (a < minArea) minArea = a
            if (a > maxArea) maxArea = a
        }
        if (minArea <= 0.0) return Double.POSITIVE_INFINITY
        val s2 = shortSide * shortSide
        val sum2 = rowSum * rowSum
        return max((s2 * maxArea) / sum2, sum2 / (s2 * minArea))
    }
}
