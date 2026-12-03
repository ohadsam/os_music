# Architecture

Native Android, Kotlin + Jetpack Compose. Direction of dependencies: `:app -> :core` (later also `:player`, `:widgets`, `:data`, `:youtube`, all `-> :core`).

- **`:core`** (pure Kotlin/JVM, no Android imports - `scripts/static-checks.mjs` enforces it): decisions as functions with unit tests. P0: `UpdateMath` (version compare, release-URL allow-list, sha256 file parsing, "is the daily check due"), `ShareText` (app invite, song share formats). Planned: scoring/cache policy, queue, schedule math, beat detection, auto-tagging, name suggestions, resume snapshot, log format (see `docs/PLAN.md` §2).
- **`:app`**: `MainActivity` (single activity; language applied in `attachBaseContext` via `LocaleHelper`, Hebrew default) -> `ui/Root.kt` (bottom navigation, daily update check, What's New) -> screens (`Home`, `Settings`, `Guide`, `About`). `Prefs` = per-device preferences. `update/Updater` = network + install glue around `UpdateMath`; `update/InstallReceiver` = installer status.
- **Updates**: latest GitHub release of `ohadsam/os_music` (public repo, no token) -> `os-music.apk` + `os-music.apk.sha256` -> sha256 + package + versionCode + same signing certificate verified -> `PackageInstaller` UPDATE. Same `applicationId` + same key forever (`docs/RELEASING.md`).
- **Build**: `settings.gradle.kts` includes `:app` only where an Android SDK exists, so `:core:test` runs in the sandbox; CI runs everything.
- **Network**: HTTPS only (`network_security_config.xml`); P0 talks only to api.github.com / github.com.
