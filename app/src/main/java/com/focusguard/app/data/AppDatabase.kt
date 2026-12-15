package com.focusguard.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * There is one local profile per device now (no login/signup), so there is
 * one fixed database file: "focusguard.db" in the app's private storage.
 * The user's display name lives separately in SharedPreferences (see
 * ProfileManager) so importing a backup never overwrites it.
 */
@Database(
    entities = [FocusSession::class, SessionRun::class, ExtraTimeRequest::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun usageDao(): UsageDao

    companion object {
        private const val DB_NAME = "focusguard.db"

        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DB_NAME)
                // Schema changed (removed old account table); older installs rebuild clean.
                .fallbackToDestructiveMigration()
                .build()
                .also { instance = it }
        }

        fun dbFile(context: Context) = context.getDatabasePath(DB_NAME)

        /** Used by BackupHelper when importing: replace the file, then drop the cached instance. */
        fun resetInstance() {
            instance?.close()
            instance = null
        }
    }
}
