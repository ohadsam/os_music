package com.ohadsam.osmusic.core.log

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class Level(val letter: Char) { DEBUG('D'), INFO('I'), WARN('W'), ERROR('E') }

data class LogEntry(val timeMs: Long, val level: Level, val tag: String, val message: String)

/** Log text rules + a bounded in-memory ring (the app adds file storage around it). Pure: time and zone are passed in. */
object LogFormat {
    const val MAX_MESSAGE = 500
    private val FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")

    /** Control and bidi characters are stripped so a hostile stream title cannot forge log lines or flip the screen. */
    fun clean(s: String, max: Int = MAX_MESSAGE): String =
        s.map { if (it == '\n' || it == '\r' || it == '\t') ' ' else it }.filter { !it.isISOControl() && it !in "‪‫‬‭‮⁦⁧⁨⁩" }.joinToString("").take(max)

    fun line(e: LogEntry, zone: ZoneId = ZoneId.systemDefault()): String =
        "${FMT.format(Instant.ofEpochMilli(e.timeMs).atZone(zone))} ${e.level.letter} ${e.tag}: ${e.message}"
}

class LogBuffer(private val capacity: Int = 2000) {
    private val items = ArrayDeque<LogEntry>()

    @Synchronized fun add(e: LogEntry) { items.addLast(e.copy(tag = LogFormat.clean(e.tag, 20), message = LogFormat.clean(e.message))); while (items.size > capacity) items.removeFirst() }
    @Synchronized fun clear() = items.clear()
    @Synchronized fun size() = items.size

    /** Newest first. [minLevel] keeps that level and worse; [query] is a case-insensitive text/tag filter. */
    @Synchronized fun snapshot(minLevel: Level = Level.DEBUG, query: String = ""): List<LogEntry> {
        val q = query.trim()
        return items.filter { it.level >= minLevel && (q.isEmpty() || it.message.contains(q, true) || it.tag.contains(q, true)) }.asReversed()
    }
}
