package com.ohadsam.osmusic.share

import android.content.Context
import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.ohadsam.osmusic.core.dance.Anim
import com.ohadsam.osmusic.core.dance.Dancers
import com.ohadsam.osmusic.core.share.ShareCard
import com.ohadsam.osmusic.log.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Draws the "song of the day" picture (1080x1350): a gradient, the song's own picture, its name and artist, a dancer and the app name, and saves it as a PNG in the cache
 * (shared through the FileProvider path `share`). The song picture is fetched from YouTube's image host like everywhere else in the app; if that fails the card is drawn without it.
 */
object ShareCardRender {
    suspend fun render(ctx: Context, videoId: String?, title: String, artist: String, dancer: String): File? = withContext(Dispatchers.IO) {
        try {
            val art = videoId?.let { fetchArt(it) }
            val bmp = draw(ctx, art, title, artist, dancer, videoId ?: title)
            val dir = File(ctx.cacheDir, "share").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
            File(dir, "song-of-the-day.png").also { f -> f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        } catch (e: Exception) { AppLog.e("share", "card failed: ${e.javaClass.simpleName}: ${e.message}"); null }
    }

    private fun fetchArt(id: String): Bitmap? = runCatching {
        val c = URL("https://i.ytimg.com/vi/$id/mqdefault.jpg").openConnection() as HttpURLConnection
        c.connectTimeout = 6000; c.readTimeout = 6000
        try { c.inputStream.use { BitmapFactory.decodeStream(it) } } finally { c.disconnect() }
    }.getOrNull()

    /** The drawing itself (no network, no files): usable in tests. */
    fun draw(ctx: Context, art: Bitmap?, title: String, artist: String, dancer: String, key: String): Bitmap {
        val w = ShareCard.WIDTH; val h = ShareCard.HEIGHT
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(bmp)
        val (c1, c2) = ShareCard.colors(key)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), c1, c2, Shader.TileMode.CLAMP) })
        val white = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD }
        // the song picture
        val pic = RectF(90f, 150f, w - 90f, 150f + (w - 180f) * 9f / 16f)
        if (art != null) {
            val clip = Path().apply { addRoundRect(pic, 48f, 48f, Path.Direction.CW) }
            c.save(); c.clipPath(clip)
            val side = minOf(art.width, art.height * 16 / 9); val sh = side * 9 / 16
            c.drawBitmap(art, Rect((art.width - side) / 2, (art.height - sh) / 2, (art.width + side) / 2, (art.height + sh) / 2), pic, Paint(Paint.FILTER_BITMAP_FLAG)); c.restore()
        } else c.drawRoundRect(pic, 48f, 48f, Paint().apply { color = 0x33FFFFFF })
        // the words
        white.textSize = 44f; white.alpha = 200
        c.drawText(ctx.getString(com.ohadsam.osmusic.R.string.card_head), 90f, 110f, white); white.alpha = 255
        var y = pic.bottom + 70f
        white.textSize = 68f
        val t = StaticLayout.Builder.obtain(ShareCard.fit(title, 70), 0, ShareCard.fit(title, 70).length, white, w - 180).setMaxLines(3).setEllipsize(android.text.TextUtils.TruncateAt.END).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
        c.save(); c.translate(90f, y); t.draw(c); c.restore(); y += t.height + 20f
        if (artist.isNotBlank()) { white.textSize = 46f; white.typeface = Typeface.DEFAULT; white.alpha = 210; c.drawText(ShareCard.fit(artist, 40), 90f, y + 46f, white); white.alpha = 255 }
        // the dancer (one groove frame from the sprite sheet)
        runCatching {
            ctx.assets.open(Dancers.sprite(dancer, Anim.GROOVE)).use { BitmapFactory.decodeStream(it) }?.let { sheet ->
                val cell = Rect(2 * 256, 0, 3 * 256, 256); val size = 420f
                c.drawBitmap(sheet, cell, RectF(w - size - 40f, h - size - 120f, w - 40f, h - 120f), Paint(Paint.FILTER_BITMAP_FLAG))
            }
        }
        // the app name
        white.textSize = 54f; white.typeface = Typeface.DEFAULT_BOLD
        c.drawText("SoundLikeIt", 90f, h - 70f, white)
        return bmp
    }
}
