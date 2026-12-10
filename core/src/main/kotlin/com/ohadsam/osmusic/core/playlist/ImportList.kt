package com.ohadsam.osmusic.core.playlist

import com.ohadsam.osmusic.core.library.Norm
import com.ohadsam.osmusic.core.smart.SmartRank
import com.ohadsam.osmusic.core.youtube.Track

/** One wanted song from an outside list. [artist] may be empty (plain text lines keep everything in [title]). */
data class ImportSong(val title: String, val artist: String = "") {
    val query: String get() = "$artist $title".trim()
}

data class ImportedList(val name: String, val songs: List<ImportSong>)

/** The best YouTube result for a wanted song; [sure] = the title (and artist) words really appear in it. */
data class ImportMatch(val track: Track, val sure: Boolean)

/**
 * Reads a playlist exported from Spotify (the "Download your data" JSON, an Exportify CSV) or plain text (one song per line)
 * and picks the best YouTube result for each song. Pure: no network, no Android.
 */
object ImportList {
    const val MAX_SONGS = 300

    fun parse(text: String, fileName: String = ""): List<ImportedList> {
        val t = text.removePrefix("﻿").trim()
        val base = fileName.substringBeforeLast('.').trim()
        val lists = when {
            t.startsWith("{") || t.startsWith("[") -> json(t, base)
            else -> listOfNotNull(csv(t, base) ?: lines(t, base))
        }
        return lists.map { it.copy(songs = it.songs.distinct().take(MAX_SONGS)) }.filter { it.songs.isNotEmpty() }
    }

    // ---- JSON (Spotify data export: {"playlists":[{"name":..,"items":[{"track":{"trackName","artistName"}}]}]}) ----
    private fun json(t: String, base: String): List<ImportedList> {
        val root = runCatching { MiniJson(t).value() }.getOrNull() ?: return emptyList()
        val out = ArrayList<ImportedList>()
        fun walk(v: Any?, name: String) {
            when (v) {
                is List<*> -> v.forEach { walk(it, name) }
                is Map<*, *> -> {
                    val items = v["items"] ?: v["tracks"]
                    val here = (v["name"] as? String)?.takeIf { it.isNotBlank() } ?: name
                    val songs = ArrayList<ImportSong>()
                    fun grab(x: Any?) {
                        val m = x as? Map<*, *> ?: return
                        val tr = (m["track"] as? Map<*, *>) ?: m
                        val title = (tr["trackName"] ?: tr["name"]) as? String ?: return
                        val artist = (tr["artistName"] as? String) ?: ((tr["artists"] as? List<*>)?.firstNotNullOfOrNull { ((it as? Map<*, *>)?.get("name")) as? String }).orEmpty()
                        if (title.isNotBlank()) songs += ImportSong(title.trim(), artist.trim())
                    }
                    if (items is List<*>) { items.forEach { grab(it) } ; if (songs.isNotEmpty()) out += ImportedList(here.ifBlank { base }, songs) }
                    else if (v["playlists"] != null) walk(v["playlists"], here)
                }
            }
        }
        walk(root, base)
        return out
    }

    // ---- CSV (Exportify: "Track Name","Artist Name(s)",...) ----
    private fun csv(t: String, base: String): ImportedList? {
        val rows = csvRows(t)
        val head = rows.firstOrNull()?.map { Norm.text(it) } ?: return null
        val ti = head.indexOfFirst { it == "track name" || it == "title" || it == "song" || it == "name" }
        if (ti < 0 || head.size < 2) return null
        val ai = head.indexOfFirst { it.startsWith("artist") }
        val songs = rows.drop(1).mapNotNull { r ->
            val title = r.getOrNull(ti)?.trim().orEmpty(); if (title.isEmpty()) return@mapNotNull null
            val artist = if (ai >= 0) r.getOrNull(ai)?.split(';', ',')?.firstOrNull()?.trim().orEmpty() else ""
            ImportSong(title, artist)
        }
        return if (songs.isEmpty()) null else ImportedList(base, songs)
    }

    internal fun csvRows(t: String): List<List<String>> {
        val rows = ArrayList<List<String>>(); var row = ArrayList<String>(); val cell = StringBuilder(); var quoted = false; var i = 0
        fun endCell() { row.add(cell.toString()); cell.setLength(0) }
        fun endRow() { endCell(); if (row.any { it.isNotEmpty() }) rows.add(row); row = ArrayList() }
        while (i < t.length) {
            val c = t[i]
            when {
                quoted -> if (c == '"') { if (t.getOrNull(i + 1) == '"') { cell.append('"'); i++ } else quoted = false } else cell.append(c)
                c == '"' -> quoted = true
                c == ',' -> endCell()
                c == '\n' -> endRow()
                c == '\r' -> {}
                else -> cell.append(c)
            }
            i++
        }
        endRow()
        return rows
    }

    // ---- plain text: one song per line, "1. Artist - Title" or just "Title" ----
    private fun lines(t: String, base: String): ImportedList {
        val songs = t.lines().map { it.trim().replace(Regex("^(\\d{1,3}[.)]|[-*•])\\s+"), "").trim() }
            .filter { it.length >= 2 && !it.startsWith("http", ignoreCase = true) }
            .map { ImportSong(it) }
        return ImportedList(base, songs)
    }

    // ---- matching ----
    private val BAD = Regex("""\b(cover|karaoke|instrumental|remix|slowed|reverb|nightcore|8d|sped up|reaction|tutorial|lesson)\b|קאבר|קריוקי""", RegexOption.IGNORE_CASE)

    private fun words(s: String) = Norm.text(s.replace(Regex("[(\\[].*?[)\\]]"), " ").replace(Regex("[^\\p{L}\\p{N} ]"), " ")).split(' ').filter { it.length > 1 }.toSet()

    /** Best of [results] for [song]; null when there is nothing song-like at all. */
    fun pick(song: ImportSong, results: List<Track>): ImportMatch? {
        val songs = results.filter { SmartRank.isSong(it) }.ifEmpty { return null }
        val tw = words(song.title); val aw = words(song.artist)
        fun cover(w: Set<String>, hay: Set<String>) = if (w.isEmpty()) 1.0 else w.count { it in hay }.toDouble() / w.size
        data class S(val t: Track, val title: Double, val artist: Double, val score: Double)
        val scored = songs.mapIndexed { i, t ->
            val hay = words(t.title + " " + t.artist)
            val tc = cover(tw, hay); val ac = cover(aw, hay)
            val wantsBad = BAD.containsMatchIn(song.query)
            val score = tc * 2 + ac + (if (!wantsBad && BAD.containsMatchIn(t.title)) -1.0 else 0.0) - i * 0.03
            S(t, tc, ac, score)
        }
        val best = scored.maxByOrNull { it.score }!!
        return ImportMatch(best.t, best.title >= 0.75 && best.artist >= 0.5)
    }
}

/** Just enough JSON to read the export: objects, arrays, strings, numbers, true/false/null. */
internal class MiniJson(private val s: String) {
    private var i = 0
    fun value(): Any? { ws(); return when (val c = s[i]) {
        '{' -> obj(); '[' -> arr(); '"' -> str()
        else -> { val st = i; while (i < s.length && s[i] !in ",}] \n\r\t") i++; val w = s.substring(st, i); if (c == 't') true else if (c == 'f') false else if (c == 'n') null else w.toDoubleOrNull() ?: error("bad json") }
    } }
    private fun ws() { while (i < s.length && s[i].isWhitespace()) i++ }
    private fun obj(): Map<String, Any?> { val m = LinkedHashMap<String, Any?>(); i++; ws(); if (s[i] == '}') { i++; return m }
        while (true) { ws(); val k = str(); ws(); check(s[i++] == ':'); m[k] = value(); ws(); when (s[i++]) { ',' -> {}; '}' -> return m; else -> error("bad json") } } }
    private fun arr(): List<Any?> { val l = ArrayList<Any?>(); i++; ws(); if (s[i] == ']') { i++; return l }
        while (true) { l.add(value()); ws(); when (s[i++]) { ',' -> {}; ']' -> return l; else -> error("bad json") } } }
    private fun str(): String { check(s[i++] == '"'); val b = StringBuilder()
        while (true) { val c = s[i++]; when (c) { '"' -> return b.toString()
            '\\' -> when (val e = s[i++]) { 'n' -> b.append('\n'); 't' -> b.append('\t'); 'r' -> {}; 'b' -> {}; 'f' -> {}; 'u' -> { b.append(s.substring(i, i + 4).toInt(16).toChar()); i += 4 }; else -> b.append(e) }
            else -> b.append(c) } } }
}
