package com.focusguard.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountSettings::class,
        FocusSession::class,
        SessionRun::class,
        ExtraTimeRequest::class,
        AppUsageDaily::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun sessionDao(): SessionDao
    abstract fun usageDao(): UsageDao

    companion object {
        /**
         * Each account gets its own physical database file: "<username>.db",
         * stored under the app's private database directory. This is what
         * keeps every account's data in a separate file on disk, as requested.
         */
        fun open(context: Context, username: String): AppDatabase {
            val safeName = username.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "$safeName.db"
            ).build()
        }

        /** Lists the usernames (derived from .db file names) that exist on this device. */
        fun listLocalAccounts(context: Context): List<String> {
            val dbDir = context.getDatabasePath("x").parentFile ?: return emptyList()
            if (!dbDir.exists()) return emptyList()
            return dbDir.listFiles { f -> f.isFile && f.name.endsWith(".db") }
                ?.map { it.name.removeSuffix(".db") }
                ?.sorted()
                ?: emptyList()
        }

        fun dbFile(context: Context, username: String) =
            context.getDatabasePath("${username.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")}.db")
    }
}
