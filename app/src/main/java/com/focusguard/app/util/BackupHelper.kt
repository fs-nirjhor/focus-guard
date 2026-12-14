package com.focusguard.app.util

import android.content.Context
import android.net.Uri
import com.focusguard.app.data.AppDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Copies the single local .db file to/from a user-chosen folder (SAF URI).
 *
 * If that folder happens to be a locally installed cloud app's own sync
 * folder (Google Drive, OneDrive, Mega, Terabox, etc.), that app uploads
 * the copied file on its own — this app never makes a network call itself
 * and never requests internet permission. Importing never touches the
 * display name (ProfileManager), which is stored separately on purpose.
 */
object BackupHelper {

    fun exportData(context: Context, destinationFolder: Uri): Result<String> {
        return try {
            val dbFile = AppDatabase.dbFile(context)
            if (!dbFile.exists()) return Result.failure(IllegalStateException("No data to back up yet"))

            val docFolder = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, destinationFolder)
                ?: return Result.failure(IllegalStateException("Could not open the chosen folder"))

            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
            val fileName = "focusguard-backup-$stamp.db"
            val target = docFolder.createFile("application/octet-stream", fileName)
                ?: return Result.failure(IllegalStateException("Could not create the backup file"))

            context.contentResolver.openOutputStream(target.uri)?.use { out ->
                dbFile.inputStream().use { input -> input.copyTo(out) }
            }
            Result.success(fileName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun importData(context: Context, sourceFileUri: Uri): Result<Unit> {
        return try {
            val target = AppDatabase.dbFile(context)
            AppDatabase.resetInstance() // close any open connection before overwriting the file
            target.parentFile?.mkdirs()
            context.contentResolver.openInputStream(sourceFileUri)?.use { input ->
                target.outputStream().use { out -> input.copyTo(out) }
            } ?: return Result.failure(IllegalStateException("Could not read the selected file"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
