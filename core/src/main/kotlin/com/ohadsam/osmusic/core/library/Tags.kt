package com.ohadsam.osmusic.core.library

/** A tag the person sees. Built-in ones (builtin = true) also carry keywords in [Taxonomy]; custom ones are matched by their own names. */
data class TagDef(val id: String, val he: String, val en: String, val hidden: Boolean = false, val builtin: Boolean = false) {
    fun name(lang: String) = if (lang == "he") he else en
}

private class Rule(val id: String, val he: String, val en: String, val group: String, val strong: String, val weak: String = "")

/** The built-in bilingual taxonomy and its keywords. Comma-separated; a keyword with spaces is a phrase. Strong = one hit is enough, weak = two are needed. */
object Taxonomy {
    private val RULES = listOf(
        Rule("birthday", "יום הולדת", "Birthday", "events", "יום הולדת,יומולדת,happy birthday,birthday,מזל טוב,לחיים", "עוגה,נרות,cake"),
        Rule("wedding", "חתונה", "Wedding", "events", "חתונה,חתונות,wedding,כלה,חתן,חופה,first dance,ריקוד ראשון", "אהבה"),
        Rule("barmitzvah", "בר/בת מצווה", "Bar/Bat Mitzvah", "events", "בר מצווה,בת מצווה,בר מצוה,בת מצוה,bar mitzvah,bat mitzvah"),
        Rule("party", "מסיבה", "Party", "events", "מסיבה,מסיבת,party,club,דיגיי,dj,remix,ריקוד", "dance,רחבה"),
        Rule("brit", "ברית", "Brit", "events", "ברית,בריתה,ברית מילה,בן זכר", "תינוק,newborn"),
        Rule("roshhashana", "ראש השנה", "Rosh Hashana", "holidays", "ראש השנה,שנה טובה,תפוח ודבש,shana tova,rosh hashana,rosh hashanah,תשרי", "שופר,shofar,דבש"),
        Rule("sukkot", "סוכות", "Sukkot", "holidays", "סוכות,סוכה,אתרוג,לולב,sukkot,sukkah,hag sameach sukkot", "ארבעת המינים"),
        Rule("hanukkah", "חנוכה", "Hanukkah", "holidays", "חנוכה,חנוכיה,סביבון,סופגניה,hanukkah,chanukah,hanuka,maoz tzur,מעוז צור,נרות חנוכה"),
        Rule("purim", "פורים", "Purim", "holidays", "פורים,purim,המן,אסתר,מגילה,משלוח מנות,תחפושת,ושושנת יעקב", "mask,מסכה"),
        Rule("pesach", "פסח", "Pesach", "holidays", "פסח,פסחא,הגדה,מצה,מצות,סדר פסח,passover,pesach,ma nishtana,מה נשתנה,אחד מי יודע,חד גדיא,דיינו,dayenu"),
        Rule("shavuot", "שבועות", "Shavuot", "holidays", "שבועות,shavuot,ביכורים,עשרת הדיברות", "חיטה,wheat"),
        Rule("independence", "יום העצמאות", "Independence Day", "holidays", "יום העצמאות,עצמאות,independence day,yom haatzmaut,הללו,התקווה,hatikva,ירושלים של זהב,jerusalem of gold,שיר לשלום", "ישראל,israel,דגל"),
        Rule("memorial", "יום הזיכרון", "Memorial Day", "holidays", "יום הזיכרון,יזכור,זיכרון,memorial day,yom hazikaron,אזכרה,הרי גולן,פרחים בקנה,אנו נושאים עינינו", "חללים,נופלים,fallen"),
        Rule("lagbaomer", "ל\"ג בעומר", "Lag BaOmer", "holidays", "לג בעומר,ל\"ג בעומר,lag baomer,lag b'omer,מדורה,bonfire,בר יוחאי"),
        Rule("tubishvat", "ט\"ו בשבט", "Tu BiShvat", "holidays", "טו בשבט,ט\"ו בשבט,tu bishvat,tu b'shvat,ראש השנה לאילנות,נטיעה", "עץ,tree,שקדיה,almond"),
        Rule("kids", "ילדים", "Kids", "audience", "ילדים,לילדים,ילדי,שירי ילדים,kids,children,nursery,כיתה,גן ילדים,שירי גן,הופ הופ", "קטנים,לגן,gan"),
        Rule("family", "משפחה", "Family", "audience", "משפחה,אבא,אמא,סבא,סבתא,family,mother,father,mom,dad,grandma,grandpa", "בית"),
        Rule("calm", "רגוע", "Calm", "mood", "רגוע,רגועה,שקט,calm,relax,relaxing,chill,acoustic,אקוסטי,piano,פסנתר,meditation,מדיטציה,ambient", "slow,איטי,שלווה"),
        Rule("dance", "ריקודים", "Dance", "mood", "ריקודים,לרקוד,dance,dancing,rikudim,ריקודי עם,הורה,hora,edm,dance floor,רחבת ריקודים", "beat,קצב,remix"),
        Rule("happy", "שמח", "Happy", "mood", "שמח,שמחה,שמחים,happy,joy,joyful,celebration,חגיגה,סמח", "fun,כיף,כיפי"),
        Rule("sad", "נוגה", "Sad", "mood", "נוגה,עצוב,עצובה,sad,tears,דמעות,געגוע,געגועים,miss you,heartbreak,לב שבור", "cry,בכי,lonely,בודד"),
        Rule("lullaby", "שיר ערש", "Lullaby", "mood", "ערש,שיר ערש,lullaby,לילה טוב,שינה,sleep,goodnight,good night,נים נים", "תינוק,baby,ירח,moon"),
        Rule("israeli", "ישראלי", "Israeli", "style", "ישראלי,israeli,שיר ישראלי,שירי ארץ ישראל,israeli classic,שירי מולדת,הפרויקט של רביבו", "ישראל,israel"),
        Rule("mizrahi", "מזרחי", "Mizrahi", "style", "מזרחי,mizrahi,mizrachi,ים תיכוני,mediterranean,עוד,oud,זמר מזרחי,מוזיקה מזרחית", "ערבית,arabic,דרבוקה"),
        Rule("hasidic", "חסידי", "Hasidic", "style", "חסידי,חסידות,hasidic,chassidic,chasidic,ניגון,niggun,מרגלית,רבי נחמן,ברסלב,breslov,ליובאוויטש,chabad,חבד", "רבי,אדמו\"ר"),
        Rule("classical", "קלאסי", "Classical", "style", "קלאסי,classical,orchestra,תזמורת,symphony,סימפוניה,concerto,קונצרט,פילהרמונית,philharmonic,beethoven,mozart,bach,בטהובן,מוצרט,באך,vivaldi,ויוואלדי", "כינור,violin,cello"),
        Rule("rock", "רוק", "Rock", "style", "רוק,rock,metal,מטאל,punk,פאנק,grunge,hard rock,אלטרנטיבי,alternative", "גיטרה חשמלית,electric guitar"),
        Rule("pop", "פופ", "Pop", "style", "פופ,pop,top hits,להיטים,היט,hit,chart,מצעד", "hits"),
        Rule("hiphop", "היפ הופ", "Hip hop", "style", "היפ הופ,היפהופ,hip hop,hiphop,rap,ראפ,trap,טראפ,פריסטייל,freestyle"),
        Rule("live", "הופעה חיה", "Live show", "type", "הופעה חיה,הופעה,בהופעה,live,live at,live in,live performance,concert,קונצרט,לייב,אנפלאגד,unplugged", "במה,stage"),
        Rule("instrumental", "אינסטרומנטלי", "Instrumental", "type", "אינסטרומנטלי,instrumental,ללא מילים,בלי מילים,בלי שירה,background music,מוזיקת רקע,בס\"ד"),
        Rule("karaoke", "קריוקי", "Karaoke", "type", "קריוקי,karaoke,sing along,שירה בציבור,שירה משותפת,מילים לשירה,playback,פלייבק"),
        Rule("hebrew", "עברית", "Hebrew", "language", ""),
        Rule("english", "אנגלית", "English", "language", ""),
    )

    val defaults: List<TagDef> = RULES.map { TagDef(it.id, it.he, it.en, builtin = true) }
    fun group(id: String): String = RULES.firstOrNull { it.id == id }?.group ?: "custom"
    internal fun strong(id: String) = RULES.firstOrNull { it.id == id }?.strong.orEmpty().split(',').filter { it.isNotBlank() }
    internal fun weak(id: String) = RULES.firstOrNull { it.id == id }?.weak.orEmpty().split(',').filter { it.isNotBlank() }
}

data class TagHit(val tagId: String, val score: Double)

/** Pure automatic tagging: bilingual keywords (Hebrew without niqqud and with the usual one-letter prefixes ה/ב/ל/ו/כ/מ/ש) against the title and artist. Runs on the device, no AI, no network. */
object AutoTagger {
    const val THRESHOLD = 0.5
    private const val STRONG = 1.0
    private const val WEAK = 0.4
    private const val PREFIXES = "הבלוכמש"

    private fun tokens(s: String) = Norm.text(s).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }

    private fun tokenHit(token: String, kw: String): Boolean {
        if (token == kw) return true
        val hebrew = kw.firstOrNull()?.let { it in 'א'..'ת' } == true
        if (hebrew) {
            // up to two prefix letters (e.g. "וליום", "בחתונה")
            for (n in 1..2) if (token.length == kw.length + n && token.endsWith(kw) && token.take(n).all { it in PREFIXES }) return true
            return false
        }
        return kw.length >= 4 && token.startsWith(kw) && token.length <= kw.length + 2 // plurals/inflections: birthdays, parties
    }

    private fun hits(tokens: List<String>, text: String, kw: String): Boolean {
        val k = Norm.text(kw)
        if (k.isEmpty()) return false
        if (' ' in k) { // phrase: its words must appear in order, next to each other
            val w = k.split(' ')
            for (i in 0..tokens.size - w.size) if (w.indices.all { j -> tokenHit(tokens[i + j], w[j]) }) return true
            return false
        }
        return tokens.any { tokenHit(it, k) }
    }

    /** Tags for a song. [defs] are the person's tags (custom ones match their own he/en names). Result sorted by score, best first. */
    fun suggest(title: String, artist: String, defs: List<TagDef>): List<TagHit> {
        val text = "$title $artist"
        val toks = tokens(text)
        val out = ArrayList<TagHit>()
        for (d in defs) {
            var score = 0.0
            when (d.id) {
                "hebrew" -> if (NameSuggester.script(title) == Script.HEBREW) score = 1.0
                "english" -> if (NameSuggester.script(title) == Script.LATIN) score = 1.0
                else -> {
                    val strong = if (d.builtin) Taxonomy.strong(d.id) else listOf(d.he, d.en)
                    if (strong.any { hits(toks, text, it) }) score += STRONG
                    if (d.builtin) score += Taxonomy.weak(d.id).count { hits(toks, text, it) } * WEAK
                }
            }
            if (score >= THRESHOLD) out += TagHit(d.id, minOf(1.0, score))
        }
        return out.sortedByDescending { it.score }
    }
}
