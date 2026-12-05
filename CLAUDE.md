# SoundLikeIt - instructions for Claude

Start with `docs/CONTEXT.md` (product, status, file map, rules), then `docs/PLAN.md` (phases) and `docs/REQUESTS.md` (ledger). Follow `.claude/skills/release-checklist/SKILL.md` for every change (standing rules, five reviews, tests, docs, store step, ship).
The reusable method is `.claude/skills/app-development/SKILL.md` (copied from the owner's apps). **This app is fully native Kotlin + Compose**: use `references/native-kotlin.md`, `design-assets.md`, `testing-quality.md`, `lessons-learned.md`; ignore the PWA / WebView-shell parts (there is no `web/` app, no service worker).
**Standing agreements (see release-checklist section 0b):** work autonomously through the roadmap; run all reviews (incl. security, performance, quality, regression) and all test levels (core unit, `UiBehaviorTest`, Paparazzi) on every batch; keep every `docs/*.md` current, especially `LESSONS.md` and `DESIGN_LANGUAGE.md`; spend tokens carefully.
Keep `docs/CONTEXT.md`, `ARCHITECTURE.md`, `TESTING.md`, `CHANGELOG.md`, `USER_GUIDE.md`, `REQUESTS.md` and the in-code file map current in the same change that alters them.

## App specifics
- Audience and context of use: the owner only (personal-use APK), Android phone, often one hand, in the car/kitchen/phone in pocket: big targets (>= 48 dp), one primary action per screen, short kind wording.
- Core activity: pick a source (radio / YouTube / library) -> play. Must survive: screen off, process death, reboot (scheduled plays re-armed), "remember where I was".
- Languages: Hebrew first (default) (RTL), English equal; the product name stays "SoundLikeIt" in both.
- Data and privacy: no server, no account, no analytics. Everything stays on the device. Network only for: radio streams, YouTube (via NewPipeExtractor, no API key), thumbnails. Logs never leave the device unless the owner taps share.
- Platform: native Kotlin + Jetpack Compose, Media3, Room/DataStore, Glance widgets, WorkManager, NewPipeExtractor. Pure logic lives in `:core` (JVM, unit tested). No Android SDK in the sandbox: CI is the compile/test gate.
- Owner-confirmed rules: name "SoundLikeIt" (renamed from "OS Music" on 2026-12-05; the repo `os_music`, the package `com.ohadsam.osmusic`, the APK `os-music.apk` and the store id `os-music` stay on purpose so installs and in-app updates keep working); personal use only, never published to a store, repo stays public so the GPL-3.0 NewPipeExtractor obligation is met; YouTube audio only by default (video panel is opt-in); downloads keep the original audio stream (no re-encode) unless the owner approves otherwise; station badges are generic art, never real station logos; art comes from ChatGPT by prompts; screenshots come from tests (Paparazzi), never by hand; About/footer: all rights reserved, all images AI-generated, contact for problems.
- Native capabilities used: foreground media service, MediaSession, exact alarms, notifications, widgets, SAF/MediaStore audio, downloads (WorkManager), wake lock (playback only), keep-screen-on (player screen only).
- Store: personal-use APK entry (normal link, repo is public) in `OS APPs & Downs` (see the release-checklist store step).
