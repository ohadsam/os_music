package com.ohadsam.osmusic.integration

import android.content.ComponentName
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.Parcelable

/**
 * What other apps of the owner may ask SoundLikeIt about the music: the player's MediaSession token, handed out by a read-only provider
 * that only apps holding [PERMISSION] can call (the user grants it once, in ClockWise's settings). With the token ClockWise builds a
 * MediaController: song, next song, play state and play/pause/next, WITHOUT "Notification access" (Google Play Protect blocks side-loaded
 * apps that declare it). Contract: docs/CLOCKWISE_INTEGRATION.md. Never put titles in the broadcast; the controller carries everything.
 */
object NowPlaying {
    const val PERMISSION = "com.ohadsam.osmusic.permission.READ_NOW_PLAYING"
    const val ACTION_STATE_CHANGED = "com.ohadsam.osmusic.action.STATE_CHANGED"
    private const val CLOCKWISE_PACKAGE = "com.clockweather.app"
    private const val CLOCKWISE_RECEIVER = "com.clockweather.app.music.MusicStateReceiver"

    /** The live session token (null = nothing is playing / the service is not running). */
    @Volatile var token: Parcelable? = null

    /** Tells ClockWise (explicit component + permission: no other app receives it) that the session appeared, vanished or playback started/stopped. */
    fun notifyChanged(ctx: Context) {
        runCatching {
            ctx.sendBroadcast(Intent(ACTION_STATE_CHANGED).setComponent(ComponentName(CLOCKWISE_PACKAGE, CLOCKWISE_RECEIVER)), PERMISSION)
        }
    }
}

/** Read-only provider: `call("session")` returns a Bundle with key `token` (the MediaSession token) or an empty Bundle when nothing plays. */
class NowPlayingProvider : ContentProvider() {
    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val ctx = context ?: return null
        if (method != "session") return null
        // the manifest already requires the permission; checked again here so a manifest slip can never open this to everyone
        if (ctx.checkCallingPermission(NowPlaying.PERMISSION) != android.content.pm.PackageManager.PERMISSION_GRANTED) return null
        return Bundle().also { b -> NowPlaying.token?.let { b.putParcelable("token", it) } }
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
}
