package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.backup.AutoBackup
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AutoBackupTest {
    private val day = 86_400_000L
    @Test fun dueWhenNeverOrAWeekPassed() {
        assertTrue(AutoBackup.due(0, 5 * day)); assertFalse(AutoBackup.due(10 * day, 16 * day)); assertTrue(AutoBackup.due(10 * day, 17 * day - 1000)); assertTrue(AutoBackup.due(10 * day, 30 * day))
    }
    @Test fun nameSortsByDate() {
        val utc = ZoneId.of("UTC")
        val a = AutoBackup.fileName(ZonedDateTime.of(2026, 12, 6, 3, 0, 0, 0, utc).toInstant().toEpochMilli(), utc)
        assertEquals("os-music-auto-backup-2026-12-06.txt", a)
    }
    @Test fun dropsOldAutomaticCopiesOnly() {
        val names = listOf("a.txt", "os-music-auto-backup-2026-11-01.txt", "os-music-auto-backup-2026-11-08.txt", "os-music-auto-backup-2026-11-15.txt", "os-music-auto-backup-2026-11-22.txt", "os-music-auto-backup-2026-11-29.txt", "os-music-backup-2020-01-01.txt")
        assertEquals(listOf("os-music-auto-backup-2026-11-08.txt", "os-music-auto-backup-2026-11-01.txt"), AutoBackup.toDelete(names, 3))
        assertTrue(AutoBackup.toDelete(names.take(2)).isEmpty())
    }
}
