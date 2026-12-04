# Lessons and decisions (the project's memory)

Read before starting a batch; add a line whenever something surprised us. Newest last.

## Process
- Kotlin cannot be compiled in the sandbox: write small, push, read the CI log; `:core` tests do run locally (`./gradlew :core:test --no-daemon --max-workers=1 -q`, check XML results because `-q` only prints failures).
- `node scripts/static-checks.mjs` and `npm test` catch: unescaped `'`/`"` in strings (escape `\'`, avoid `"` in Hebrew text), missing he/en keys, docs file map (every `.kt`/script/test filename must appear literally in `CONTEXT.md`, no `{a,b}` braces), CHANGELOG entry per version.
- Duplicate imports and a variable declared inside a `Column` but used in a dialog outside it were the compile errors so far: declare shared values at the top of the composable.
- Use default parameters when extending a screen's signature so existing screenshot tests keep compiling.
- A `when` used as the last expression of a lambda needs an `else`.

## Product decisions (why)
- Native Compose, not a WebView/JS shell: lock-screen controls, widgets, offline and background playback need native; a web UI would double the code. Character comes from `DESIGN_LANGUAGE.md`.
- Playlists live inside the library file (`P` lines): one atomic save, deleting a song removes it from lists. Songs from search are saved to the library before they join a list.
- Temporary lists (Surprise, from searches) expire after 7 days unless kept: nothing piles up, nothing is lost silently.
- Bulk actions act only on ticked songs that are still visible (a filter must never widen what a button does).
- Search history is local only, removable one by one, all at once, and from Settings.
- Notification volume: system notifications cannot hold a slider; use volume up/down buttons unless the owner wants an overlay (extra permission).

## Things only a phone can prove
Background playback, widget taps from the background, real streams, beat tracking on real audio, update-over-install, long-press feel, TalkBack.
- Behaviour tests found a too-small tap target (the chip remove "✕"): give every tap target its own >= 44 dp button, never a glyph inside another control.
- Media3 1.5 notification: subclass `DefaultMediaNotificationProvider` (filter buttons in `getMediaButtons`, add text in `createNotification` through the notification extras; `recoverBuilder` would lose the media style); extra buttons = `setCustomLayout` + session commands accepted in `onConnect`.
- Widget dancer: frames are redrawn every 1.5 s only while playing and the screen is interactive; the decoded sprite sheet is cached (LruCache) and the frame scaled to 160 px to keep binder payloads small. Watch battery on the phone.
- Downloads: the video servers throttle one long request, so download in 1 MB `Range` pieces; the worker never writes the library, the disk is the truth (scan + pure reconcile) so a job that ends while the app is closed is not lost.
- Cleanup defaults protect the owner: suggestions only, never favourites, per-song choice, "delete everything" asks first, archive keeps link and tags.
- Never "neutralise" an edit with an empty replacement string: it deletes text (it stripped the `<application` tag once). Validate edited XML (`python3 -c "import xml.dom.minidom as m;m.parse(path)"`) before pushing.
- RTL: a number with a unit inside Hebrew text flips ("MB 7.8"). Wrap such runs with `Bytes.display` (LRI..PDI isolates) or equivalent; look at the Hebrew screenshots of every new screen with numbers.

- Lesson (0.14.0): a duplicated string name (lang_he) broke the Android build but not the static check; the check now reports duplicates.

- Lesson (0.15.1): look at the stress screenshots (320 dp, 200% font) for every new screen. Rows of 3+ buttons, header rows with a title plus buttons, and fixed picture sizes are what break first. Fix by stacking (Column) below 360 dp or font scale 1.3.
