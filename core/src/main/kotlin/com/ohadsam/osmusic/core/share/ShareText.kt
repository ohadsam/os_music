package com.ohadsam.osmusic.core.share

/** Pure builders for the texts the person shares (the app itself now, songs in a later phase). No Android types. */
object ShareText {
    const val STORE_URL = "https://ohadsam.github.io/os_app_store/#/app/os-music"

    private fun clean(s: String) = s.filter { !it.isISOControl() || it == '\n' }.trim()

    /** WhatsApp/e-mail text inviting someone to the app page in the store. */
    fun appInvite(lang: String, link: String = STORE_URL): String =
        if (lang == "he") "SoundLikeIt - אפליקציית המוזיקה שלי: רדיו ושירים. להורדה: $link"
        else "SoundLikeIt - my music app: radio and songs. Get it here: $link"

    /** Song link in the format the person picked: 0 = link only, 1 = "title - link", 2 = title + tags + link. */
    fun song(format: Int, title: String, link: String, tags: List<String> = emptyList()): String {
        val t = clean(title)
        return when {
            link.isBlank() -> t            // phone files have no link: share the name only
            format <= 0 || t.isEmpty() -> link
            format == 1 || tags.isEmpty() -> "$t - $link"
            else -> "$t (${tags.joinToString(", ") { clean(it) }}) - $link"
        }
    }
}
