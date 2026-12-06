package com.ohadsam.osmusic.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ohadsam.osmusic.Prefs
import com.ohadsam.osmusic.core.backup.AutoBackup
import com.ohadsam.osmusic.library.LibraryStore
import com.ohadsam.osmusic.log.AppLog
import java.util.concurrent.TimeUnit

/** The weekly backup into the folder the person picked (the system folder picker gives access to that one folder only; nothing is sent anywhere). */
object AutoBackupRunner {
    private const val WORK = "auto-backup"

    fun schedule(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<AutoBackupWorker>(AutoBackup.INTERVAL_DAYS.toLong(), TimeUnit.DAYS).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun cancel(ctx: Context) { WorkManager.getInstance(ctx).cancelUniqueWork(WORK) }

    /** A readable name for the chosen folder, e.g. `Documents/Backups`. */
    fun folderLabel(uriText: String): String = runCatching { Uri.decode(DocumentsContract.getTreeDocumentId(Uri.parse(uriText))).substringAfter(':') }.getOrDefault("").ifEmpty { "/" }

    /** Writes this week's file, then drops automatic copies beyond the newest few. True when the file was written. */
    fun runNow(ctx: Context): Boolean {
        val prefs = Prefs(ctx); val text = prefs.autoBackupUri
        if (text.isEmpty()) return false
        return try {
            val tree = Uri.parse(text); val cr = ctx.contentResolver
            val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            val kids = children(ctx, tree)
            val name = AutoBackup.fileName(System.currentTimeMillis())
            val target = kids.firstOrNull { it.second == name }?.first?.let { DocumentsContract.buildDocumentUriUsingTree(tree, it) } ?: DocumentsContract.createDocument(cr, parent, "text/plain", name) ?: error("could not create $name")
            val bytes = BackupIo.encodeAll(ctx, LibraryStore(ctx))
            cr.openOutputStream(target, "wt")!!.use { it.write(bytes) }
            val names = kids.map { it.second } + name
            AutoBackup.toDelete(names.distinct()).forEach { old -> kids.firstOrNull { it.second == old }?.first?.let { id -> runCatching { DocumentsContract.deleteDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, id)) } } }
            prefs.lastAutoBackup = System.currentTimeMillis()
            AppLog.i("backup", "weekly backup written ($name)"); true
        } catch (e: Exception) { AppLog.e("backup", "weekly backup failed: ${e.javaClass.simpleName}: ${e.message}"); false }
    }

    private fun children(ctx: Context, tree: Uri): List<Pair<String, String>> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val out = ArrayList<Pair<String, String>>()
        ctx.contentResolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c -> while (c.moveToNext()) out += c.getString(0) to c.getString(1) }
        return out
    }
}

class AutoBackupWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        if (prefs.autoBackupUri.isEmpty()) return Result.success()
        return if (AutoBackupRunner.runNow(applicationContext)) Result.success() else Result.retry()
    }
}
