---
name: release-checklist
description: Mandatory checklist for every change to SoundLikeIt (the owner's private native Android music app) - standing rules, five reviews, tests with screenshots, docs, update-in-place gate, store step, ship and live verification. Use before calling anything done, after any change to app code, assets, CI or docs, and whenever the owner says "run the release checklist".
---

# Release checklist - SoundLikeIt

Native Kotlin + Compose Android app, private APK, `main` is primary. Derived from the generic `app-development/references/release-checklist.md` with the PWA/web parts removed. Do not skip or reorder steps; if a step finds nothing, say so and move on.
**First:** confirm the previous batch's checklist really finished (task list) - a green `main` and a half-finished checklist look identical.

## 0. The owner's standing rules (check them in the reviews and say how)
1. **Audience first.** The owner, one phone, often one hand, in motion. Few things per screen, targets >= 48 dp, short kind wording, one primary action per screen; the player screen shows only what is needed while listening; settings collapsed with one-line summaries; controls grouped in one row/menu, never a pile.
2. **UI/UX simple, beautiful, self-explanatory.** Clear titles, one-line hints, visible state (playing source, saved vs link-only, offline). Beauty is a requirement (design language), not polish for later.
3. **Background honesty.** Anything that must work with the screen off (playback, scheduled plays, fades, downloads) is a service/alarm/worker with pure logic in `:core` **and a JVM unit test**; UI-only extras are hidden, never broken. Vendor battery killers (Samsung/Xiaomi) are handled by the permissions screen guidance.
4. **Hebrew first, English equal**, RTL-safe (`start/end`, mirrored directional icons), every string in `values/` and `values-he/`, plural forms neutral in Hebrew, number + space + unit.
5. **Defaults protect the owner.** No account, no analytics, no uploads; logs stay local; downloads Wi-Fi only; auto-save/cleanup limits visible and changeable; nothing destructive without a visible reason or undo (the "why saved / why removed" screen).
6. **Tests are the proof.** Unit tests for all `:core` logic (scoring, schedule math, queue, beat detection, snapshot, auto-filing), Paparazzi screenshot tests for every screen (he + en, light + dark, 320 dp wide, large font), Compose accessibility checks (content descriptions, touch size), lint at zero new warnings. Look at the screenshots of every changed screen.
7. **Requirements ledger.** `docs/REQUESTS.md` lists every request and status; add new ones the moment they are made; walk the whole list before finishing.
8. **Honesty.** Say what CI verified and what only a phone can prove (background playback, widgets, exact alarms, real streams, installer/update-over-install). Never claim a third-party component fits without checking licence and size (NewPipeExtractor is GPL-3.0: private use only, never redistribute).
9. **Efficiency and quality.** Reuse before writing; small modules with a one-line header; no dead code; grep before reading; edit not rewrite; short reports.
10. **Design assets come from ChatGPT via exact prompts** (`docs/prompts/`, listed in `docs/PENDING_CHATGPT_PROMPTS.md`); station art is generic, never real logos; screenshots/guide images come from the tests, never by hand. Validate returned art in an empty directory (untrusted) before integrating.
11. **Context docs current.** Behaviour/structure/data/tests change => `CONTEXT.md` (file map), `ARCHITECTURE.md`, `TESTING.md`, `CHANGELOG.md`, `REQUESTS.md`, `USER_GUIDE.md` in the same change.
12. **Copyright & AI notice.** About keeps: all rights reserved, all images made with AI tools, contact for problems, personal use only / YouTube content belongs to its owners. Never remove.
13. **Personal-use boundary.** Never published to a store; the source stays public (NewPipeExtractor is GPL-3.0); text says personal use only and YouTube content belongs to its owners.

## 0b. Working agreements (owner, standing - added 2026-12-03)
1. **Autonomy.** Keep developing the whole roadmap (`docs/PLAN.md`, `docs/REQUESTS.md`) batch after batch without asking for a go-ahead; ask only when something is truly the owner's to decide (money, licence, permission that changes privacy, a destructive default). Push to `main`, watch CI, fix, store step, continue.
2. **Reviews run on EVERY batch, not just at the end:** architecture, QA/functional, UI/UX + RTL, **security**, **performance/battery**, **code quality** (reuse, dead code, naming, small files), **correctness + regression** (every fixed bug gets a test; all old tests stay green; screenshot sheets compared by eye). Write what each found, even "nothing", in the commit message or report.
3. **Tests at three levels, all run in the build:** (a) `:core` unit tests for every rule; (b) **UI behaviour tests** (`UiBehaviorTest`: Robolectric + Compose test rule, taps/state of every new interactive component, run by `./gradlew test`); (c) Paparazzi screenshots for looks (he/en, light/dark). Dialogs and widgets Paparazzi cannot draw get a behaviour test instead. New component => both (b) and (c) where possible.
4. **Markdown is the project's memory - keep it current, every batch:** `CONTEXT.md` (status, file map), `ARCHITECTURE.md`, `TESTING.md`, `CHANGELOG.md`, `USER_GUIDE.md`, `REQUESTS.md`, `PLAN.md` (phase status), `DESIGN_LANGUAGE.md` (when looks change: keep the app's own character - violet, rounded, friendly, dancer mascots, calm motion, never generic), and **`LESSONS.md`** (what broke, what worked, decisions and why, so the next session does not repeat mistakes). A change that alters behaviour without touching these is not done.
5. **Token efficiency.** Read `CONTEXT.md` first, then grep/targeted `Read` with offsets instead of whole files; edit, never rewrite; batch independent tool calls in one turn; one push per batch and wait on CI once (poll with a single loop); look at screenshots as one contact sheet; no recaps of what the user already knows; short reports (what shipped, what only a phone can prove, what is next).

## 1. Five reviews - separate passes, in order (re-read changed files fresh each time)
1. **Architecture.** `app -> player/widgets/data/youtube -> core`; `:core` has no Android imports (static check); YouTube access only through `:youtube` (swappable); one `PlaybackSnapshot` path; new persisted field => migration + tolerant read; new module/file => file map. No duplicated logic.
2. **QA / functional.** Journeys: play radio, search + play YouTube, play from library/folder, device file, download and offline replay, auto-save trigger, cleanup, kill app and reopen (resume), reboot (alarms re-armed), scheduled play with fade, widget controls, headset buttons, audio focus (call/notification), no network, expired stream URL, extractor failure, station down, storage full, permission denied/blocked. Hebrew and English each time.
3. **UI/UX + RTL.** Targets >= 48 dp, labels on icon buttons, focus/TalkBack order, contrast light + dark (4.5:1 text, 3:1 glyphs), 320 dp wide, large font, mirrored icons, reduced-motion (app + system), animations calm by default and never flash > 3 Hz.
4. **Security.** Exported components minimal (service/receiver `exported` only where required, validated intents); `FileProvider` scoped; network security config (HTTPS; cleartext only for explicitly listed radio hosts); no secrets in repo (signing keys via CI secrets or the documented committed-key exception); extractor output and ICY metadata treated as untrusted text (length/control-char clamp, shown as text); SAF URIs persisted permissions only; share/import sanitised; run `security-review` on the diff.
5. **Performance & battery.** No work while idle (no wake locks outside playback, no periodic widget refresh faster than needed, alarms exact only for schedules); FFT/visualizer only while the visualizer is visible and playing; sprite animation frame-capped; downloads via WorkManager constraints; memory bounded (bitmap caches); APK size budget (art <= 6 MB).
Also run `/simplify` and `/code-review` (at least at the end of every big stage; the reviews above are mandatory for every batch). Fix findings before moving on. Write what each pass found (even "nothing").

## 2. Version + What's New
`versionName` in one source file read by Gradle + `versionCode` strictly increasing (bump script from the templates). Then `## x.y.z` in `docs/CHANGELOG.md` (test enforces); in-app What's New entry (he + en).

## 3. User guide and docs
User-visible change => `docs/USER_GUIDE.md` and the in-app help, both languages; screenshots come from the Paparazzi run.

## 4. Skills
If this run revealed a missing step or a wrong claim here, fix this file now.

## 5. Tests - must be green (CI is the gate; locally what the sandbox allows)
```
./gradlew :core:test      # pure logic (run locally if Gradle works in the sandbox)
./gradlew test lint verifyPaparazziDebug   # CI: unit, lint, screenshots
node scripts/static-checks.mjs             # banned APIs, :core purity, manifest/permission/strings parity, docs file map
```
New logic => unit test; new interactive component => `UiBehaviorTest` case; new screen => screenshot test; fixed bug => regression test. Kotlin cannot be compiled here: push, wait, read the CI log; after any "dead code" cleanup grep each deleted name first.

## 5b. Update-in-place gate - verify every release
Same `applicationId` and same signing key forever; `versionCode` higher; CI uploads `os-music.apk` **and** `os-music.apk.sha256`; the in-app "check for updates" (verified download + PackageInstaller UPDATE) and the share/About links still match the release URL shape; data survives the update (Room migration tested). Say plainly that the install/update itself needs a phone.

## 5c. End of a big stage - FULL regression with screenshots
All unit tests, all screenshot tests (he/en, light/dark, 320 dp, large font) with contact sheets - open and LOOK at them -, lint, static checks, the weekly **extractor probe** workflow (search + resolve + radio station probe) run manually, then CI and the live release. Report counts, findings, and what needs a phone.

## 6. Ship
Commit on the working branch, push; (owner authorised) push `main`; CI green; the release job publishes the latest release with the APK + sha256; verify the release exists. Never claim done before that. Never create a PR unless asked.

## 7. Store - update "OS APPs & Downs" (every shipped version)
The owner's store (repo `ohadsam/os_app_store`, https://ohadsam.github.io/os_app_store/) must always show this app's latest version. SoundLikeIt is a personal-use APK (repo is public): its entry has a normal APK link and a note that it is for personal use.
1. After the release is live, find the entry in `web/data/apps.json` (its `source` block says which file here holds the version).
2. Preferred: run the store's "Sync catalog" workflow (Actions -> Sync catalog -> Run workflow in `ohadsam/os_app_store`); it reads this repo's version + CHANGELOG. The repo is public, so the sync needs no token.
3. If this session can write to the store repo: edit the entry (`version`, `updated`, `whatsNew` he + en, `links` if the APK name/URL changed, new `shots`), run `npm test` there, push to `main`.
4. If the change is user-visible, re-capture screenshots (`web/art/shots/os-music/`) from this app's Paparazzi images.
5. A changed APK name, package id, min Android or install flow also changes the entry. Say in the report that the store was updated (or why not).

## Known limitations (don't re-report as new)
- Background playback, widgets, exact alarms, real stream playback and update-over-install can only be proven on a phone.
- YouTube extraction may break when YouTube changes; the weekly probe workflow warns; fix = bump the extractor.
- Widgets cannot animate smoothly (dancers there swap poses slowly; full dance only in the app).
- The APK is for the owner only; the committed-key / secret-key decision is recorded in `docs/RELEASING.md`.

## Done means
Five reviews run and fixed · version bumped · CHANGELOG + guide + context docs + ledger updated · unit + screenshot tests + lint + static checks green · CI green · (main) release with APK + sha256 verified · store entry updated.
