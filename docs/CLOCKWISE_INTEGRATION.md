# ClockWise integration (now playing)

Goal: ClockWise shows what SoundLikeIt plays. Rule: **never** declare a notification listener, accessibility or SMS permission in either side-loaded app (Google Play Protect blocks the install).

## Contract (package `com.ohadsam.osmusic`)
- Permission `com.ohadsam.osmusic.permission.READ_NOW_PLAYING`, protection level `dangerous` (the user allows it once in ClockWise; label/description in `strings.xml`, he + en).
- Provider authority `com.ohadsam.osmusic.public`, exported, read-only, guarded by that permission. `call("session")` returns a Bundle with key `token` = a `android.media.session.MediaSession.Token`, or an empty Bundle when nothing is playing. A caller without the permission gets a `SecurityException`.
- ClockWise builds `android.media.session.MediaController(context, token)` and reads metadata, playback state and transport controls from it. No Notification access is needed.
- The token is published when the playback service starts and cleared when it is destroyed (`NowPlaying.token`, `PlaybackService.kt`).

## Not done / not verified
- Needs a real phone: permission prompt, token validity after the service restarts, behaviour when SoundLikeIt is killed.
