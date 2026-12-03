package com.ohadsam.osmusic.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import com.ohadsam.osmusic.BuildConfig
import com.ohadsam.osmusic.core.update.UpdateMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** In-app update: find the latest GitHub release, download os-music.apk, verify (sha256, package, versionCode, same signature), install as an UPDATE. Decisions live in [UpdateMath]. */
class Updater(context: Context) : UpdateSource {
    private val ctx = context.applicationContext

    sealed interface Check {
        data class Available(val version: String, val apkUrl: String, val shaUrl: String) : Check
        data object UpToDate : Check
        data class Failed(val message: String) : Check
    }

    override suspend fun check(): Check = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject(httpText(UpdateMath.LATEST_API))
            val version = UpdateMath.versionFromTitle(json.optString("name")) ?: return@withContext Check.Failed("no version in release")
            if (!UpdateMath.isNewer(BuildConfig.VERSION_NAME, version)) return@withContext Check.UpToDate
            var apk: String? = null
            var sha: String? = null
            val assets = json.optJSONArray("assets")
            for (i in 0 until (assets?.length() ?: 0)) {
                val a = assets!!.getJSONObject(i)
                val url = a.optString("browser_download_url")
                when (a.optString("name")) { UpdateMath.APK_NAME -> apk = url; UpdateMath.SHA_NAME -> sha = url }
            }
            if (apk == null || sha == null || !UpdateMath.validUrl(apk) || !UpdateMath.validUrl(sha)) return@withContext Check.Failed("unexpected release files")
            Check.Available(version, apk, sha)
        } catch (e: Exception) {
            Check.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    /** Returns null when the installer was started, or a short error text. [onProgress] gets 0..100, [onVerifying] is called before the checks. */
    override suspend fun downloadAndInstall(a: Check.Available, onProgress: (Int) -> Unit, onVerifying: () -> Unit): String? = withContext(Dispatchers.IO) {
        try {
            val expected = UpdateMath.parseSha(httpText(a.shaUrl)) ?: return@withContext "bad checksum file"
            val file = File(ctx.cacheDir, UpdateMath.APK_NAME)
            val actual = download(a.apkUrl, file, onProgress)
            onVerifying()
            if (!UpdateMath.shaMatches(expected, actual)) { file.delete(); return@withContext "checksum mismatch" }
            verifyPackage(file)?.let { file.delete(); return@withContext it }
            install(file)
            null
        } catch (e: Exception) {
            e.message ?: e.javaClass.simpleName
        }
    }

    private fun httpText(url: String): String {
        val c = open(url)
        try { return c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
    }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 30_000; instanceFollowRedirects = true
            setRequestProperty("User-Agent", "OS-Music/${BuildConfig.VERSION_NAME}")
            if (responseCode !in 200..299) { val code = responseCode; disconnect(); throw IllegalStateException("HTTP $code") }
        }

    private fun download(url: String, dest: File, onProgress: (Int) -> Unit): String {
        val c = open(url)
        val md = MessageDigest.getInstance("SHA-256")
        try {
            val total = c.contentLengthLong
            var done = 0L
            c.inputStream.use { input -> dest.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n); md.update(buf, 0, n); done += n
                    if (total > 0) onProgress((done * 100 / total).toInt())
                }
            } }
        } finally { c.disconnect() }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** Same package, higher versionCode, same signing certificate; null when everything is fine. */
    @Suppress("DEPRECATION")
    private fun verifyPackage(file: File): String? {
        val pm = ctx.packageManager
        val flags = PackageManager.GET_SIGNING_CERTIFICATES
        val archive: PackageInfo = pm.getPackageArchiveInfo(file.path, flags) ?: return "not a valid app file"
        if (archive.packageName != ctx.packageName) return "wrong app"
        val installed = pm.getPackageInfo(ctx.packageName, flags)
        if (archive.longVersionCode <= installed.longVersionCode) return "not newer"
        val a = archive.signingInfo?.apkContentsSigners?.map { it.toByteArray().contentHashCode() }?.toSet()
        val b = installed.signingInfo?.apkContentsSigners?.map { it.toByteArray().contentHashCode() }?.toSet()
        if (a.isNullOrEmpty() || a != b) return "different signature"
        return null
    }

    private fun install(file: File) {
        val installer = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(ctx.packageName) }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite(UpdateMath.APK_NAME, 0, file.length()).use { out ->
                file.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            val pi = PendingIntent.getBroadcast(ctx, id, Intent(ctx, InstallReceiver::class.java).setPackage(ctx.packageName), PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            session.commit(pi.intentSender)
        }
    }

    override fun canInstall(): Boolean = ctx.packageManager.canRequestPackageInstalls()
}
