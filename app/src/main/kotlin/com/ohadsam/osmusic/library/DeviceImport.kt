package com.ohadsam.osmusic.library

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.ohadsam.osmusic.core.library.DeviceSong
import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.log.AppLog

/** Turns files picked with the system document picker into library tracks. Blocking: call off the main thread. No storage permission is needed: the picker grants access to exactly the chosen files. */
object DeviceImport {
    fun read(ctx: Context, uris: List<Uri>): List<Track> = uris.mapNotNull { uri ->
        try {
            // Keep access across restarts (the grant is per file and survives reboots).
            try { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            val name = ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } ?: uri.lastPathSegment.orEmpty()
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(ctx, uri)
                val title = DeviceSong.pickTitle(mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE), name)
                val artist = DeviceSong.pickArtist(mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST))
                val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                Track(DeviceSong.idFor(uri.toString()), title, artist, ms / 1000, uri.toString(), device = true)
            } finally { mmr.release() }
        } catch (e: Exception) {
            AppLog.w("library", "cannot read ${uri.lastPathSegment}: ${e.javaClass.simpleName}: ${e.message}")
            null
        }
    }
}
