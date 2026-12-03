# Architecture

Native Android, Kotlin + Jetpack Compose. Direction of dependencies: `:app -> :core` (later also `:player`, `:widgets`, `:data`, `:youtube`, all `-> :core`).

- **`:core`** (pure Kotlin/JVM, no Android imports - `scripts/static-checks.mjs` enforces it): decisions as functions with unit tests. P0: `UpdateMath` (version compare, release-URL allow-list, sha256 file parsing, "is the daily check due"), `ShareText` (app invite, song share formats). Planned: scoring/cache policy, queue, schedule math, beat detection, auto-tagging, name suggestions, resume snapshot, log format (see `docs/PLAN.md` §2).
- **`:app`**: `MainActivity` (single activity; language applied in `attachBaseContext` via `LocaleHelper`, Hebrew default) -> `ui/Root.kt` (bottom navigation, daily update check, What's New) -> screens (`Home`, `Settings`, `Guide`, `About`). `Prefs` = per-device preferences. `update/Updater` = network + install glue around `UpdateMath`; `update/InstallReceiver` = installer status.
- **Updates**: latest GitHub release of `ohadsam/os_music` (public repo, no token) -> `os-music.apk` + `os-music.apk.sha256` -> sha256 + package + versionCode + same signing certificate verified -> `PackageInstaller` UPDATE. Same `applicationId` + same key forever (`docs/RELEASING.md`).
- **Build**: `settings.gradle.kts` includes `:app` only where an Android SDK exists, so `:core:test` runs in the sandbox; CI runs everything.
- **Network**: HTTPS only (`network_security_config.xml`); P0 talks only to api.github.com / github.com.
- **Playback (P1)**: `PlaybackService` (a `MediaSessionService`, foreground, `mediaPlayback`) owns the ExoPlayer and session; it is exported on purpose (system notification, lock screen, Bluetooth buttons) - the second of two exported components. `PlayerController` (MediaController) gives screens a plain `PlayerUi` state, tries a station's backup URLs on errors, and writes the resume line to `Prefs`. Stations come from `assets/radio_stations.json` (filled by `scripts/probe-radio.mjs` in CI) through `StationRules.sanitize`.
- **Logs**: `AppLog` = `LogBuffer` ring (2000) mirrored to two rotating 512 KB files in private storage; uncaught exceptions are logged; shared only on request.
- **Permissions**: `MainActivity` owns the requests and passes `PermRow`s (state from `PermMath`) to Settings; screens never hold launchers.
- **Network**: radio streams are HTTPS only; the player is the only code that opens them.
