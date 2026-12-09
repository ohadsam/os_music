package com.ohadsam.osmusic.core.youtube

import com.ohadsam.osmusic.core.library.Norm
import java.time.Instant
import java.time.ZoneOffset

enum class SearchSort { RELEVANCE, NEWEST, OLDEST, SHORTEST, LONGEST, MOST_VIEWED }

/** Sorting and narrowing a list of search results on the phone (no new network request). Pure. */
object SearchRules {
    /** Keeps results whose title or artist contains every word of [query] (niqqud/quotes/case ignored). A blank query keeps all. */
    fun filter(results: List<Track>, query: String): List<Track> {
        val words = Norm.text(query).split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return results
        return results.filter { t -> val hay = Norm.text(t.title + " " + t.artist); words.all { it in hay } }
    }

    /** Unknown values (no date, no length, no views) always go last; ties keep the original order. */
    fun sort(results: List<Track>, sort: SearchSort): List<Track> = when (sort) {
        SearchSort.RELEVANCE -> results
        SearchSort.NEWEST -> results.sortedWith(compareBy({ it.uploadedMs <= 0 }, { -it.uploadedMs }))
        SearchSort.OLDEST -> results.sortedWith(compareBy({ it.uploadedMs <= 0 }, { it.uploadedMs }))
        SearchSort.SHORTEST -> results.sortedWith(compareBy({ it.durationSec <= 0 }, { it.durationSec }))
        SearchSort.LONGEST -> results.sortedWith(compareBy({ it.durationSec <= 0 }, { -it.durationSec }))
        SearchSort.MOST_VIEWED -> results.sortedWith(compareBy({ it.views < 0 }, { -it.views }))
    }

    /** Only the results added to YouTube in [year] (0 = every year; results with no known date are left out while a year is chosen). */
    fun inYear(results: List<Track>, year: Int): List<Track> = if (year <= 0) results else results.filter { it.uploadedMs > 0 && year(it.uploadedMs) == year.toString() }

    /** The years found in the results, newest first (what the year chips offer). */
    fun years(results: List<Track>): List<Int> = results.filter { it.uploadedMs > 0 }.mapNotNull { year(it.uploadedMs).toIntOrNull() }.distinct().sortedDescending()

    /** Popularity by views: 0 unknown, 1 under 10K, 2 under 100K, 3 under 1M, 4 under 10M, 5 more. */
    fun level(views: Long): Int = when { views < 0 -> 0; views < 10_000 -> 1; views < 100_000 -> 2; views < 1_000_000 -> 3; views < 10_000_000 -> 4; else -> 5 }
    /** "🔥" marks for popular songs (1M+ one, 10M+ two); empty for the rest. */
    fun flames(views: Long): String = "🔥".repeat((level(views) - 3).coerceAtLeast(0))
    /** The view counts the popularity filter offers, smallest first. */
    val POPULAR_STEPS = listOf(10_000L, 100_000L, 1_000_000L, 10_000_000L)
    /** Only results with at least [minViews] views (0 = all; results with unknown views are left out while a minimum is set). */
    fun popularEnough(results: List<Track>, minViews: Long): List<Track> = if (minViews <= 0) results else results.filter { it.views >= minViews }

    fun apply(results: List<Track>, query: String, sort: SearchSort, year: Int = 0, minViews: Long = 0) = sort(popularEnough(inYear(filter(results, query), year), minViews), sort)

    /** "14.3.2021" (UTC; empty when unknown). Day.month.year reads the same in Hebrew and English. */
    fun date(ms: Long): String = if (ms <= 0) "" else Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().let { "${it.dayOfMonth}.${it.monthValue}.${it.year}" }

    /** The year a video was added to YouTube ("2019"; empty when unknown). */
    fun year(ms: Long): String = if (ms <= 0) "" else Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).year.toString()

    /** Songs first, then videos that are not already there (same video id); order inside each list kept. */
    fun merge(songs: List<Track>, videos: List<Track>): List<Track> = songs + videos.filter { v -> songs.none { it.id == v.id } }

    /** Results from a later page: only the ones not already shown. */
    fun fresh(shown: List<Track>, more: List<Track>): List<Track> { val seen = shown.mapTo(HashSet()) { it.id }; return more.filter { seen.add(it.id) } }

    /** "1.2M" / "340K" / "950" for views; empty when unknown. */
    fun views(n: Long): String = when {
        n < 0 -> ""
        n >= 1_000_000 -> "%.1fM".format(java.util.Locale.ROOT, n / 1_000_000.0).replace(".0M", "M")
        n >= 1_000 -> "${n / 1_000}K"
        else -> "$n"
    }
}
