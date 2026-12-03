package com.ohadsam.osmusic.core.update

/** Pure rules for the in-app update: compare versions, accept only our own release URLs, read the .sha256 file. No I/O here. */
object UpdateMath {
    const val APK_NAME = "os-music.apk"
    const val SHA_NAME = "os-music.apk.sha256"
    const val LATEST_API = "https://api.github.com/repos/ohadsam/os_music/releases/latest"

    private val VERSION = Regex("""(\d+)\.(\d+)\.(\d+)""")
    private val TITLE = Regex("""v(\d+\.\d+\.\d+)""")
    private val URL_SHAPE = Regex("""^https://github\.com/ohadsam/os_music/releases/download/[A-Za-z0-9._-]+/(os-music\.apk|os-music\.apk\.sha256)$""")
    private val HEX64 = Regex("""\b[0-9a-fA-F]{64}\b""")

    fun parse(v: String): Triple<Int, Int, Int>? {
        val m = VERSION.find(v) ?: return null
        return Triple(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
    }

    /** Release titles look like "v1.2.3 (build 45)". */
    fun versionFromTitle(title: String): String? = TITLE.find(title)?.groupValues?.get(1)

    fun isNewer(current: String, candidate: String): Boolean {
        val a = parse(current) ?: return false
        val b = parse(candidate) ?: return false
        return compareValuesBy(b, a, { it.first }, { it.second }, { it.third }) > 0
    }

    /** Only https downloads from this project's own releases, only the two expected file names. */
    fun validUrl(url: String): Boolean = URL_SHAPE.matches(url)

    /** The .sha256 asset holds "<64 hex>  os-music.apk"; returns the hash in lower case or null. */
    fun parseSha(text: String): String? = HEX64.find(text)?.value?.lowercase()

    fun shaMatches(expected: String?, actual: String): Boolean = expected != null && expected.equals(actual, ignoreCase = true)

    /** Whether the automatic check is due (once per `intervalHours`, clock moves backwards count as due). */
    fun checkDue(lastCheckMs: Long, nowMs: Long, intervalHours: Int = 24): Boolean =
        lastCheckMs <= 0 || nowMs < lastCheckMs || nowMs - lastCheckMs >= intervalHours * 3_600_000L
}
