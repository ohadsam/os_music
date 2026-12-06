package com.ohadsam.osmusic.core.backup

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Rules of the weekly automatic backup to a folder the person chose: when it is due, what the file is called and which old copies to drop. Pure. */
object AutoBackup {
    const val INTERVAL_DAYS = 7
    const val KEEP = 4
    const val PREFIX = "os-music-auto-backup-"
    private const val HOUR = 3_600_000L

    /** A backup is due when none was ever made, or a week (less an hour of slack, so the weekly job never just misses) has passed. */
    fun due(lastMs: Long, nowMs: Long): Boolean = lastMs <= 0 || nowMs - lastMs >= INTERVAL_DAYS * 24 * HOUR - HOUR

    /** `os-music-auto-backup-2026-12-06.txt`: sorts by date as plain text. */
    fun fileName(nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): String = PREFIX + DateTimeFormatter.ISO_LOCAL_DATE.format(Instant.ofEpochMilli(nowMs).atZone(zone)) + ".txt"

    /** Of the names found in the folder, the automatic backups beyond the newest [keep] (the person's own files are never listed here). */
    fun toDelete(names: Collection<String>, keep: Int = KEEP): List<String> =
        names.filter { it.startsWith(PREFIX) && it.endsWith(".txt") }.sortedDescending().drop(keep)
}
