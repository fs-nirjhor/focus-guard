package com.focusguard.app.util

import android.content.Context
import android.net.Uri
import com.focusguard.app.data.AppDatabase
import java.io.File

/**
 * Copies an account's raw .db file to/from a user-chosen folder (SAF URI).
 *
 * If that folder happens to be a locally installed cloud app's own sync
 * folder (Google Drive, OneDrive, Mega, Terabox, etc.), that app uploads
 * the copied file on its own — this app never makes a network call itself
 * and never requests internet permission.
 */
object BackupHelper {

    /** Copies the given account's live .db file out to the folder the user picked. */
    fun exportAccount(context: Context, username: String, destinationFolder: Uri): Result<String> {
        return try {
            val dbFile = AppDatabase.dbFile(context, username)
            if (!dbFile.exists()) return Result.failure(IllegalStateException("No local data for this account yet"))

            val docFolder = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, destinationFolder)
                ?: return Result.failure(IllegalStateException("Could not open the chosen folder"))

            val fileName = "${username}.focusguard.db"
            docFolder.findFile(fileName)?.delete()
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

    /** Imports a previously exported .db file (picked by the user) as a local account. */
    fun importAccount(context: Context, sourceFileUri: Uri, usernameOverride: String?): Result<String> {
        return try {
            val rawName = usernameOverride?.takeIf { it.isNotBlank() }
                ?: (sourceFileUri.lastPathSegment ?: "imported")
                    .substringAfterLast('/')
                    .removeSuffix(".focusguard.db")
                    .removeSuffix(".db")

            val target = AppDatabase.dbFile(context, rawName)
            target.parentFile?.mkdirs()
            context.contentResolver.openInputStream(sourceFileUri)?.use { input ->
                target.outputStream().use { out -> input.copyTo(out) }
            } ?: return Result.failure(IllegalStateException("Could not read the selected file"))

            Result.success(rawName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
