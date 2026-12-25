package com.ohadsam.osmusic.youtube

import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.core.youtube.TrackText
import com.ohadsam.osmusic.core.youtube.YouTubeLink
import com.ohadsam.osmusic.log.AppLog
import com.ohadsam.osmusic.core.youtube.SearchRules
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.net.HttpURLConnection
import java.net.URL

/** The only place that talks to YouTube (through NewPipeExtractor, no API key). Blocking calls: run them off the main thread. If YouTube changes and this breaks, only this file and the library version change. */
object YouTube {
    private const val UA = "Mozilla/5.0 (Windows NT 10.0; rv:128.0) Gecko/20100101 Firefox/128.0"
    private const val URL_TTL_MS = 4 * 3_600_000L // stream links expire after hours; refresh before that
    private class Cached(val url: String, val at: Long)
    /** A small least-recently-used cache (stream links are long): the 60 newest stay. */
    private fun lru() = java.util.Collections.synchronizedMap(object : LinkedHashMap<String, Cached>(16, 0.75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Cached>?) = size > 60 })
    private val urls = lru()
    @Volatile private var ready = false

    @Synchronized internal fun init() {
        if (ready) return
        NewPipe.init(Http, Localization("en", "US"))
        ready = true
    }

    /** Search songs (music results first, then plain videos if that finds nothing). */
    fun search(query: String): List<Track> {
        init()
        val svc = ServiceList.YouTube
        for (filter in listOf("music_songs", "videos")) {
            val items = try {
                SearchInfo.getInfo(svc, svc.searchQHFactory.fromQuery(query, listOf(filter), "")).relatedItems
            } catch (e: Exception) { AppLog.w("youtube", "search($filter) failed: ${e.javaClass.simpleName}: ${e.message}"); emptyList<InfoItem>() }
            val tracks = items.filterIsInstance<StreamInfoItem>().mapNotNull { toTrack(it) }.take(25)
            if (tracks.isNotEmpty()) { AppLog.i("youtube", "search \"${TrackText.clean(query, 40)}\" ($filter): ${tracks.size}"); return tracks }
        }
        AppLog.i("youtube", "search \"${TrackText.clean(query, 40)}\": nothing")
        return emptyList()
    }

    /**
     * One search the person can keep reading: the first page of music songs AND of plain videos (so videos show up too, not only when no song matched),
     * then more pages of both on demand. Results are merged songs first, videos after, without repeats.
     */
    class SearchSession(private val query: String, private val videosFirst: Boolean = false) {
        private val filters = if (videosFirst) listOf("videos", "music_songs") else listOf("music_songs", "videos")
        private val next = HashMap<String, org.schabi.newpipe.extractor.Page?>()
        private var q = query
        private var widen = 0
        /** The button is always offered: when YouTube has no further page the search is widened with another word (official, live, lyrics...). */
        val hasMore: Boolean get() = next.values.any { it != null } || widen < WIDEN.size

        private fun tracksOf(items: List<InfoItem>) = items.filterIsInstance<StreamInfoItem>().mapNotNull { YouTube.toTrack(it) }
        private fun merge(byFilter: Map<String, List<Track>>) = SearchRules.merge(byFilter[filters[0]].orEmpty(), byFilter[filters[1]].orEmpty())

        private fun firstPages(): List<Track> {
            YouTube.init(); val svc = ServiceList.YouTube
            val got = HashMap<String, List<Track>>()
            for (f in filters) {
                try {
                    val info = SearchInfo.getInfo(svc, svc.searchQHFactory.fromQuery(q, listOf(f), ""))
                    got[f] = tracksOf(info.relatedItems); next[f] = info.nextPage?.takeIf { info.hasNextPage() }
                } catch (e: Exception) { AppLog.w("youtube", "search($f) failed: ${e.javaClass.simpleName}: ${e.message}"); got[f] = emptyList(); next[f] = null }
            }
            return merge(got).also { AppLog.i("youtube", "search \"${TrackText.clean(q, 40)}\": ${it.size} (${got[filters[0]]?.size} ${filters[0]}, ${got[filters[1]]?.size} ${filters[1]})") }
        }

        fun first(): List<Track> = firstPages()

        /** The next page of each kind that has one; with none left, a widened search (blocking: call off the main thread). */
        fun more(): List<Track> {
            YouTube.init(); val svc = ServiceList.YouTube
            if (next.values.all { it == null }) {
                if (widen >= WIDEN.size) return emptyList()
                q = query + " " + WIDEN[widen++]; return firstPages()
            }
            val got = HashMap<String, List<Track>>()
            for (f in filters) {
                val page = next[f] ?: continue
                try {
                    val p = SearchInfo.getMoreItems(svc, svc.searchQHFactory.fromQuery(q, listOf(f), ""), page)
                    next[f] = p.nextPage?.takeIf { p.hasNextPage() }
                    got[f] = tracksOf(p.items)
                } catch (e: Exception) { AppLog.w("youtube", "more($f) failed: ${e.javaClass.simpleName}: ${e.message}"); next[f] = null }
            }
            return merge(got)
        }
        private companion object { val WIDEN = listOf("official", "live", "lyrics", "audio", "hits", "mix") }
    }

    /** A playlist or a YouTube Mix: its name and its songs (up to [max], without repeats). Blocking: call off the main thread. [url] comes from [YouTubeLink.listUrl]. */
    class ListData(val name: String, val tracks: List<Track>)
    fun playlist(url: String, max: Int = 100): ListData {
        init(); val svc = ServiceList.YouTube
        val info = PlaylistInfo.getInfo(svc, url)
        val out = LinkedHashMap<String, Track>()
        fun take(items: List<StreamInfoItem>) { items.mapNotNull { toTrack(it) }.forEach { if (out.size < max) out.putIfAbsent(it.id, it) } }
        take(info.relatedItems)
        var page = info.nextPage; var pages = 0
        while (page != null && out.size < max && pages++ < 8) {
            val more = try { PlaylistInfo.getMoreItems(svc, url, page) } catch (e: Exception) { AppLog.w("youtube", "list page failed: ${e.javaClass.simpleName}: ${e.message}"); break }
            take(more.items); page = more.nextPage
        }
        AppLog.i("youtube", "list: ${out.size} songs")
        return ListData(TrackText.clean(info.name.orEmpty(), 60), out.values.toList())
    }

    /** When a video was added to YouTube, read from its page (search results of music songs carry no date); 0 when unknown. Blocking. */
    fun uploadedMs(id: String): Long = details(id).first

    /** (year added as time, views) read from the video page; (0, -1) when unknown. Blocking. */
    fun details(id: String): Pair<Long, Long> = runCatching { trackInfo(id).let { it.uploadedMs to it.views } }.getOrDefault(0L to -1L)

    private fun toTrack(i: StreamInfoItem): Track? {
        val id = YouTubeLink.videoId(i.url) ?: return null
        val thumb = i.thumbnails.filter { it.url.startsWith("https://") }.let { l -> l.firstOrNull { it.height in 90..200 } ?: l.firstOrNull() }?.url.orEmpty()
        val uploaded = runCatching { i.uploadDate?.offsetDateTime()?.toInstant()?.toEpochMilli() }.getOrNull() ?: 0L
        return Track(id, TrackText.clean(i.name).ifEmpty { id }, TrackText.clean(i.uploaderName.orEmpty(), 60), maxOf(0L, i.duration), thumb = thumb, uploadedMs = uploaded, views = i.viewCount)
    }

    /** YouTube refused anonymous access from this address ("confirm you are not a bot" / rate limit): not our bug, usually passes later or on another network. */
    fun isBlocked(e: Throwable): Boolean = generateSequence(e) { it.cause }.any { it is org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException || it is ReCaptchaException }

    /** Title/artist of one video (for a pasted link). */
    fun trackInfo(id: String): Track {
        init()
        val info = StreamInfo.getInfo(ServiceList.YouTube, YouTubeLink.watchUrl(id))
        remember(id, info)
        val thumb = info.thumbnails.filter { it.url.startsWith("https://") }.let { l -> l.firstOrNull { it.height in 90..200 } ?: l.firstOrNull() }?.url.orEmpty()
        val uploaded = runCatching { info.uploadDate?.offsetDateTime()?.toInstant()?.toEpochMilli() }.getOrNull() ?: 0L
        return Track(id, TrackText.clean(info.name).ifEmpty { id }, TrackText.clean(info.uploaderName.orEmpty(), 60), maxOf(0L, info.duration), thumb = thumb, uploadedMs = uploaded, views = info.viewCount)
    }

    /** A playable audio URL for the video; cached for a few hours. Throws when YouTube refuses (age/region/removed) or changed. */
    /** True when the song can be played now; false when YouTube says it is gone (removed, private, age or country restricted); null when we cannot tell (offline, blocked). Blocking: call off the main thread. */
    fun available(id: String): Boolean? = try { audioUrl(id); true } catch (e: Exception) {
        if (generateSequence<Throwable>(e) { it.cause }.any { it is org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException }) false else null
    }

    fun audioUrl(id: String): String {
        val now = System.currentTimeMillis()
        urls[id]?.takeIf { now - it.at < URL_TTL_MS }?.let { return it.url }
        init()
        val info = StreamInfo.getInfo(ServiceList.YouTube, YouTubeLink.watchUrl(id))
        return remember(id, info)
    }

    private val videos = lru()

    /** A playable progressive video that already contains sound, at most 480p (to spare data), or null when YouTube offers none (then the song plays as audio). */
    fun videoUrl(id: String): String? {
        val now = System.currentTimeMillis()
        videos[id]?.takeIf { now - it.at < URL_TTL_MS }?.let { return it.url.ifEmpty { null } } // "" = YouTube has no muxed video for this song (remembered, so it is not fetched again)
        init()
        val info = StreamInfo.getInfo(ServiceList.YouTube, YouTubeLink.watchUrl(id))
        remember(id, info) // keeps the audio link warm too
        val pick = info.videoStreams.filter { !it.isVideoOnly && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.content.isNotEmpty() && it.height in 1..480 }.maxByOrNull { it.height }
        if (pick == null) { AppLog.i("youtube", "no muxed video for $id"); videos[id] = Cached("", System.currentTimeMillis()); return null }
        videos[id] = Cached(pick.content, System.currentTimeMillis())
        AppLog.d("youtube", "video $id: ${pick.height}p")
        return pick.content
    }

    private fun remember(id: String, info: StreamInfo): String {
        // Progressive audio only (a single file ExoPlayer can stream); prefer m4a, the best bitrate up to 160 kbit/s to spare data.
        val ok = info.audioStreams.filter { it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.content.isNotEmpty() }
        val pick = ok.filter { it.averageBitrate in 1..160 }.maxByOrNull { it.averageBitrate + if (it.format?.suffix == "m4a") 1000 else 0 }
            ?: ok.maxByOrNull { it.averageBitrate } ?: throw java.io.IOException("no audio stream")
        urls[id] = Cached(pick.content, System.currentTimeMillis())
        AppLog.d("youtube", "stream $id: ${pick.format?.suffix} ${pick.averageBitrate}kbps")
        return pick.content
    }

    private object Http : Downloader() {
        override fun execute(request: Request): Response {
            val c = URL(request.url()).openConnection() as HttpURLConnection
            c.requestMethod = request.httpMethod(); c.connectTimeout = 20_000; c.readTimeout = 25_000
            c.setRequestProperty("User-Agent", UA)
            request.headers().forEach { (k, v) -> c.setRequestProperty(k, v.joinToString(", ")) }
            request.dataToSend()?.let { c.doOutput = true; c.outputStream.use { o -> o.write(it) } }
            val code = c.responseCode
            if (code == 429) throw ReCaptchaException("YouTube asked to slow down", request.url())
            val body = (if (code >= 400) c.errorStream else c.inputStream)?.bufferedReader()?.use { it.readText() } ?: ""
            val headers = c.headerFields.filterKeys { it != null }
            return Response(code, c.responseMessage, headers, body, c.url.toString())
        }
    }
}
