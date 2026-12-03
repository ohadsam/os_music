package com.ohadsam.osmusic.core.search

import com.ohadsam.osmusic.core.library.Norm

data class SearchEntry(val query: String, val lastMs: Long, val count: Int, val scope: String)

/** What the person searched, for quick repeat. Immutable; kept as one text value in the preferences. */
data class SearchHistory(val entries: List<SearchEntry> = emptyList()) {
    fun record(q: String, now: Long, scope: String, max: Int = 60): SearchHistory {
        val query = q.trim().replace(Regex("\\s+"), " ").take(80)
        if (query.length < 2) return this
        val old = entries.firstOrNull { it.scope == scope && Norm.text(it.query) == Norm.text(query) }
        val e = SearchEntry(query, now, (old?.count ?: 0) + 1, scope)
        return SearchHistory((listOf(e) + entries.filter { it !== old }).take(max))
    }
    fun remove(query: String, scope: String) = SearchHistory(entries.filterNot { it.scope == scope && Norm.text(it.query) == Norm.text(query) })
    /** Everything, or only one scope. */
    fun clear(scope: String? = null) = SearchHistory(if (scope == null) emptyList() else entries.filter { it.scope != scope })
    fun clearOlderThan(ms: Long) = SearchHistory(entries.filter { it.lastMs >= ms })
    fun recent(scope: String, n: Int = 8) = entries.filter { it.scope == scope }.sortedByDescending { it.lastMs }.take(n)
    fun frequent(scope: String, n: Int = 5) = entries.filter { it.scope == scope && it.count >= 2 }.sortedWith(compareByDescending<SearchEntry> { it.count }.thenByDescending { it.lastMs }).take(n)
    /** Past searches that start with, or contain, what is typed (most recent first). */
    fun suggest(prefix: String, scope: String, n: Int = 5): List<SearchEntry> {
        val p = Norm.text(prefix); if (p.isEmpty()) return emptyList()
        return entries.filter { it.scope == scope && Norm.text(it.query).let { q -> q != p && q.contains(p) } }.sortedByDescending { it.lastMs }.take(n)
    }
    val isEmpty get() = entries.isEmpty()

    fun encode(): String = entries.joinToString("\n") { "${esc(it.query)}|${it.lastMs}|${it.count}|${it.scope}" }
    companion object {
        private fun esc(s: String) = s.replace("%", "%25").replace("|", "%7C").replace("\n", "%0A")
        private fun unesc(s: String) = s.replace("%0A", "\n").replace("%7C", "|").replace("%25", "%")
        fun decode(t: String?): SearchHistory = SearchHistory(t.orEmpty().lines().mapNotNull { l ->
            val p = l.split('|'); if (p.size != 4) return@mapNotNull null
            val ms = p[1].toLongOrNull(); val c = p[2].toIntOrNull()
            if (ms == null || c == null || p[3].isEmpty()) null else SearchEntry(unesc(p[0]), ms, c.coerceAtLeast(1), p[3])
        })
    }
}
