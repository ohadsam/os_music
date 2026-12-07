package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.playlist.PlaylistShare
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaylistShareTest {
    private val a = "aaaaaaaaaaa"; private val b = "bbbbbbbbbbb"
    private fun t(id: String, title: String, artist: String = "Art", sec: Long = 120) = Track(id, title, artist, sec)

    @Test fun roundTrip() {
        val txt = PlaylistShare.encode("Friday", listOf(t(a, "Song one"), t(b, "Song two", "Other", 61)))
        val d = PlaylistShare.decode(txt)!!
        assertEquals("Friday", d.name); assertEquals(listOf(a, b), d.tracks.map { it.id }); assertEquals("Other", d.tracks[1].artist); assertEquals(61L, d.tracks[1].durationSec)
    }

    @Test fun worksInsideAMessageWithWordsAround() {
        val d = PlaylistShare.decode("Hi! try this:\n" + PlaylistShare.encode("Mix", listOf(t(a, "x"))) + "\n\nenjoy")
        assertEquals(listOf(a), d!!.tracks.map { it.id })
    }

    @Test fun pipesAndControlCharactersCannotBreakTheFormat() {
        val d = PlaylistShare.decode(PlaylistShare.encode("na|me‮", listOf(t(a, "ti|tle\nx"))))!!
        assertEquals("na/me", d.name); assertEquals(1, d.tracks.size)
    }

    @Test fun badIdsDuplicatesAndOtherTextAreIgnored() {
        assertNull(PlaylistShare.decode("just a normal message"))
        assertNull(PlaylistShare.decode("OSMLIST|1|Empty\nnot|valid|id|x"))
        val d = PlaylistShare.decode("OSMLIST|1|L\n$a|10|A|x\n$a|10|A again|x\nshort|1|bad|x\n$b|10|B|y")!!
        assertEquals(listOf(a, b), d.tracks.map { it.id })
    }

    @Test fun deviceSongsAreNotShared() {
        val txt = PlaylistShare.encode("L", listOf(Track("file1", "phone", "", 1, device = true), t(a, "yt")))
        assertEquals(listOf(a), PlaylistShare.decode(txt)!!.tracks.map { it.id })
    }

    @Test fun sizeIsCapped() {
        val many = (0 until 400).map { t("a%010d".format(it), "s$it") }
        assertTrue(PlaylistShare.decode(PlaylistShare.encode("Big", many))!!.tracks.size <= PlaylistShare.MAX_SONGS)
        assertNotNull(PlaylistShare.decode(PlaylistShare.encode("Big", many)))
    }

    @Test fun fileNameIsSafe() {
        assertEquals("My-list.osmlist", PlaylistShare.fileName("My list"))
        assertEquals("songs.osmlist", PlaylistShare.fileName("../../*?"))
        assertEquals("שירי-חנוכה.osmlist", PlaylistShare.fileName("שירי חנוכה!"))
    }
}
