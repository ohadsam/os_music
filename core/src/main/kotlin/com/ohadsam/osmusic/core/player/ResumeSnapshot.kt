package com.ohadsam.osmusic.core.player

/** "Remember where I was": what to offer on the next start. Encoded as one tolerant text line (no JSON library in :core). */
data class ResumeSnapshot(val source: String, val id: String, val positionMs: Long = 0, val speed: Float = 1f, val savedAtMs: Long = 0) {
    fun encode(): String = listOf("v1", esc(source), esc(id), positionMs.toString(), speed.toString(), savedAtMs.toString()).joinToString("|")

    /** Offer it only when it names something and is not older than [maxAgeDays]; the clock going backwards still offers it. */
    fun shouldOffer(nowMs: Long, maxAgeDays: Int = 30): Boolean =
        id.isNotEmpty() && source in SOURCES && (nowMs < savedAtMs || nowMs - savedAtMs <= maxAgeDays * 86_400_000L)

    companion object {
        val SOURCES = setOf("radio", "youtube", "library")
        private fun esc(s: String) = s.replace("%", "%25").replace("|", "%7C")
        private fun unesc(s: String) = s.replace("%7C", "|").replace("%25", "%")

        fun decode(text: String?): ResumeSnapshot? {
            val p = text?.split("|") ?: return null
            if (p.size != 6 || p[0] != "v1") return null
            val pos = p[3].toLongOrNull()?.coerceIn(0, 86_400_000L * 7) ?: return null
            val speed = p[4].toFloatOrNull()?.coerceIn(0.25f, 4f) ?: return null
            val saved = p[5].toLongOrNull() ?: return null
            val source = unesc(p[1]); val id = unesc(p[2]).take(200)
            return if (source in SOURCES) ResumeSnapshot(source, id, pos, speed, saved) else null
        }
    }
}
