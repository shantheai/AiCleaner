package com.example.data.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * M-6 & L-8: Verifies the full non-destructive Room migration chain (v1 -> v10)
 * against a real SQLite database seeded at v1 and intermediate versions, ensuring
 * zero data loss and proper backfill of v10 structured automation schedules.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomMigrationRobolectricTest {

    @Test
    fun fullMigrationChain_v1ToV10_preservesSeededUserDataAndBackfillsSchedules() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v1_to_v10_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        try {
            // 1. Create a genuine v1 SQLite database with the original v1 tables and seed rows
            val config = SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `scan_history` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `timestampMs` INTEGER NOT NULL,
                                `filesScanned` INTEGER NOT NULL,
                                `safeBytes` INTEGER NOT NULL,
                                `reviewBytes` INTEGER NOT NULL,
                                `protectedBytes` INTEGER NOT NULL,
                                `duplicateGroups` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `clean_history` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `timestampMs` INTEGER NOT NULL,
                                `filesRemoved` INTEGER NOT NULL,
                                `bytesFreed` INTEGER NOT NULL,
                                `duplicatesReviewed` INTEGER NOT NULL,
                                `protectedTouched` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `granted_folders` (
                                `uriString` TEXT PRIMARY KEY NOT NULL,
                                `displayName` TEXT NOT NULL,
                                `grantedAtMs` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        // Seed v1 rows
                        db.execSQL(
                            "INSERT INTO `scan_history` (`timestampMs`,`filesScanned`,`safeBytes`,`reviewBytes`,`protectedBytes`,`duplicateGroups`) VALUES (1700000000000, 420, 102400, 204800, 512000, 3)"
                        )
                        db.execSQL(
                            "INSERT INTO `clean_history` (`timestampMs`,`filesRemoved`,`bytesFreed`,`duplicatesReviewed`,`protectedTouched`) VALUES (1700000100000, 12, 409600, 2, 0)"
                        )
                        db.execSQL(
                            "INSERT INTO `granted_folders` (`uriString`,`displayName`,`grantedAtMs`) VALUES ('content://com.android.externalstorage.documents/tree/primary%3ADownload', 'Downloads', 1700000200000)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()

            val helper = FrameworkSQLiteOpenHelperFactory().create(config)
            helper.writableDatabase.use { db ->
                // Step through v1 -> v6 so we can also seed intermediate tables (trash, whitelist, vault, legacy automation_rules)
                CleanerDatabase.MIGRATION_1_2.migrate(db)
                db.execSQL(
                    "INSERT INTO `whitelist_rules` (`ruleType`,`pattern`,`label`,`createdAtMs`) VALUES ('FILE','IMG_*.jpg','Camera Keep',1700000300000)"
                )
                CleanerDatabase.MIGRATION_2_3.migrate(db)
                CleanerDatabase.MIGRATION_3_4.migrate(db)
                CleanerDatabase.MIGRATION_4_5.migrate(db)
                CleanerDatabase.MIGRATION_5_6.migrate(db)
                // Seed pre-v10 automation rules with text-only schedule labels
                db.execSQL(
                    "INSERT INTO `automation_rules` (`name`,`isEnabled`,`triggerType`,`thresholdPercent`,`scheduleLabel`,`actionType`,`lastRunMs`,`lastResultSummary`) " +
                        "VALUES ('Sunday Cleanup', 1, 'TIME_OF_DAY', 0, 'Every Sunday', 'CLEAN_TRASH', 0, 'Never run yet')"
                )
                db.execSQL(
                    "INSERT INTO `automation_rules` (`name`,`isEnabled`,`triggerType`,`thresholdPercent`,`scheduleLabel`,`actionType`,`lastRunMs`,`lastResultSummary`) " +
                        "VALUES ('Nightly Sweep', 1, 'TIME_OF_DAY', 0, 'Nightly 2:00 AM', 'CLEAN_EMPTY_FOLDERS', 0, 'Never run yet')"
                )
                db.version = 6
            }
            helper.close()

            // 2. Open with Room at version 10 using CleanerDatabase.ALL_MIGRATIONS (executes 6->7->8->9->10 + Room schema validation!)
            val roomDb = Room.databaseBuilder(context, CleanerDatabase::class.java, dbName)
                .addMigrations(*CleanerDatabase.ALL_MIGRATIONS)
                .allowMainThreadQueries()
                .build()

            try {
                val dao = roomDb.cleanerDao()
                val scans = dao.getAllScanHistoryOnce()
                assertEquals(1, scans.size)
                assertEquals(420, scans.first().filesScanned)
                assertEquals("NORMAL", scans.first().scanMode)

                val cleans = dao.getAllCleanHistoryOnce()
                assertEquals(1, cleans.size)
                assertEquals(12, cleans.first().filesRemoved)

                val whitelist = dao.getWhitelistOnce()
                assertEquals(1, whitelist.size)
                assertEquals("IMG_*.jpg", whitelist.first().pattern)

                val rules = dao.getAutomationRulesOnce()
                assertEquals(2, rules.size)
                val sundayRule = rules.first { it.name == "Sunday Cleanup" }
                val nightlyRule = rules.first { it.name == "Nightly Sweep" }
                assertEquals(1, sundayRule.scheduleDayOfWeek)
                assertEquals(-2, nightlyRule.scheduleHour)
                assertTrue(roomDb.openHelper.readableDatabase.version == 10)
            } finally {
                roomDb.close()
            }
        } finally {
            SQLiteDatabase.deleteDatabase(dbFile)
        }
    }
}
