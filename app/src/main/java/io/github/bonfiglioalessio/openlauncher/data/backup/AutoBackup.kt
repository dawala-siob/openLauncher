package io.github.bonfiglioalessio.openlauncher.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import io.github.bonfiglioalessio.openlauncher.data.repository.AutoBackupPrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Automatic backups run at most weekly, checked when the launcher starts. */
const val AUTO_BACKUP_INTERVAL_MILLIS: Long = 7L * 24 * 60 * 60 * 1000
const val AUTO_BACKUP_FILE_NAME = "siobi-launcher-auto-backup.json"

/** Pure due-check so the schedule can be unit tested. */
fun isAutoBackupDue(prefs: AutoBackupPrefs, nowMillis: Long): Boolean {
    if (!prefs.enabled || prefs.treeUri.isNullOrBlank()) return false
    if (prefs.lastAtMillis <= 0L) return true
    // A clock set backwards must not stall backups forever.
    if (nowMillis < prefs.lastAtMillis) return true
    return nowMillis - prefs.lastAtMillis >= AUTO_BACKUP_INTERVAL_MILLIS
}

/**
 * Writes the same backup format as manual export into the folder the user
 * picked once (SAF tree URI with a persisted grant). One file is overwritten
 * in place. Failures are silent for the user but recorded in prefs so
 * Settings can show the last status. No WorkManager: the check runs on
 * launcher start, which for a home app is effectively always.
 */
object AutoBackupManager {

    suspend fun runIfDue(
        context: Context,
        prefsRepository: PrefsRepository,
        backupRepository: LauncherBackupRepository,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        val prefs = prefsRepository.autoBackup.first()
        if (!isAutoBackupDue(prefs, nowMillis)) return false
        return runNow(context, prefsRepository, backupRepository, prefs, nowMillis)
    }

    suspend fun runNow(
        context: Context,
        prefsRepository: PrefsRepository,
        backupRepository: LauncherBackupRepository,
        prefs: AutoBackupPrefs,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        val treeUri = prefs.treeUri?.let(Uri::parse) ?: return false
        val success = withContext(Dispatchers.IO) {
            runCatching {
                val fileUri = findOrCreateBackupFile(context, treeUri)
                    ?: error("Could not create backup file in picked folder")
                backupRepository.export(fileUri, includeTodos = true)
            }.onFailure { AppLogger.w(TAG, "Automatic backup failed", it) }
                .getOrDefault(false)
        }
        prefsRepository.recordAutoBackupResult(nowMillis, success)
        return success
    }

    /** Reuses [AUTO_BACKUP_FILE_NAME] in the tree when present, else creates it. */
    private fun findOrCreateBackupFile(context: Context, treeUri: Uri): Uri? {
        val resolver = context.contentResolver
        val treeDocumentId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocumentId)
        resolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                if (cursor.getString(1) == AUTO_BACKUP_FILE_NAME) {
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(0))
                }
            }
        }
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocumentId)
        return DocumentsContract.createDocument(
            resolver,
            parentUri,
            "application/json",
            AUTO_BACKUP_FILE_NAME,
        )
    }

    private const val TAG = "AutoBackup"
}
