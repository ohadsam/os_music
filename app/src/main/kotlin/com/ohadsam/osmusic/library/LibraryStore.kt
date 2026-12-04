package com.ohadsam.osmusic.library

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.LibraryCodec
import com.ohadsam.osmusic.log.AppLog
import androidx.glance.appwidget.updateAll
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

/** The library as Compose state + a file in private storage. Every change goes through [update] (pure `Library` functions in :core); saving is atomic and off the main thread. */
class LibraryStore(context: Context) {
    private val app = context.applicationContext
    private val file = File(context.applicationContext.filesDir, "library.txt")
    private val io = Executors.newSingleThreadExecutor()

    var lib by mutableStateOf(Library())
        private set

    init {
        lib = LibraryCodec.decode(runCatching { file.takeIf { it.exists() }?.readText() }.getOrNull())
        AppLog.i("library", "loaded ${lib.songs.size} songs, ${lib.folders.size} folders")
    }

    fun update(change: (Library) -> Library) {
        val next = change(lib)
        if (next == lib) return
        lib = next
        val text = LibraryCodec.encode(next)
        io.execute {
            try { val tmp = File(file.path + ".tmp"); tmp.writeText(text); if (!tmp.renameTo(file)) { file.writeText(text); tmp.delete() } }
            catch (e: Exception) { AppLog.e("library", "save failed: ${e.message}") }
            runCatching { kotlinx.coroutines.runBlocking { com.ohadsam.osmusic.widget.LibraryWidget().updateAll(app) } }
        }
    }

    fun newFolderId(): String = UUID.randomUUID().toString().take(8)
}
