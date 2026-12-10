package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.playlist.ImportList
import com.ohadsam.osmusic.core.playlist.ImportSong
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImportListTest {
    private fun t(id: String, title: String, artist: String = "", sec: Long = 200) = Track(id, title, artist, sec)

    @Test fun spotifyJson() {
        val j = """{"playlists":[{"name":"Road","items":[{"track":{"trackName":"Yesterday","artistName":"The Beatles","albumName":"Help"}},{"track":{"trackName":"שיר \"א\"","artistName":"עומר אדם"}}]},{"name":"Empty","items":[]}]}"""
        val l = ImportList.parse(j)
        assertEquals(1, l.size)
        assertEquals("Road", l[0].name)
        assertEquals(listOf(ImportSong("Yesterday", "The Beatles"), ImportSong("שיר \"א\"", "עומר אדם")), l[0].songs)
    }

    @Test fun exportifyCsv() {
        val c = "﻿\"Track URI\",\"Track Name\",\"Artist Name(s)\"\n\"spotify:track:1\",\"Hello, World\",\"Adele;Other\"\n\"spotify:track:2\",\"Two\",\"B\"\n"
        val l = ImportList.parse(c, "My list.csv")
        assertEquals("My list", l[0].name)
        assertEquals(listOf(ImportSong("Hello, World", "Adele"), ImportSong("Two", "B")), l[0].songs)
    }

    @Test fun plainLines() {
        val l = ImportList.parse("1. Queen - Bohemian Rhapsody\n\n- Imagine\nhttps://open.spotify.com/x\n2) שלום", "x.txt")
        assertEquals(listOf("Queen - Bohemian Rhapsody", "Imagine", "שלום"), l[0].songs.map { it.title })
    }

    @Test fun emptyAndLimit() {
        assertTrue(ImportList.parse("").isEmpty())
        assertTrue(ImportList.parse("{bad").isEmpty())
        val many = (1..400).joinToString("\n") { "Song number $it" }
        assertEquals(ImportList.MAX_SONGS, ImportList.parse(many)[0].songs.size)
    }

    @Test fun picksTheRealSongNotACover() {
        val s = ImportSong("Yesterday", "The Beatles")
        val m = ImportList.pick(s, listOf(t("a", "Yesterday (karaoke version)", "Sing"), t("b", "The Beatles - Yesterday (Remastered 2009)", "The Beatles")))
        assertEquals("b", m!!.track.id); assertTrue(m.sure)
    }

    @Test fun unsureWhenNothingLooksRight() {
        val m = ImportList.pick(ImportSong("Zzzz", "Qqqq"), listOf(t("a", "Something else", "Other")))
        assertNotNull(m); assertFalse(m.sure)
        assertNull(ImportList.pick(ImportSong("x", "y"), emptyList()))
        assertNull(ImportList.pick(ImportSong("x", "y"), listOf(t("l", "x 1 hour mix", sec = 4000))))
    }

    @Test fun hebrewMatch() {
        val m = ImportList.pick(ImportSong("אין לי אלוהים אחרים", "אריק איינשטיין"), listOf(t("h", "אריק איינשטיין - אין לי אלוהים אחרים", "ערוץ")))
        assertTrue(m!!.sure)
    }
}
