package com.ohadsam.osmusic.backup

import android.content.Context
import android.net.Uri
import com.ohadsam.osmusic.BuildConfig
import com.ohadsam.osmusic.core.backup.BackupCodec
import com.ohadsam.osmusic.core.backup.BackupData
import com.ohadsam.osmusic.core.library.LibraryCodec
import com.ohadsam.osmusic.core.schedule.ScheduleCodec
import com.ohadsam.osmusic.files.Saves
import com.ohadsam.osmusic.library.LibraryStore
import com.ohadsam.osmusic.log.AppLog
import com.ohadsam.osmusic.schedule.ScheduleStore
import java.io.File

/** Reads and writes the backup file the person chooses (the system file picker gives the address; nothing leaves the phone by itself). */
object BackupIo {
    private const val PREFS = "os_music_prefs"
    private val BOOLS = setOf("visualizer", "keep_screen_on", "save_wifi_only", "auto_update")

    fun suggestedName(now: Long = System.currentTimeMillis()) = "os-music-backup-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(now)) + ".txt"

    fun encodeAll(ctx: Context, library: LibraryStore): ByteArray = encode(ctx, library)

    private fun encode(ctx: Context, library: LibraryStore): ByteArray {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val settings = BackupCodec.SETTING_KEYS.mapNotNull { k -> sp.all[k]?.let { k to it.toString() } }.toMap()
        val data = BackupData(LibraryCodec.encode(library.lib), ScheduleCodec.encode(ScheduleStore.load(ctx)), sp.getString("search_history", "") ?: "", settings, System.currentTimeMillis(), BuildConfig.VERSION_NAME)
        return BackupCodec.encode(data).toByteArray(Charsets.UTF_8)
    }

    fun write(ctx: Context, uri: Uri, library: LibraryStore): Boolean = try {
        ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(encode(ctx, library)) }
        AppLog.i("backup", "saved ${library.lib.songs.size} songs"); true
    } catch (e: Exception) { AppLog.e("backup", "save failed: ${e.javaClass.simpleName}: ${e.message}"); false }

    /** "Move to a new phone": the same file written to the app's private cache (one file, replaced each time) so the share sheet (Bluetooth, Quick Share, WhatsApp, Drive...) can send it. Null if it failed. */
    fun exportForSharing(ctx: Context, library: LibraryStore): File? = try {
        val dir = File(ctx.cacheDir, "migrate").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        File(dir, suggestedName()).also { it.writeBytes(encode(ctx, library)); AppLog.i("backup", "prepared ${library.lib.songs.size} songs for a new phone") }
    } catch (e: Exception) { AppLog.e("backup", "migrate export failed: ${e.javaClass.simpleName}: ${e.message}"); null }

    /** The parsed backup, or null when the file is not one of ours (or unreadable). */
    fun read(ctx: Context, uri: Uri): BackupData? = try {
        val bytes = ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
        BackupCodec.decode(String(bytes, Charsets.UTF_8))
    } catch (e: Exception) { AppLog.e("backup", "read failed: ${e.javaClass.simpleName}: ${e.message}"); null }

    /** Replaces the library, schedules, history and settings with the backup's. The current library is first copied aside (`library.before-restore.txt`). Returns false if something failed. */
    fun apply(ctx: Context, data: BackupData, library: LibraryStore): Boolean = try {
        runCatching { File(ctx.filesDir, "library.txt").takeIf { it.exists() }?.copyTo(File(ctx.filesDir, "library.before-restore.txt"), overwrite = true) }
        val granted = ctx.contentResolver.persistedUriPermissions.map { it.uri.toString() }.toSet()
        val lib = BackupCodec.cleanForNewPhone(LibraryCodec.decode(data.library), { name -> File(Saves.dir(ctx), name).exists() }, { uri -> uri in granted })
        library.update { lib }
        val old = ScheduleStore.load(ctx).map { it.id }
        ScheduleStore.save(ctx, ScheduleCodec.decode(data.schedules), removed = old)
        val e = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("search_history", data.history)
        data.settings.forEach { (k, v) ->
            when {
                k in BOOLS -> e.putBoolean(k, v == "true")
                k == "lang" -> e.putString(k, if (v == "en") "en" else "he")
                k == "theme" -> e.putString(k, if (v == "light" || v == "system") v else "dark")
                k == "dancer" -> e.putString(k, if (v == "off" || v in com.ohadsam.osmusic.core.dance.Dancers.ids) v else "auto")
            }
        }
        e.apply()
        AppLog.i("backup", "restored ${lib.songs.size} songs"); true
    } catch (e: Exception) { AppLog.e("backup", "restore failed: ${e.javaClass.simpleName}: ${e.message}"); false }
}
