# OS Music - project context (START HERE)

Keep current; the docs test fails when a source file is missing from the file map.

## What it is
The owner's private native Android music app: Israeli radio (Galgalatz, Reshet Gimmel, Galei Tzahal, 99FM + custom URL) and YouTube songs as audio (search/link, no API key), a smart library (auto-filing, folders, device files, automatic local saving of often-played songs and cleanup of long-unplayed ones), beat-reactive equalizer and cartoon dancers, home-screen widgets (radio picker; library player), scheduled plays with fade in/out and reminders, logs, "remember where I was". Private APK only. Plan: `docs/PLAN.md`. Ledger: `docs/REQUESTS.md`. Design: `docs/DESIGN_LANGUAGE.md`. ChatGPT prompts: `docs/prompts/`, status `docs/PENDING_CHATGPT_PROMPTS.md`.

## Status (0.5.0, P3b automatic tags)
Done in P0: Gradle project (`:core` pure Kotlin + `:app` Compose), Hebrew default + English, dark/light, home placeholders, in-app guide, About (rights/AI notice), Settings (language, appearance, updates, share the app), What's New, in-app update, CI + signed APK + release, static checks and docs tests, real launcher icon/splash/logo from the ChatGPT kit.
Done in P3b: `AutoTagger` + `Taxonomy` (bilingual keywords, prefixes, strong/weak hits), per-song manual/auto/blocked tags, tag management, tag search + filter chips. Not done in P3b: multi-select bulk tagging, learning from corrections (channel -> usual tags), tag colours/icons (P4 art). Done in P3a: library (save, smart views, folders, filing by artist, rename + suggestions, search, play counts), file `library.txt` via `LibraryStore`. Done in P2: `youtube/YouTube.kt` (search + audio link via NewPipeExtractor, resolved lazily inside the service), YouTube screen, full player, queue = ExoPlayer playlist. Done in P1: `PlaybackService` (Media3), radio screen + mini player, resume card, log screen, permissions section, keep-screen-on. Not done: integration of the rest of the kit (badges, UI icons, tag icons, scenes, empty states, dancers: delivered, stored untouched in `design/os-music-kit-v1/`, wired in by the phase that uses them; a better dancer/empty-state round is advisable, see PENDING_CHATGPT_PROMPTS), everything from P1 on (see `docs/PLAN.md` §6).

`:core` P1 files: `radio/RadioStation.kt` (station + sanitiser), `log/LogBuffer.kt` (log ring + format), `player/ResumeSnapshot.kt`, `perm/PermState.kt`; `youtube/YouTubeLink.kt` (link/id parsing, `Track`, `TrackText`), `queue/PlaybackRules.kt` (speed, seek); `library/Library.kt` (songs, folders, rules, views, search), `library/LibraryCodec.kt` (file format), `library/Text.kt` (`Norm`, `NameSuggester`), `library/Tags.kt` (`TagDef`, `Taxonomy`, `AutoTagger`); `TagsTest.kt`, tests `LibraryTest.kt` (also NameSuggesterTest), tests `YouTubeLinkTest.kt`, `PlaybackRulesTest.kt`, `RadioStationTest.kt`, `LogBufferTest.kt`, `ResumeSnapshotTest.kt`, `PermMathTest.kt`.

Note: Paparazzi cannot capture dialogs, so `SongDialog`/`FoldersDialog` have no screenshot (only a phone shows them).

## How to run and verify
No Android SDK in the sandbox. Pure logic: `./gradlew :core:test --no-daemon --max-workers=1` (works in the sandbox; Maven Central may answer 429 once - retry). Everything else through CI (`ci.yml`: unit tests, lint, Paparazzi screenshots, signed release APK + sha256). Real device needed for: background playback, widgets, exact alarms, battery-optimisation behaviour, real YouTube/radio streams.

## Architecture in one picture
`:app` (Compose UI) -> `:player` (MediaSessionService + ExoPlayer + AudioProcessor), `:widgets` (Glance), `:data` (Room/DataStore/downloads), `:youtube` (thin NewPipeExtractor wrapper) -> `:core` (pure Kotlin: scoring, queue, schedule math, beat detection, resume snapshot, auto-filing, log format). `:core` never imports Android.

## File map
- `version.json` single version source; `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradlew`; `keystore/os-music-release.jks` committed signing key (see RELEASING).
- `core/` (pure Kotlin): `core/src/main/kotlin/com/ohadsam/osmusic/core/update/UpdateMath.kt` update rules; `.../core/share/ShareText.kt` share texts; tests `UpdateMathTest.kt`, `ShareTextTest.kt`.
- `app/`: `OsMusicApp.kt` application; `MainActivity.kt` single activity + language; `LocaleHelper.kt` locale + layout direction; `Prefs.kt` device preferences; `update/Updater.kt` check/download/verify/install; `update/UpdateSource.kt` updater interface (fakeable); `update/InstallReceiver.kt` installer status; `youtube/YouTube.kt` NewPipe wrapper (search, trackInfo, audioUrl cache); `library/LibraryStore.kt` library state + atomic file; `ui/Library.kt` library screen, song dialog, folders dialog; `ui/YouTubeScreen.kt` search + results; `ui/NowPlaying.kt` full player (`PlayerActions`); `player/PlaybackService.kt` media session service (+ lazy YouTube link resolver); `player/PlayerController.kt` MediaController glue + backup URLs; `player/PlayerUi.kt` plain player state; `radio/RadioStations.kt` station file loader; `log/AppLog.kt` log ring + file; `ui/Radio.kt` radio picker + mini player; `ui/Logs.kt` log screen; `ui/Permissions.kt` permission rows; `ui/Theme.kt` tokens; `ui/Common.kt` shared widgets; `ui/Root.kt` navigation + daily check + What's New; `ui/Home.kt`, `ui/Settings.kt`, `ui/Guide.kt`, `ui/About.kt` screens; `res/values*/strings.xml` he/en; `AndroidManifest.xml`.
- `design/os-music-kit-v1/` untouched ChatGPT brand kit (MANIFEST.json, VALIDATION.md); `scripts/make-icons.mjs` renders launcher/splash/logo PNGs from it into `app/src/main/res/drawable-nodpi/`; `tests/art.test.js` art budget + existence.
- `data/radio-candidates.json` station candidates (never shipped unverified); `scripts/probe-radio.mjs` probes them + the public radio-browser directory (CI `.github/workflows/radio-probe.yml`, weekly/manual; the sandbox blocks the hosts) and `--write` fills `app/src/main/assets/radio_stations.json`.
- `scripts/bump-version.mjs` version bump; `scripts/static-checks.mjs` repo guards; `tests/docs.test.js`, `tests/version.test.js`.
- `app/src/test/kotlin/com/ohadsam/osmusic/ScreenshotsTest.kt` Paparazzi screenshots of every screen (he/en x dark/light) -> CI artifact `screenshots`.
- `.github/workflows/ci.yml` checks + Android + screenshots + release.

## Working rules (short)
Release checklist for every change; docs current in the same change; new strings in `values/` and `values-he/`; new permission = manifest comment + permissions screen row + both languages + test; never rotate the signing key; `applicationId` never changes.

## Next steps
P3c (device files, save to device, scoring/cleanup). Beat equalizer waits for P4. Owner: install 0.3.0 and try a YouTube search with the screen off. A weekly CI canary that really searches + resolves a song is still to add once the first build proves the API.
