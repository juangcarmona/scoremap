package scoremap.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Version 2 adds song-owned PDF attachments; every version 1 row is left exactly as it was. */
internal val Migration1To2: Migration =
    object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `attachments` (`songId` TEXT NOT NULL, `position` INTEGER NOT NULL, " +
                    "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `sha256` TEXT NOT NULL, `bytes` INTEGER NOT NULL, " +
                    "`pages` INTEGER NOT NULL, `lastPage` INTEGER NOT NULL, PRIMARY KEY(`songId`, `position`))",
            )
        }
    }

private const val VERSION_TWO = 2
private const val VERSION_THREE = 3
private const val VERSION_FOUR = 4
private const val VERSION_FIVE = 5
private const val VERSION_SIX = 6
private const val VERSION_SEVEN = 7
private const val VERSION_EIGHT = 8

/** Version 3 adds the song key, section lyrics and cues; existing rows keep an unknown key and no text. */
internal val Migration2To3: Migration =
    object : Migration(VERSION_TWO, VERSION_THREE) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `songs` ADD COLUMN `songKey` TEXT")
            db.execSQL("ALTER TABLE `revisions` ADD COLUMN `songKey` TEXT")
            for (table in listOf("sections", "revision_sections")) {
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `lyrics` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `cue` TEXT NOT NULL DEFAULT ''")
            }
        }
    }

/** Version 4 stores each section's measures and chord events; existing sections keep an empty form. */
internal val Migration3To4: Migration =
    object : Migration(VERSION_THREE, VERSION_FOUR) {
        override fun migrate(db: SupportSQLiteDatabase) {
            for (table in listOf("sections", "revision_sections")) {
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `measures` TEXT NOT NULL DEFAULT ''")
            }
        }
    }

/** Version 5 stores each song's performed parts and voicings; existing songs keep no parts. */
internal val Migration4To5: Migration =
    object : Migration(VERSION_FOUR, VERSION_FIVE) {
        override fun migrate(db: SupportSQLiteDatabase) {
            for (table in listOf("songs", "revisions")) {
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `parts` TEXT NOT NULL DEFAULT ''")
            }
        }
    }

/** Version 6 stores each song's devices and bindings; existing songs keep none. */
internal val Migration5To6: Migration =
    object : Migration(VERSION_FIVE, VERSION_SIX) {
        override fun migrate(db: SupportSQLiteDatabase) {
            for (table in listOf("songs", "revisions")) {
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `arrangement` TEXT NOT NULL DEFAULT ''")
            }
        }
    }

/** Version 7 adds optional per-section performance setup notes. */
internal val Migration6To7: Migration =
    object : Migration(VERSION_SIX, VERSION_SEVEN) {
        override fun migrate(db: SupportSQLiteDatabase) {
            for (table in listOf("sections", "revision_sections")) {
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `performanceSetup` TEXT NOT NULL DEFAULT ''")
            }
        }
    }

internal val Migration7To8: Migration =
    object : Migration(VERSION_SEVEN, VERSION_EIGHT) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `sets` ADD COLUMN `artwork` TEXT")
        }
    }
