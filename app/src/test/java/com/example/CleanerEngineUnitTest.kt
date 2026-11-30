package com.example

import com.example.data.database.CleanHistoryEntity
import com.example.data.database.ScanHistoryEntity
import com.example.data.storage.RawFileMetadata
import com.example.domain.model.AppThemeMode
import com.example.domain.model.FileCategory
import com.example.domain.model.FileSource
import com.example.domain.model.RiskLevel
import com.example.domain.model.UserPreferences
import com.example.scanner.DuplicateDetector
import com.example.scanner.FileClassifier
import com.example.security.KeystoreCryptoManager
import com.example.utils.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CleanerEngineUnitTest {

    @Test
    fun classifier_marksTempAndCacheAsSafe_andPersonalPhotoAsProtected() {
        val now = 1_700_000_000_000L
        val tempFile = RawFileMetadata(
            id = "1",
            name = "debug_trace.tmp",
            uriString = "file:///tmp/debug_trace.tmp",
            absolutePath = "/tmp/debug_trace.tmp",
            sizeBytes = 4096L,
            lastModifiedMs = now - 10_000L,
            mimeType = "text/plain",
            source = FileSource.SAF_FOLDER,
            folderLabel = "Downloads",
            canDeleteDirectly = true
        )
        val personalPhoto = RawFileMetadata(
            id = "2",
            name = "IMG_20260101.jpg",
            uriString = "content://media/2",
            absolutePath = null,
            sizeBytes = 3_500_000L,
            lastModifiedMs = now - 5_000_000L,
            mimeType = "image/jpeg",
            source = FileSource.SAF_FOLDER,
            folderLabel = "DCIM/Camera",
            canDeleteDirectly = true
        )
        val apkInstaller = RawFileMetadata(
            id = "3",
            name = "old_installer.apk",
            uriString = "content://media/3",
            absolutePath = null,
            sizeBytes = 15_000_000L,
            lastModifiedMs = now - (45L * 24 * 60 * 60 * 1000),
            mimeType = "application/vnd.android.package-archive",
            source = FileSource.SAF_FOLDER,
            folderLabel = "Downloads",
            canDeleteDirectly = true
        )

        val classifiedTemp = FileClassifier.classify(tempFile, now)
        val classifiedPhoto = FileClassifier.classify(personalPhoto, now)
        val classifiedApk = FileClassifier.classify(apkInstaller, now)

        assertEquals(RiskLevel.SAFE_TO_CLEAN, classifiedTemp.riskLevel)
        assertEquals(FileCategory.JUNK, classifiedTemp.category)

        assertEquals(RiskLevel.PROTECTED, classifiedPhoto.riskLevel)
        assertEquals(FileCategory.IMAGES, classifiedPhoto.category)

        assertEquals(RiskLevel.REVIEW_FIRST, classifiedApk.riskLevel)
        assertEquals(FileCategory.ARCHIVES, classifiedApk.category)
    }

    @Test
    fun duplicateDetector_sha256MatchesIdenticalBytesAndDiffersOtherwise() {
        val hashA = DuplicateDetector.computeSha256FromBytes("ai_cleaner_payload".toByteArray())
        val hashB = DuplicateDetector.computeSha256FromBytes("ai_cleaner_payload".toByteArray())
        val hashC = DuplicateDetector.computeSha256FromBytes("different_payload".toByteArray())

        assertEquals(hashA, hashB)
        assertNotEquals(hashA, hashC)
        assertEquals(64, hashA.length)
    }

    @Test
    fun formatUtils_formatsBytesAndAgeAccurately() {
        assertEquals("0 B", FormatUtils.formatBytes(0L))
        assertEquals("512 B", FormatUtils.formatBytes(512L))
        assertEquals("1.00 KB", FormatUtils.formatBytes(1024L))
        assertEquals("2.00 MB", FormatUtils.formatBytes(2L * 1024L * 1024L))

        val now = 1_700_000_000_000L
        assertEquals("Today", FormatUtils.formatAge(now - 3600_000L, now))
        assertEquals("5 days ago", FormatUtils.formatAge(now - 5L * 86_400_000L, now))
    }

    @Test
    fun encryptedBackup_roundTripPreservesPreferencesAndHistory() {
        val original = KeystoreCryptoManager.BackupPayload(
            preferences = UserPreferences(
                themeMode = AppThemeMode.EMERALD_INTELLIGENCE,
                hindiEnabled = true,
                performanceMode = true,
                onboardingCompleted = true
            ),
            scanHistory = listOf(
                ScanHistoryEntity(
                    timestampMs = 1_700_000_000_000L,
                    filesScanned = 240,
                    safeBytes = 12_000_000L,
                    reviewBytes = 40_000_000L,
                    protectedBytes = 120_000_000L,
                    duplicateGroups = 3
                )
            ),
            cleanHistory = listOf(
                CleanHistoryEntity(
                    timestampMs = 1_700_000_050_000L,
                    filesRemoved = 18,
                    bytesFreed = 12_000_000L,
                    duplicatesReviewed = 3,
                    protectedTouched = 0
                )
            )
        )

        val encrypted = KeystoreCryptoManager.encryptBackup(original, "strong-local-pass")
        val decrypted = KeystoreCryptoManager.decryptBackup(encrypted, "strong-local-pass")

        assertEquals(AppThemeMode.EMERALD_INTELLIGENCE, decrypted.preferences.themeMode)
        assertTrue(decrypted.preferences.hindiEnabled)
        assertEquals(1, decrypted.scanHistory.size)
        assertEquals(240, decrypted.scanHistory.first().filesScanned)
        assertEquals(1, decrypted.cleanHistory.size)
        assertEquals(0, decrypted.cleanHistory.first().protectedTouched)
    }

    @Test
    fun settingsSafety_biometricAndPermissionHelpersDoNotThrow() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        // Must never throw SecurityException when SettingsScreen composes
        com.example.security.BiometricLockHelper.isDeviceSecurityAvailable(context)
        com.example.utils.PermissionHelper.hasUsageStatsAccess(context)
        com.example.utils.PermissionHelper.createNotificationHistorySettingsIntent()
        com.example.utils.PermissionHelper.createAllAppsNotificationSettingsIntent()
        assertTrue(true)
    }
}
