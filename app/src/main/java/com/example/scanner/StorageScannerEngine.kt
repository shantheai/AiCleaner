package com.example.scanner

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.core.net.toUri
import com.example.data.database.GrantedFolderEntity
import com.example.data.database.WhitelistEntity
import com.example.data.storage.DeviceStorageProvider
import com.example.data.storage.RawFileMetadata
import com.example.domain.model.ApkInstallStatus
import com.example.domain.model.FileCategory
import com.example.domain.model.FolderSizeInfo
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScanMode
import com.example.domain.model.ScanProgressState
import com.example.domain.model.ScanResultSummary
import com.example.domain.model.ScanStage
import com.example.domain.model.ScannedFile
import com.example.domain.model.ScannerConfig
import com.example.utils.PermissionHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class StorageScannerEngine(
    private val context: Context,
    private val storageProvider: DeviceStorageProvider,
    private val tfliteClassifier: TFLitePhotoClassifier = TFLitePhotoClassifier(context)
) {
    private val duplicateDetector = DuplicateDetector(context)
    private val mediaAnalyzer = MediaQualityAnalyzer(context)
    private val videoAnalyzer = VideoSimilarityAnalyzer(context)
    private val apkAnalyzer = ApkAnalyzer(context)
    private val residualHunter = ResidualLeftoverHunter(context)

    fun close() {
        tfliteClassifier.close()
    }

    suspend fun runSmartScan(
        grantedFolders: List<GrantedFolderEntity>,
        pickedMediaUris: List<Uri>,
        whitelistRules: List<WhitelistEntity> = emptyList(),
        safOnlyMode: Boolean = false,
        config: ScannerConfig = ScannerConfig.forMode(ScanMode.NORMAL),
        onProgress: (ScanProgressState) -> Unit
    ): ScanResultSummary = withContext(Dispatchers.IO) {
        val scanStartedRealtimeMs = SystemClock.elapsedRealtime()
        val rawFiles = mutableListOf<RawFileMetadata>()
        val classifiedFiles = mutableListOf<ScannedFile>()
        val categoriesSeen = HashSet<FileCategory>()
        var runningRecoverable = 0L
        var misnamedFilesCount = 0

        // PART 7.2: Adaptive throttle (60ms high-end / 250ms low-RAM devices)
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        val throttleMs = if (activityManager?.isLowRamDevice == true) 250L else 60L
        var lastEmitMs = 0L
        fun emitThrottled(state: ScanProgressState, force: Boolean = false) {
            val nowMs = SystemClock.elapsedRealtime()
            if (force || nowMs - lastEmitMs >= throttleMs) {
                lastEmitMs = nowMs
                onProgress(state)
            }
        }

        try {
            val seenPaths = HashSet<String>()
            fun addUniqueRaw(raw: RawFileMetadata) {
                val key = raw.absolutePath ?: raw.uriString
                if (seenPaths.add(key)) {
                    rawFiles.add(raw)
                }
            }

            val hasFullStorage = !safOnlyMode && PermissionHelper.hasFullStorageAccess(context)

            emitThrottled(
                ScanProgressState(
                    isScanning = true,
                    stage = ScanStage.DISCOVERING,
                    currentFileLabel = if (hasFullStorage) {
                        "Scanning full device storage (All Files Access)..."
                    } else {
                        "Checking app cache, granted SAF folders & selected media..."
                    }
                ),
                force = true
            )

            var wasExternalScanTruncated = false
            if (hasFullStorage) {
                wasExternalScanTruncated = storageProvider.enumerateExternalStorage(
                    maxFiles = config.maxExternalFiles,
                    maxDepth = config.maxDepth,
                    includeHiddenFiles = config.includeHiddenFiles
                ) { raw ->
                    addUniqueRaw(raw)
                    emitThrottled(
                        ScanProgressState(
                            isScanning = true,
                            stage = ScanStage.DISCOVERING,
                            filesChecked = rawFiles.size,
                            currentFileLabel = raw.name
                        )
                    )
                }
            }

            storageProvider.enumerateAppCacheFiles { raw ->
                addUniqueRaw(raw)
                emitThrottled(
                    ScanProgressState(
                        isScanning = true,
                        stage = ScanStage.DISCOVERING,
                        filesChecked = rawFiles.size,
                        currentFileLabel = raw.name
                    )
                )
            }

            var wasSafScanTruncated = false
            for (folder in grantedFolders) {
                currentCoroutineContext().ensureActive()
                val treeUri = folder.uriString.toUri()
                val safTruncated = storageProvider.enumerateSafTree(
                    treeUri = treeUri,
                    folderLabel = folder.displayName,
                    maxDepth = config.maxDepth,
                    includeHiddenFiles = config.includeHiddenFiles
                ) { raw ->
                    addUniqueRaw(raw)
                    emitThrottled(
                        ScanProgressState(
                            isScanning = true,
                            stage = ScanStage.DISCOVERING,
                            filesChecked = rawFiles.size,
                            currentFileLabel = raw.name
                        )
                    )
                }
                if (safTruncated) wasSafScanTruncated = true
            }

            for (mediaUri in pickedMediaUris) {
                currentCoroutineContext().ensureActive()
                storageProvider.readPhotoPickerUriMetadata(mediaUri)?.let { raw ->
                    addUniqueRaw(raw)
                }
            }

            // Stage 2 & 3: Classification, .thumbnails/0-byte bloat, APK intelligence, Messenger & Whitelist
            emitThrottled(
                ScanProgressState(
                    isScanning = true,
                    stage = ScanStage.CLASSIFYING,
                    filesChecked = rawFiles.size,
                    currentFileLabel = "Applying AI classification, APK & Whitelist rules"
                ),
                force = true
            )

            val now = System.currentTimeMillis()
            for ((index, raw) in rawFiles.withIndex()) {
                currentCoroutineContext().ensureActive()
                var classified = FileClassifier.classify(raw, now)

                val lowerPath = (classified.absolutePath ?: "${classified.folderLabel}/${classified.name}")
                    .lowercase(Locale.US)
                val lowerName = classified.name.lowercase(Locale.US)

                // Detect hidden Android gallery .thumbnails / .thumbdata cache bloat only
                // (never auto-clean user-created non-hidden "thumbnails" folders)
                val isHiddenGalleryThumb = lowerName != ".nomedia" && (
                    lowerPath.contains("/dcim/.thumbnails/") ||
                        lowerPath.contains("/pictures/.thumbnails/") ||
                        lowerPath.contains("/movies/.thumbnails/") ||
                        lowerPath.contains("/.thumbnails/") ||
                        lowerName.startsWith(".thumbdata")
                    )

                // Detect 0-byte orphaned stub files (ignore .nomedia markers)
                val isZeroStub = classified.sizeBytes == 0L && lowerName != ".nomedia"

                if (isHiddenGalleryThumb) {
                    classified = classified.copy(
                        isThumbnailBloat = true,
                        category = FileCategory.JUNK,
                        riskLevel = RiskLevel.SAFE_TO_CLEAN,
                        reason = "Hidden gallery thumbnail cache bloat — Android regenerates automatically",
                        confidencePercent = 97
                    )
                } else if (isZeroStub) {
                    classified = classified.copy(
                        isZeroByteStub = true,
                        category = FileCategory.JUNK,
                        riskLevel = RiskLevel.SAFE_TO_CLEAN,
                        reason = "0-byte empty stub file — left behind by an interrupted download or app",
                        confidencePercent = 95
                    )
                }

                // Enrich APK files with version comparison against installed apps
                if (classified.extension.equals("apk", ignoreCase = true) && classified.absolutePath != null) {
                    val apkInfo = apkAnalyzer.analyzeApk(classified.absolutePath)
                    if (apkInfo != null) {
                        val refinedRisk = when (apkInfo.installStatus) {
                            ApkInstallStatus.ALREADY_INSTALLED, ApkInstallStatus.OLDER_VERSION -> RiskLevel.SAFE_TO_CLEAN
                            else -> RiskLevel.REVIEW_FIRST
                        }
                        classified = classified.copy(
                            apkPackageName = apkInfo.packageName,
                            apkVersionName = apkInfo.versionName,
                            apkInstallStatus = apkInfo.installStatus,
                            riskLevel = refinedRisk,
                            reason = apkInfo.statusExplanation,
                            confidencePercent = 96
                        )
                    }
                }

                // Enrich WhatsApp / WhatsApp Business / Telegram media
                val messengerMatch = MessengerDetector.detect(
                    absolutePath = classified.absolutePath,
                    folderLabel = classified.folderLabel,
                    fileName = classified.name,
                    category = classified.category
                )
                if (messengerMatch != null) {
                    classified = classified.copy(
                        messengerApp = messengerMatch.app,
                        messengerKind = messengerMatch.kind
                    )
                }

                // Deep Scan Magic Bytes forensic check: detect misnamed files (e.g., ZIP renamed to .jpg)
                if (config.checkMagicBytes && classified.absolutePath != null && classified.sizeBytes >= 8L) {
                    val diskFile = File(classified.absolutePath)
                    val (isMisnamed, detectedType) = MagicBytesDetector.isMisnamedFile(diskFile, classified.extension)
                    if (isMisnamed && detectedType != null) {
                        misnamedFilesCount++
                        classified = classified.copy(
                            isCorruptedMedia = true,
                            riskLevel = RiskLevel.REVIEW_FIRST,
                            reason = "Misnamed file header (detected $detectedType with .${classified.extension}) — review before removing",
                            confidencePercent = 92
                        )
                    }
                }

                // Enforce user Protected Whitelist rules (highest priority)
                if (matchesWhitelist(classified, whitelistRules)) {
                    classified = classified.copy(
                        riskLevel = RiskLevel.PROTECTED,
                        reason = "Protected by your Whitelist rule — never auto-cleaned",
                        confidencePercent = 100
                    )
                }

                classifiedFiles.add(classified)
                categoriesSeen.add(classified.category)
                if (classified.riskLevel != RiskLevel.PROTECTED) {
                    runningRecoverable += classified.sizeBytes
                }

                emitThrottled(
                    ScanProgressState(
                        isScanning = true,
                        stage = ScanStage.CLASSIFYING,
                        filesChecked = index + 1,
                        categoriesFound = categoriesSeen.size,
                        recoverableBytesSoFar = runningRecoverable,
                        currentFileLabel = classified.name
                    )
                )
            }

            // Stage 4: Exact SHA-256 duplicate hashing
            emitThrottled(
                ScanProgressState(
                    isScanning = true,
                    stage = ScanStage.HASHING_DUPLICATES,
                    filesChecked = classifiedFiles.size,
                    categoriesFound = categoriesSeen.size,
                    recoverableBytesSoFar = runningRecoverable,
                    currentFileLabel = "Computing SHA-256 hashes for matching sizes"
                ),
                force = true
            )

            val (duplicateGroups, hashMap) = duplicateDetector.findExactDuplicates(
                files = classifiedFiles,
                minSizeForHashing = config.minSizeForHashing
            ) { dupChecked, groupsFound, potentialBytes ->
                emitThrottled(
                    ScanProgressState(
                        isScanning = true,
                        stage = ScanStage.HASHING_DUPLICATES,
                        filesChecked = classifiedFiles.size,
                        categoriesFound = categoriesSeen.size,
                        duplicateGroupsDetected = groupsFound,
                        duplicateFilesScanned = dupChecked,
                        duplicatePotentialBytes = potentialBytes,
                        recoverableBytesSoFar = runningRecoverable,
                        currentFileLabel = "Verifying exact duplicates ($groupsFound groups)"
                    )
                )
            }

            // Stage 5: Visual similarity, video duplicates, sensitive docs, residual leftovers & empty folders
            emitThrottled(
                ScanProgressState(
                    isScanning = true,
                    stage = ScanStage.ANALYSING,
                    filesChecked = classifiedFiles.size,
                    categoriesFound = categoriesSeen.size,
                    duplicateGroupsDetected = duplicateGroups.size,
                    duplicatePotentialBytes = duplicateGroups.sumOf { it.potentialSavingsBytes },
                    recoverableBytesSoFar = runningRecoverable,
                    currentFileLabel = if (config.parseExif) {
                        "Deep EXIF, burst quality, video clips, sensitive docs & leftovers"
                    } else {
                        "Analyzing bursts, video clips, sensitive docs & leftovers"
                    }
                ),
                force = true
            )

            val enrichedWithHash = classifiedFiles.map { file ->
                val hash = hashMap[file.id]
                if (hash != null) file.copy(sha256 = hash) else file
            }

            val imageCap = if (config.mode == ScanMode.DEEP) 400 else 180
            val mediaQuality = mediaAnalyzer.analyzeImages(
                files = enrichedWithHash,
                maxImagesToAnalyze = imageCap
            )
            val videoSimilarGroups = videoAnalyzer.findSimilarVideos(enrichedWithHash)
            val sensitiveDocCandidates = DocumentIntelligenceAnalyzer.analyze(enrichedWithHash)
            val emptyFolders = if (hasFullStorage) {
                EmptyFolderSweeper.findEmptyFolders(whitelistRules = whitelistRules)
            } else {
                emptyList()
            }
            val residualFolders = if (hasFullStorage) {
                residualHunter.findResidualFolders(whitelistRules = whitelistRules)
            } else {
                emptyList()
            }

            val extraDuplicateIds = duplicateGroups
                .flatMap { group ->
                    val keepId = group.reliableOriginalId ?: group.files.firstOrNull()?.id
                    group.files.filter { it.id != keepId }.map { it.id }
                }
                .toSet()

            val finalFiles = enrichedWithHash.map { file ->
                val isWhitelisted = matchesWhitelist(file, whitelistRules)
                val blurScore = mediaQuality.blurryFileIds[file.id]
                val isDarkOrOver = file.id in mediaQuality.darkOrOverexposedIds
                val isCorrupted = file.id in mediaQuality.corruptedFileIds
                val isExtraDup = file.id in extraDuplicateIds

                var updated = file
                if (isCorrupted) {
                    updated = updated.copy(
                        isCorruptedMedia = true,
                        riskLevel = if (isWhitelisted) RiskLevel.PROTECTED else RiskLevel.REVIEW_FIRST,
                        reason = if (isWhitelisted) updated.reason else "Corrupted / unreadable image file — review before removing"
                    )
                }
                if (isDarkOrOver) {
                    updated = updated.copy(
                        isDarkOrOverexposed = true,
                        riskLevel = if (isWhitelisted) RiskLevel.PROTECTED else if (updated.riskLevel == RiskLevel.PROTECTED) RiskLevel.REVIEW_FIRST else updated.riskLevel,
                        reason = if (isWhitelisted) updated.reason else "Very dark or overexposed pocket shot — review manually"
                    )
                }
                if (blurScore != null) {
                    updated = updated.copy(
                        isBlurryCandidate = true,
                        sharpnessScore = blurScore,
                        riskLevel = if (isWhitelisted) RiskLevel.PROTECTED else if (updated.riskLevel == RiskLevel.PROTECTED) RiskLevel.REVIEW_FIRST else updated.riskLevel,
                        reason = if (isWhitelisted) updated.reason else "Possible blurry photo (sharpness ${"%.0f".format(blurScore)}) — review manually"
                    )
                }
                if (isExtraDup && !isWhitelisted && updated.riskLevel == RiskLevel.PROTECTED) {
                    updated = updated.copy(
                        riskLevel = RiskLevel.REVIEW_FIRST,
                        reason = "Exact SHA-256 duplicate copy detected — review before removing",
                        confidencePercent = 99
                    )
                }
                updated
            }

            // Stage 5b: On-Device TensorFlow Lite MobileNet V1 photo tagging (memory-safe cap)
            val tfliteLimit = if (config.mode == ScanMode.DEEP) 60 else 28
            val aiCandidates = finalFiles
                .filter { it.category == FileCategory.IMAGES && !it.isCorruptedMedia && !it.isZeroByteStub }
                .sortedByDescending {
                    (if (it.isBlurryCandidate) 4 else 0) +
                        (if (it.isScreenshot) 3 else 0) +
                        (if (it.isDarkOrOverexposed) 2 else 0) +
                        (if (it.sizeBytes > 1_000_000L) 1 else 0)
                }
                .take(tfliteLimit)

            val aiTagMap = HashMap<String, PhotoAiClassification>(aiCandidates.size)
            if (aiCandidates.isNotEmpty()) {
                emitThrottled(
                    ScanProgressState(
                        isScanning = true,
                        stage = ScanStage.ANALYSING,
                        filesChecked = finalFiles.size,
                        categoriesFound = categoriesSeen.size,
                        duplicateGroupsDetected = duplicateGroups.size,
                        duplicatePotentialBytes = duplicateGroups.sumOf { it.potentialSavingsBytes },
                        recoverableBytesSoFar = runningRecoverable,
                        currentFileLabel = "On-device TFLite AI tagging ${aiCandidates.size} photo(s)..."
                    ),
                    force = true
                )
                for (photo in aiCandidates) {
                    currentCoroutineContext().ensureActive()
                    val prediction = tfliteClassifier.classifyScannedFile(photo)
                    if (prediction != null) {
                        aiTagMap[photo.id] = prediction
                    }
                }
            }

            val aiTaggedFinalFiles = if (aiTagMap.isEmpty()) {
                finalFiles
            } else {
                finalFiles.map { file ->
                    val ai = aiTagMap[file.id]
                    if (ai != null) {
                        file.copy(
                            aiLabel = ai.rawLabel,
                            aiCategory = ai.smartCategory,
                            aiConfidencePercent = ai.confidencePercent
                        )
                    } else {
                        file
                    }
                }
            }

            // Stage 6: Folder-by-folder Treemap breakdown & final totals
            emitThrottled(
                ScanProgressState(
                    isScanning = true,
                    stage = ScanStage.CALCULATING,
                    filesChecked = aiTaggedFinalFiles.size,
                    categoriesFound = categoriesSeen.size,
                    duplicateGroupsDetected = duplicateGroups.size,
                    duplicatePotentialBytes = duplicateGroups.sumOf { it.potentialSavingsBytes },
                    recoverableBytesSoFar = aiTaggedFinalFiles.filter { it.riskLevel != RiskLevel.PROTECTED }.sumOf { it.sizeBytes },
                    currentFileLabel = "Building interactive Treemap storage map"
                ),
                force = true
            )

            val folderSummaries = aiTaggedFinalFiles
                .groupBy { it.folderLabel.ifBlank { "Root" } }
                .map { (folder, groupFiles) ->
                    FolderSizeInfo(
                        folderPath = folder,
                        fileCount = groupFiles.size,
                        totalBytes = groupFiles.sumOf { it.sizeBytes },
                        recoverableBytes = groupFiles.filter { it.riskLevel != RiskLevel.PROTECTED }.sumOf { it.sizeBytes }
                    )
                }
                .sortedByDescending { it.totalBytes }

            val safeBytes = aiTaggedFinalFiles.filter { it.riskLevel == RiskLevel.SAFE_TO_CLEAN }.sumOf { it.sizeBytes }
            val reviewBytes = aiTaggedFinalFiles.filter { it.riskLevel == RiskLevel.REVIEW_FIRST }.sumOf { it.sizeBytes }
            val protectedBytes = aiTaggedFinalFiles.filter { it.riskLevel == RiskLevel.PROTECTED }.sumOf { it.sizeBytes }

            emitThrottled(
                ScanProgressState(
                    isScanning = false,
                    stage = ScanStage.READY,
                    filesChecked = aiTaggedFinalFiles.size,
                    categoriesFound = categoriesSeen.size,
                    duplicateGroupsDetected = duplicateGroups.size,
                    duplicatePotentialBytes = duplicateGroups.sumOf { it.potentialSavingsBytes },
                    recoverableBytesSoFar = safeBytes + reviewBytes,
                    currentFileLabel = "Complete"
                ),
                force = true
            )

            val elapsedDurationMs = (SystemClock.elapsedRealtime() - scanStartedRealtimeMs).coerceAtLeast(1L)
            val totalImageCount = aiTaggedFinalFiles.count { it.category == FileCategory.IMAGES }
            val imageCapNote = if (totalImageCount > imageCap) {
                " • Photo quality check capped at $imageCap of $totalImageCount images"
            } else ""
            val wasAnyScanTruncated = wasExternalScanTruncated || wasSafScanTruncated
            val fileCapNote = when {
                wasExternalScanTruncated ->
                    " • File scan reached ${config.maxExternalFiles}-file cap (first ${config.maxExternalFiles} files scanned)"
                wasSafScanTruncated ->
                    " • SAF folder scan reached file/depth cap (first 5,000 files or depth ${config.maxDepth} scanned)"
                else -> ""
            }
            val coverageSummary = when {
                hasFullStorage -> "Full Device Storage (All Files Access): internal storage, empty folders, residual leftovers & app cache$fileCapNote$imageCapNote"
                safOnlyMode && grantedFolders.isNotEmpty() -> "SAF-Only Mode: ${grantedFolders.size} user-granted folder(s), ${pickedMediaUris.size} picked item(s) & app cache$fileCapNote$imageCapNote"
                grantedFolders.isNotEmpty() -> "SAF scoped mode: ${grantedFolders.size} user-granted folder(s), ${pickedMediaUris.size} picked item(s) & app cache$fileCapNote$imageCapNote"
                pickedMediaUris.isNotEmpty() -> "Photo Picker scoped mode (${pickedMediaUris.size} selected item(s) + app cache)$imageCapNote"
                else -> "Limited scope (grant All Files Access on Android 11+ or select a folder via SAF to scan device storage)"
            }
            val skippedCategoriesNote = when {
                hasFullStorage && wasExternalScanTruncated ->
                    "Stopped at ${config.maxExternalFiles} files for speed. Switch to Deep Scan (up to ${ScannerConfig.DEEP_MAX_FILES} files) for deeper coverage. System partitions and /data/data sandboxes are excluded by Android OS."
                wasSafScanTruncated ->
                    "SAF folder traversal hit the safety cap (5,000 files or depth ${config.maxDepth}). Grant specific subfolders or enable All Files Access on Android 11+ for complete coverage."
                hasFullStorage -> "Android system partitions and private /data/data app sandboxes are excluded by Android OS security."
                safOnlyMode -> "SAF-Only Fallback Mode is enabled in Privacy Center. Turn it off to scan full device storage with All Files Access (Android 11+)."
                android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R ->
                    "All Files Access requires Android 11 or newer. On Android 7–10, select folders via Storage Access Framework (SAF) or Photo Picker for safe scoped scanning."
                else -> "All Files Access is not granted yet. Grant All Files Access for full junk, empty folder & leftover scanning, or select folders via SAF."
            }

            ScanResultSummary(
                timestampMs = System.currentTimeMillis(),
                files = aiTaggedFinalFiles,
                duplicateGroups = duplicateGroups,
                similarMediaGroups = mediaQuality.similarGroups,
                videoSimilarGroups = videoSimilarGroups,
                sensitiveDocCandidates = sensitiveDocCandidates,
                residualFolders = residualFolders,
                thumbnailBloatFiles = aiTaggedFinalFiles.filter { it.isThumbnailBloat },
                zeroByteFiles = aiTaggedFinalFiles.filter { it.isZeroByteStub },
                blurryFiles = aiTaggedFinalFiles.filter { it.isBlurryCandidate },
                darkOrOverexposedFiles = aiTaggedFinalFiles.filter { it.isDarkOrOverexposed },
                corruptedMediaFiles = aiTaggedFinalFiles.filter { it.isCorruptedMedia },
                emptyFolders = emptyFolders,
                folderSummaries = folderSummaries,
                safeToCleanBytes = safeBytes,
                reviewFirstBytes = reviewBytes,
                protectedBytes = protectedBytes,
                hasCompletedScan = true,
                scanMode = config.mode,
                misnamedFilesCount = misnamedFilesCount,
                elapsedDurationMs = elapsedDurationMs,
                coverageSummary = coverageSummary,
                skippedCategoriesNote = skippedCategoriesNote,
                wasFileScanTruncated = wasAnyScanTruncated,
                scannedFileCap = when {
                    wasExternalScanTruncated -> config.maxExternalFiles
                    wasSafScanTruncated -> 5000
                    else -> null
                }
            )
        } catch (cancel: CancellationException) {
            val safeBytes = classifiedFiles.filter { it.riskLevel == RiskLevel.SAFE_TO_CLEAN }.sumOf { it.sizeBytes }
            val reviewBytes = classifiedFiles.filter { it.riskLevel == RiskLevel.REVIEW_FIRST }.sumOf { it.sizeBytes }
            val protectedBytes = classifiedFiles.filter { it.riskLevel == RiskLevel.PROTECTED }.sumOf { it.sizeBytes }
            emitThrottled(
                ScanProgressState(
                    isScanning = false,
                    stage = ScanStage.IDLE,
                    filesChecked = classifiedFiles.size,
                    categoriesFound = categoriesSeen.size,
                    recoverableBytesSoFar = safeBytes + reviewBytes,
                    wasCancelled = true
                ),
                force = true
            )
            return@withContext ScanResultSummary(
                timestampMs = System.currentTimeMillis(),
                files = classifiedFiles,
                safeToCleanBytes = safeBytes,
                reviewFirstBytes = reviewBytes,
                protectedBytes = protectedBytes,
                hasCompletedScan = classifiedFiles.isNotEmpty(),
                elapsedDurationMs = (SystemClock.elapsedRealtime() - scanStartedRealtimeMs).coerceAtLeast(1L),
                coverageSummary = "Scan cancelled by user — partial results shown",
                skippedCategoriesNote = "Some categories were skipped because the scan was stopped early."
            )
        }
    }

    companion object {
        private fun folderPatternMatches(pathLower: String, patternLower: String): Boolean {
            val normPath = pathLower.trimEnd('/')
            val normPattern = patternLower.trimEnd('/')
            if (normPattern.isBlank()) return false
            return if (normPattern.contains('/')) {
                normPath == normPattern ||
                    normPath.startsWith("$normPattern/") ||
                    normPath.contains("/$normPattern/") ||
                    normPath.endsWith("/$normPattern")
            } else {
                normPath.split('/').any { it == normPattern }
            }
        }

        /**
         * L-3 FILE whitelist matching semantics:
         * - Supports glob wildcards `*` (any sequence) and `?` (single character) against filename/path.
         * - Without wildcards, matches exact filename, full path suffix, or conservative substring
         *   (erring on the side of protection so rules like "passport" protect "my_passport_scan.jpg").
         */
        private fun filePatternMatches(nameLower: String, pathLower: String, patternLower: String): Boolean {
            if (patternLower.isBlank()) return false
            if (patternLower.contains('*') || patternLower.contains('?')) {
                val regexStr = buildString {
                    append('^')
                    for (ch in patternLower) {
                        when (ch) {
                            '*' -> append(".*")
                            '?' -> append('.')
                            else -> append(Regex.escape(ch.toString()))
                        }
                    }
                    append('$')
                }
                val regex = Regex(regexStr)
                return regex.matches(nameLower) || regex.matches(pathLower)
            }
            return nameLower == patternLower ||
                nameLower.contains(patternLower) ||
                pathLower.endsWith("/$patternLower") ||
                pathLower == patternLower
        }

        fun matchesWhitelist(file: ScannedFile, rules: List<WhitelistEntity>): Boolean {
            if (rules.isEmpty()) return false
            val pathLower = (file.absolutePath ?: "${file.folderLabel}/${file.name}").lowercase(Locale.US)
            val folderLower = file.folderLabel.lowercase(Locale.US)
            val extLower = file.extension.lowercase(Locale.US)
            val nameLower = file.name.lowercase(Locale.US)

            return rules.any { rule ->
                val p = rule.pattern.trim().lowercase(Locale.US).removePrefix(".")
                if (p.isBlank()) return@any false
                when (rule.ruleType.uppercase(Locale.US)) {
                    "FOLDER" -> folderPatternMatches(pathLower, p) || folderPatternMatches(folderLower, p)
                    "EXTENSION" -> extLower == p
                    "FILE" -> filePatternMatches(nameLower, pathLower, p)
                    else -> folderPatternMatches(pathLower, p) || filePatternMatches(nameLower, pathLower, p)
                }
            }
        }

        fun matchesWhitelistPath(absolutePath: String, rules: List<WhitelistEntity>): Boolean {
            if (rules.isEmpty() || absolutePath.isBlank()) return false
            val pathLower = absolutePath.lowercase(Locale.US)
            val fileObj = File(absolutePath)
            val nameLower = fileObj.name.lowercase(Locale.US)
            val extLower = fileObj.extension.lowercase(Locale.US)
            return rules.any { rule ->
                val p = rule.pattern.trim().lowercase(Locale.US).removePrefix(".")
                if (p.isBlank()) return@any false
                when (rule.ruleType.uppercase(Locale.US)) {
                    "FOLDER" -> folderPatternMatches(pathLower, p)
                    "EXTENSION" -> extLower == p
                    "FILE" -> filePatternMatches(nameLower, pathLower, p)
                    else -> folderPatternMatches(pathLower, p) || filePatternMatches(nameLower, pathLower, p)
                }
            }
        }
    }
}
