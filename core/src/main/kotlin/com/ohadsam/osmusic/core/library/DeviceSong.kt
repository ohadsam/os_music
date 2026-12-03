package com.ohadsam.osmusic.core.library

import java.security.MessageDigest

/** Rules for songs that come from the phone's own files. Pure. */
object DeviceSong {
    /** Stable id for a file (the same file picked twice is the same song): "f" + 10 hex of the SHA-256 of its URI; 11 characters like a YouTube id. */
    fun idFor(uri: String): String = "f" + MessageDigest.getInstance("SHA-256").digest(uri.toByteArray()).take(5).joinToString("") { "%02x".format(it) }

    /** "01 - My_Song.mp3" -> "My Song": extension, leading track number and underscores removed. */
    fun titleFromFileName(name: String): String {
        var t = name.substringBeforeLast('.', name)
        t = t.replace('_', ' ').replace(Regex("^\\s*\\d{1,3}\\s*[-._)]\\s*"), "")
        return t.replace(Regex("\\s+"), " ").trim().ifEmpty { name.trim() }
    }

    /** Embedded tags are used when present and not just whitespace; otherwise the file name. */
    fun pickTitle(embedded: String?, fileName: String): String = NameSuggester.clean(embedded.orEmpty()).ifEmpty { titleFromFileName(fileName) }.take(120)
    fun pickArtist(embedded: String?): String = NameSuggester.cleanArtist(embedded.orEmpty()).take(60)
}
