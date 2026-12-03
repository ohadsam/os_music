package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.update.UpdateMath
import kotlin.test.*

class UpdateMathTest {
    @Test fun newerComparesNumbersNotText() {
        assertTrue(UpdateMath.isNewer("0.9.0", "0.10.0"))
        assertTrue(UpdateMath.isNewer("1.2.3", "1.2.4"))
        assertFalse(UpdateMath.isNewer("1.2.3", "1.2.3"))
        assertFalse(UpdateMath.isNewer("2.0.0", "1.9.9"))
    }
    @Test fun garbageIsNeverNewer() {
        assertFalse(UpdateMath.isNewer("1.0.0", "latest"))
        assertFalse(UpdateMath.isNewer("dev", "1.0.0"))
    }
    @Test fun titleVersion() {
        assertEquals("0.1.0", UpdateMath.versionFromTitle("v0.1.0 (build 7)"))
        assertNull(UpdateMath.versionFromTitle("nightly"))
    }
    @Test fun urlsOnlyFromOurReleases() {
        val ok = "https://github.com/ohadsam/os_music/releases/download/build-7/os-music.apk"
        assertTrue(UpdateMath.validUrl(ok))
        assertTrue(UpdateMath.validUrl("$ok.sha256"))
        assertFalse(UpdateMath.validUrl(ok.replace("https", "http")))
        assertFalse(UpdateMath.validUrl("https://evil.example/ohadsam/os_music/releases/download/b/os-music.apk"))
        assertFalse(UpdateMath.validUrl("https://github.com/ohadsam/other/releases/download/b/os-music.apk"))
        assertFalse(UpdateMath.validUrl("https://github.com/ohadsam/os_music/releases/download/b/evil.apk"))
        assertFalse(UpdateMath.validUrl("$ok?x=1"))
    }
    @Test fun shaParsing() {
        val h = "A".repeat(64)
        assertEquals("a".repeat(64), UpdateMath.parseSha("$h  os-music.apk\n"))
        assertNull(UpdateMath.parseSha("short"))
        assertTrue(UpdateMath.shaMatches("a".repeat(64), h))
        assertFalse(UpdateMath.shaMatches(null, h))
        assertFalse(UpdateMath.shaMatches("b".repeat(64), h))
    }
    @Test fun dueOncePerDay() {
        val day = 24 * 3_600_000L
        assertTrue(UpdateMath.checkDue(0, 1000))
        assertFalse(UpdateMath.checkDue(1000, 1000 + day - 1))
        assertTrue(UpdateMath.checkDue(1000, 1000 + day))
        assertTrue(UpdateMath.checkDue(5000, 1000)) // clock went backwards
    }
}
