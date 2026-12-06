package com.ohadsam.osmusic.core.playback

/** What a spoken phrase means while music plays: a transport command (Hebrew or English) or, failing that, a request to play/search it. Pure. */
object VoiceCommand {
    enum class Kind { NEXT, PREVIOUS, PAUSE, RESUME, MORE_LIKE_THIS }

    private val words: Map<Kind, Set<String>> = mapOf(
        Kind.NEXT to setOf("next", "skip", "next song", "skip song", "הבא", "השיר הבא", "דלג", "דלג על השיר", "תדלג"),
        Kind.PREVIOUS to setOf("previous", "back", "previous song", "go back", "הקודם", "השיר הקודם", "חזור", "אחורה"),
        Kind.PAUSE to setOf("pause", "stop", "stop music", "עצור", "השהה", "הפסק", "תפסיק", "די"),
        Kind.RESUME to setOf("play", "resume", "continue", "נגן", "המשך", "תמשיך"),
        Kind.MORE_LIKE_THIS to setOf("more like this", "similar", "play similar", "more", "עוד כמו זה", "עוד כזה", "שירים דומים"),
    )

    /** The command for the whole phrase, or null when it is something to look for. Case and extra spaces do not matter. */
    fun parse(phrase: String): Kind? {
        val p = phrase.trim().lowercase().replace(Regex("\\s+"), " ").trimEnd('.', '!', '?')
        return words.entries.firstOrNull { p in it.value }?.key
    }
}
