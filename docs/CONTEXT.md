# OS Music - project context (START HERE)

Keep current; the docs test fails when a source file is missing from the file map.

## What it is
The owner's private native Android music app: Israeli radio (Galgalatz, Reshet Gimmel, Galei Tzahal, 99FM + custom URL) and YouTube songs as audio (search/link, no API key), a smart library (auto-filing, folders, device files, automatic local saving of often-played songs and cleanup of long-unplayed ones), beat-reactive equalizer and cartoon dancers, home-screen widgets (radio picker; library player), scheduled plays with fade in/out and reminders, logs, "remember where I was". Private APK only. Plan: `docs/PLAN.md`. Ledger: `docs/REQUESTS.md`. Design: `docs/DESIGN_LANGUAGE.md`. ChatGPT prompts: `docs/prompts/`, status `docs/PENDING_CHATGPT_PROMPTS.md`.

## Status
Planning (v0.1 plan, phase P0 not started). Waiting for: the repo, the owner's approval of PLAN §8, ChatGPT assets.

## How to run and verify
No Android SDK in the sandbox. Pure logic: `./gradlew :core:test` (if Gradle/Maven reachable, else CI). Everything else through CI (`ci.yml`: unit tests, lint, Paparazzi screenshots, signed release APK + sha256). Real device needed for: background playback, widgets, exact alarms, battery-optimisation behaviour, real YouTube/radio streams.

## Architecture in one picture
`:app` (Compose UI) -> `:player` (MediaSessionService + ExoPlayer + AudioProcessor), `:widgets` (Glance), `:data` (Room/DataStore/downloads), `:youtube` (thin NewPipeExtractor wrapper) -> `:core` (pure Kotlin: scoring, queue, schedule math, beat detection, resume snapshot, auto-filing, log format). `:core` never imports Android.

## File map
(filled as files are created; each source file has a one-line header and a line here)

## Working rules (short)
Release checklist for every change; docs current in the same change; new strings in `values/` and `values-he/`; new permission = manifest comment + permissions screen row + both languages + test; never rotate the signing key; `applicationId` never changes.

## Next steps
P0 skeleton (repo, skills, CI, signing, empty `:core` with a test, icon from the logo prompt).
