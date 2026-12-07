package com.ohadsam.osmusic.files

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.work.*
import com.ohadsam.osmusic.core.library.SongRepo
import com.ohadsam.osmusic.log.AppLog
import com.ohadsam.osmusic.youtube.YouTube
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Saved copies of songs: the original audio stream, as is, in the app's private folder (nothing needs a storage permission). */
object Saves {
    const val TAG = "save"
    fun tagOf(id: String) = "save:$id"

    fun dir(ctx: Context) = File(ctx.filesDir, "songs").apply { mkdirs() }
    fun fileOf(ctx: Context, id: String) = File(dir(ctx), "$id.m4a")

    /** Starts (or keeps) saving a song; with [wifiOnly] the work simply waits until Wi-Fi (or any unmetered network) is there. */
    fun enqueue(ctx: Context, id: String, wifiOnly: Boolean) {
        val req = OneTimeWorkRequestBuilder<DownloadWorker>().setInputData(workDataOf("id" to id)).addTag(TAG).addTag(tagOf(id))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(tagOf(id), ExistingWorkPolicy.KEEP, req)
    }

    /** Holder id -> id of the song whose real file it uses ("<holder>.alias" holds the owner's id): the smart repository keeps one file per recording. */
    fun aliases(ctx: Context): Map<String, String> = dir(ctx).listFiles { f -> f.name.endsWith(".alias") }.orEmpty().mapNotNull { f ->
        val owner = runCatching { f.readText().trim() }.getOrNull().orEmpty()
        if (owner.matches(ID)) f.name.removeSuffix(".alias") to owner else null
    }.toMap()
    private val ID = Regex("[A-Za-z0-9_-]{1,40}")

    /** [id] now uses the file of [owner] (no download, no second copy). */
    fun link(ctx: Context, id: String, owner: String) {
        if (id.matches(ID) && owner.matches(ID) && fileOf(ctx, owner).length() > 0) runCatching { File(dir(ctx), "$id.alias").writeText(owner) }
    }

    /**
     * [id] gives up its saved copy. The file itself goes only when no other song uses it; if others do, it is handed to one of them
     * (renamed) and the rest are pointed at the new owner. Call before the library forgets the copy, then rescan.
     */
    fun release(ctx: Context, id: String) {
        val r = SongRepo.release(aliases(ctx), id)
        val own = fileOf(ctx, id)
        when {
            r.dropAlias -> File(dir(ctx), "$id.alias").delete()
            r.deleteOwn -> own.delete()
            r.promoteTo != null -> {
                val to = r.promoteTo
                if (own.renameTo(fileOf(ctx, to))) { File(dir(ctx), "$to.alias").delete(); r.repoint.forEach { link(ctx, it, to) } }
            }
        }
    }

    /** What is on disk: video id to (address of the file it uses, size). Real files of songs the library does not know (and nobody points at) are removed to free the space. */
    suspend fun scan(ctx: Context, known: Set<String>): Map<String, Pair<String, Long>> = withContext(Dispatchers.IO) {
        val out = HashMap<String, Pair<String, Long>>()
        val files = dir(ctx).listFiles().orEmpty()
        val real = files.filter { it.name.endsWith(".m4a") }.associateBy { it.name.removeSuffix(".m4a") }
        val al = aliases(ctx)
        val used = al.filterKeys { it in known }.values.toSet()
        real.forEach { (id, f) -> if (id in known && f.length() > 0) out[id] = Uri.fromFile(f).toString() to f.length() else if (id !in known && id !in used) f.delete() }
        files.filter { it.name.endsWith(".alias") }.forEach { f ->
            val id = f.name.removeSuffix(".alias"); val target = al[id]?.let { real[it] }
            if (id in known && id !in out && target != null && target.length() > 0) out[id] = Uri.fromFile(target).toString() to target.length() else f.delete()
        }
        out
    }

    /** Another saved file with exactly the same bytes (same size, then same SHA-256), or null: the same recording downloaded under two links is kept once. */
    fun sameBytes(ctx: Context, file: File): String? {
        val others = dir(ctx).listFiles { f -> f.name.endsWith(".m4a") && f.path != file.path && f.length() == file.length() }.orEmpty()
        if (others.isEmpty()) return null
        val mine = sha256(file)
        return others.firstOrNull { sha256(it) == mine }?.name?.removeSuffix(".m4a")
    }
    private fun sha256(f: File): String {
        val md = java.security.MessageDigest.getInstance("SHA-256"); val buf = ByteArray(64 * 1024)
        f.inputStream().use { i -> while (true) { val n = i.read(buf); if (n < 0) break; md.update(buf, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** The system share sheet with the audio file (a saved copy through the app's FileProvider, a phone file through its own address). */
    fun share(ctx: Context, file: String) {
        val u = Uri.parse(file)
        val uri = if (u.scheme == "file") FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", File(u.path!!)) else u
        val send = Intent(Intent.ACTION_SEND).setType("audio/*").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri("", uri)
        ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
}

/** Downloads one song in 1 MB pieces (a single long request from the video servers is throttled), reporting progress; waits for its network constraint. */
class DownloadWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val id = inputData.getString("id") ?: return@withContext Result.failure()
        val out = Saves.fileOf(applicationContext, id)
        if (out.exists() && out.length() > 0) return@withContext Result.success()
        val tmp = File(out.path + ".part")
        try {
            val url = YouTube.audioUrl(id)
            var start = 0L; var total = -1L; var lastPct = -1
            tmp.outputStream().use { os ->
                val buf = ByteArray(64 * 1024)
                while (total < 0 || start < total) {
                    val c = URL(url).openConnection() as HttpURLConnection
                    c.connectTimeout = 15_000; c.readTimeout = 30_000
                    c.setRequestProperty("Range", "bytes=$start-${start + CHUNK - 1}")
                    val code = c.responseCode
                    if (code != 200 && code != 206) throw IOException("http $code")
                    val range = c.getHeaderField("Content-Range")?.substringAfter('/')?.toLongOrNull()
                    total = range ?: c.contentLengthLong.takeIf { it > 0 } ?: (start + 1)
                    var got = 0L
                    c.inputStream.use { ins ->
                        while (true) {
                            val n = ins.read(buf); if (n < 0) break
                            os.write(buf, 0, n); got += n
                            if (isStopped) throw CancellationException("stopped")
                        }
                    }
                    if (got == 0L) throw IOException("empty piece")
                    start += got
                    if (code == 200) { total = start; break } // the server ignored the range and sent everything
                    val pct = if (total > 0) (start * 100 / total).toInt() else 0
                    if (pct != lastPct) { lastPct = pct; setProgress(workDataOf("p" to pct)) }
                }
            }
            if (start == 0L) throw IOException("nothing received")
            if (!tmp.renameTo(out)) { tmp.copyTo(out, true); tmp.delete() }
            Saves.sameBytes(applicationContext, out)?.let { twin -> // the same bytes are already on the phone under another link: keep one file, point this song at it
                out.delete(); Saves.link(applicationContext, id, twin); AppLog.i("save", "saved $id as a link to $twin (identical file)"); return@withContext Result.success()
            }
            AppLog.i("save", "saved $id, $start bytes")
            Result.success()
        } catch (e: CancellationException) { tmp.delete(); throw e }
        catch (e: Exception) {
            tmp.delete()
            val blocked = YouTube.isBlocked(e)
            AppLog.e("save", "saving $id failed: ${e.javaClass.simpleName}: ${e.message}")
            if (!blocked && e is IOException && runAttemptCount < 2) Result.retry() else Result.failure(workDataOf("err" to if (blocked) "blocked" else "failed"))
        }
    }
    private companion object { const val CHUNK = 1_000_000L }
}
