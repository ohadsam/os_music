package com.ohadsam.osmusic.log

import android.content.Context
import com.ohadsam.osmusic.core.log.Level
import com.ohadsam.osmusic.core.log.LogBuffer
import com.ohadsam.osmusic.core.log.LogEntry
import com.ohadsam.osmusic.core.log.LogFormat
import java.io.File

/** The app's log: a bounded in-memory ring (rules in :core) mirrored to two rotating files in private storage. Never leaves the phone unless the person shares it. */
object AppLog {
    private const val MAX_FILE = 512 * 1024
    private val buffer = LogBuffer(2000)
    private var file: File? = null

    @Synchronized fun init(context: Context) {
        if (file != null) return
        val dir = File(context.applicationContext.filesDir, "logs").apply { mkdirs() }
        file = File(dir, "app.log")
        // Bring back the end of the previous session so a crash can be read after a restart.
        runCatching { File(dir, "app.log").readLines().takeLast(400).forEach { parse(it)?.let(buffer::add) } }
    }

    fun d(tag: String, msg: String) = log(Level.DEBUG, tag, msg)
    fun i(tag: String, msg: String) = log(Level.INFO, tag, msg)
    fun w(tag: String, msg: String) = log(Level.WARN, tag, msg)
    fun e(tag: String, msg: String) = log(Level.ERROR, tag, msg)

    fun snapshot(min: Level = Level.DEBUG, query: String = ""): List<LogEntry> = buffer.snapshot(min, query)
    fun clear() { buffer.clear(); synchronized(this) { file?.delete(); File(file?.parentFile, "app.log.1").delete() } }

    /** Oldest first, one line per entry: what "copy" and "share" send. */
    fun exportText(): String = buffer.snapshot().asReversed().joinToString("\n") { LogFormat.line(it) }

    private fun log(level: Level, tag: String, msg: String) {
        val e = LogEntry(System.currentTimeMillis(), level, tag, msg)
        buffer.add(e)
        append(e)
    }

    @Synchronized private fun append(e: LogEntry) {
        val f = file ?: return
        runCatching {
            if (f.length() > MAX_FILE) { val old = File(f.parentFile, "app.log.1"); old.delete(); f.renameTo(old) }
            f.appendText("${e.timeMs}\t${e.level.letter}\t${LogFormat.clean(e.tag, 20)}\t${LogFormat.clean(e.message)}\n")
        }
    }

    private fun parse(line: String): LogEntry? {
        val p = line.split('\t', limit = 4)
        if (p.size != 4) return null
        val level = Level.entries.firstOrNull { it.letter.toString() == p[1] } ?: return null
        return LogEntry(p[0].toLongOrNull() ?: return null, level, p[2], p[3])
    }
}
