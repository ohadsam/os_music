package com.ohadsam.osmusic.core.backup

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.LibraryCodec
import com.ohadsam.osmusic.core.playlist.Playlists
import com.ohadsam.osmusic.core.schedule.Schedule
import com.ohadsam.osmusic.core.schedule.ScheduleCodec
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackupTest {
    private fun data(): BackupData {
        var lib = Library().add(Track("aaaaaaaaaaa", "Song One", "A", 200), 1).add(Track("bbbbbbbbbbb", "Two", "B", 100), 2)
        lib = Playlists.create(lib, "p1", "Mix", listOf("aaaaaaaaaaa", "bbbbbbbbbbb"), 3)
        return BackupData(LibraryCodec.encode(lib), ScheduleCodec.encode(listOf(Schedule("s1", "Wake", 7, 0, 1, "radio:a"))), "yt|query\nsecond", mapOf("lang" to "en", "theme" to "light", "evil" to "x"), 1234L, "0.20.0")
    }

    @Test fun roundTripKeepsEverythingAndDropsUnknownSettings() {
        val b = BackupCodec.decode(BackupCodec.encode(data()))!!
        assertEquals(data().library, b.library); assertEquals(data().schedules, b.schedules); assertEquals("yt|query\nsecond", b.history)
        assertEquals(mapOf("lang" to "en", "theme" to "light"), b.settings); assertEquals(1234L, b.createdAt); assertEquals("0.20.0", b.appVersion)
    }

    @Test fun summaryCounts() {
        val s = BackupCodec.summary(BackupCodec.decode(BackupCodec.encode(data()))!!)
        assertEquals(2, s.songs, "songs $s"); assertEquals(1, s.playlists, "pl $s"); assertEquals(1, s.schedules, "sch $s"); assertEquals(2, s.settings, "set $s")
    }

    @Test fun notABackupIsRejected() {
        assertNull(BackupCodec.decode(null)); assertNull(BackupCodec.decode("")); assertNull(BackupCodec.decode("hello")); assertNull(BackupCodec.decode("OSMBAK|1|x|v\n"))
        assertNull(BackupCodec.decode("OSMBAK|2|1|v\n@@library|3\nabc\n"))
    }

    @Test fun truncatedOrLyingLengthIsRejected() {
        val t = BackupCodec.encode(data())
        assertNull(BackupCodec.decode(t.take(t.length / 2)))
        assertNull(BackupCodec.decode(t.replaceFirst("@@library|", "@@library|9")))
    }

    @Test fun libraryMustLookLikeOurs() = assertNull(BackupCodec.decode("OSMBAK|1|1|v\n@@library|3\nabc\n"))

    @Test fun newPhoneDropsMissingFilesAndUnusableDeviceSongs() {
        var lib = Library().add(Track("v1", "Saved", "A", 100), 1).add(Track("v2", "Streamed", "A", 100), 2)
        lib = lib.copy(songs = lib.songs.map { if (it.videoId == "v1") it.copy(file = "v1.m4a", fileBytes = 5, savedAt = 9) else it } + com.ohadsam.osmusic.core.library.SongEntry("d1", "d1", "Phone", "", 60, 3, device = true, fileUri = "content://x"))
        lib = Playlists.create(lib, "p", "P", listOf("v1", "d1"), 4)
        val out = BackupCodec.cleanForNewPhone(lib, { false }, { false })
        assertEquals(2, out.songs.size); assertNull(out.songs.first { it.videoId == "v1" }.file); assertEquals(0L, out.songs.first { it.videoId == "v1" }.fileBytes)
        assertEquals(listOf("v1"), out.playlists[0].videoIds)
        assertEquals(3, BackupCodec.cleanForNewPhone(lib, { true }, { true }).songs.size)
        assertNotNull(BackupCodec.cleanForNewPhone(lib, { true }, { true }).songs.first { it.videoId == "v1" }.file)
        assertTrue(true)
    }
}
