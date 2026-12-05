package com.ohadsam.osmusic.core.library

/** Which illustrated cover a playlist gets from its name (Hebrew or English), or null for the plain coloured one. Pure. */
object CoverArt {
    val ids = listOf("kids", "driving", "party", "calm", "workout", "sleep", "family", "road-trip", "morning", "evening", "love", "dance", "classic", "rock", "hebrew-songs", "favorites")

    /** First match wins, so the longer or more specific words come first. */
    private val words = listOf(
        "road-trip" to listOf("טיול", "road trip", "roadtrip", "trip", "journey"),
        "kids" to listOf("ילדים", "ילד", "kids", "children", "child"),
        "driving" to listOf("נהיגה", "ברכב", "driving", "drive", "car"),
        "party" to listOf("מסיבה", "party"),
        "sleep" to listOf("שינה", "לישון", "sleep", "bedtime", "lullaby"),
        "calm" to listOf("רגוע", "שקט", "calm", "relax", "chill"),
        "workout" to listOf("אימון", "כושר", "ספורט", "ריצה", "workout", "gym", "running", "sport"),
        "family" to listOf("משפחה", "family"),
        "morning" to listOf("בוקר", "morning"),
        "evening" to listOf("ערב", "לילה", "evening", "night"),
        "love" to listOf("אהבה", "רומנטי", "love", "romantic"),
        "dance" to listOf("ריקוד", "רוקדים", "dance", "dancing"),
        "classic" to listOf("קלאסי", "classic", "orchestra"),
        "rock" to listOf("רוק", "rock"),
        "hebrew-songs" to listOf("עבריים", "עברי", "ישראלי", "hebrew", "israeli"),
        "favorites" to listOf("מועדפים", "אהובים", "favorite", "favourite", "best of"),
    )

    fun forName(name: String): String? {
        val n = name.trim().lowercase()
        if (n.isEmpty()) return null
        return words.firstOrNull { (_, ws) -> ws.any { n.contains(it) } }?.first
    }
}
