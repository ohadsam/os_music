package com.ohadsam.osmusic.share

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.playlist.PlaylistShare
import com.ohadsam.osmusic.core.youtube.Track
import java.io.File

/**
 * "Send to a nearby phone": a song or playlist becomes a small `.osmlist` file (the same text format as the playlist message) and goes to the system share sheet,
 * where the person picks Bluetooth or Quick Share (phones that support it start it with an NFC tap) - nothing is sent without that choice.
 * The text is also attached for messengers. The other phone opens the file in SoundLikeIt (or "Receive" on the Playlists screen).
 */
object NearbyShare {
    fun send(ctx: Context, name: String, tracks: List<Track>): Boolean {
        val text = PlaylistShare.encode(name, tracks)
        if (tracks.none { !it.device }) return false
        val dir = File(ctx.cacheDir, "nearby").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val f = File(dir, PlaylistShare.fileName(name)).also { it.writeText(text) }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        val send = Intent(Intent.ACTION_SEND).setType("application/x-osmlist").putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_SUBJECT, name)
            .putExtra(Intent.EXTRA_TEXT, ctx.getString(R.string.share_pl_head, name) + "\n" + text).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(send, ctx.getString(R.string.nearby_chooser)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        return true
    }
}
