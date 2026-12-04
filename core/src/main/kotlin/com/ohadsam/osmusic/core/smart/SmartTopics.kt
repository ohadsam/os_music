package com.ohadsam.osmusic.core.smart

enum class TopicGroup { HOLIDAY, EVENT, STYLE, MOOD, ARTIST }

/** A ready-made smart search: shown as a chip, searched with its own phrases (Hebrew and English). [he]/[en] are the chip texts. */
data class SmartTopic(val id: String, val group: TopicGroup, val he: String, val en: String, val searchHe: String, val searchEn: String) {
    fun label(hebrew: Boolean) = if (hebrew) he else en
    fun phrase(hebrew: Boolean) = if (hebrew) searchHe else searchEn
}

/** The built-in catalogue of popular smart searches (holidays, events, styles, moods, a few well-loved artists). Pure data. */
object SmartTopics {
    val all: List<SmartTopic> = listOf(
        SmartTopic("hanukkah", TopicGroup.HOLIDAY, "חנוכה", "Hanukkah", "שירי חנוכה", "Hanukkah songs"),
        SmartTopic("purim", TopicGroup.HOLIDAY, "פורים", "Purim", "שירי פורים", "Purim songs"),
        SmartTopic("pesach", TopicGroup.HOLIDAY, "פסח", "Passover", "שירי פסח", "Passover songs"),
        SmartTopic("shavuot", TopicGroup.HOLIDAY, "שבועות", "Shavuot", "שירי שבועות", "Shavuot songs"),
        SmartTopic("rosh", TopicGroup.HOLIDAY, "ראש השנה", "Rosh Hashanah", "שירי ראש השנה", "Rosh Hashanah songs"),
        SmartTopic("independence", TopicGroup.HOLIDAY, "יום העצמאות", "Independence Day", "שירי יום העצמאות", "Israel Independence Day songs"),
        SmartTopic("lagbaomer", TopicGroup.HOLIDAY, "ל״ג בעומר", "Lag BaOmer", "שירי ל״ג בעומר", "Lag BaOmer songs"),
        SmartTopic("shabbat", TopicGroup.HOLIDAY, "שבת וזמירות", "Shabbat", "זמירות שבת", "Shabbat songs"),
        SmartTopic("birthday", TopicGroup.EVENT, "יום הולדת", "Birthday", "שירי יום הולדת", "birthday songs"),
        SmartTopic("wedding", TopicGroup.EVENT, "חתונה", "Wedding", "שירי חתונה", "wedding songs"),
        SmartTopic("army", TopicGroup.EVENT, "להקות צבאיות", "Army bands", "שירי להקות צבאיות", "Israeli army band songs"),
        SmartTopic("kids", TopicGroup.EVENT, "שירי ילדים", "Kids songs", "שירי ילדים", "children songs"),
        SmartTopic("memorial", TopicGroup.EVENT, "יום הזיכרון", "Memorial Day", "שירי יום הזיכרון", "Israel Memorial Day songs"),
        SmartTopic("oldisrael", TopicGroup.STYLE, "ארץ ישראל הישנה", "Old Israeli classics", "שירי ארץ ישראל הישנה", "classic Israeli songs"),
        SmartTopic("mizrahi", TopicGroup.STYLE, "מזרחית", "Mizrahi", "שירים מזרחיים", "Mizrahi hits"),
        SmartTopic("mediterranean", TopicGroup.STYLE, "ים תיכוני", "Mediterranean", "שירים ים תיכוניים", "Israeli Mediterranean hits"),
        SmartTopic("hasidic", TopicGroup.STYLE, "חסידי", "Hasidic", "שירים חסידיים", "Hasidic songs"),
        SmartTopic("rock", TopicGroup.STYLE, "רוק ישראלי", "Israeli rock", "רוק ישראלי", "Israeli rock"),
        SmartTopic("nostalgia80", TopicGroup.STYLE, "שנות ה-80", "The 80s", "שירי שנות ה-80", "80s hits"),
        SmartTopic("nostalgia90", TopicGroup.STYLE, "שנות ה-90", "The 90s", "שירי שנות ה-90", "90s hits"),
        SmartTopic("love", TopicGroup.MOOD, "שירי אהבה", "Love songs", "שירי אהבה", "love songs"),
        SmartTopic("dance", TopicGroup.MOOD, "ריקודים ומסיבה", "Party and dance", "שירי מסיבה וריקודים", "party dance hits"),
        SmartTopic("calm", TopicGroup.MOOD, "רגוע", "Calm", "שירים רגועים", "calm relaxing songs"),
        SmartTopic("sleep", TopicGroup.MOOD, "שירי ערש", "Lullabies", "שירי ערש", "lullabies"),
        SmartTopic("run", TopicGroup.MOOD, "ספורט וריצה", "Workout", "שירים לספורט", "workout songs"),
        SmartTopic("drive", TopicGroup.MOOD, "נסיעה", "Road trip", "שירים לנסיעה", "road trip songs"),
        SmartTopic("a_arik", TopicGroup.ARTIST, "אריק איינשטיין", "Arik Einstein", "אריק איינשטיין", "Arik Einstein"),
        SmartTopic("a_naomi", TopicGroup.ARTIST, "נעמי שמר", "Naomi Shemer", "נעמי שמר", "Naomi Shemer"),
        SmartTopic("a_shlomo", TopicGroup.ARTIST, "שלמה ארצי", "Shlomo Artzi", "שלמה ארצי", "Shlomo Artzi"),
        SmartTopic("a_queen", TopicGroup.ARTIST, "Queen", "Queen", "Queen", "Queen"),
        SmartTopic("a_beatles", TopicGroup.ARTIST, "The Beatles", "The Beatles", "The Beatles", "The Beatles"),
        SmartTopic("a_abba", TopicGroup.ARTIST, "ABBA", "ABBA", "ABBA", "ABBA"),
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
    fun inGroup(g: TopicGroup) = all.filter { it.group == g }
}
