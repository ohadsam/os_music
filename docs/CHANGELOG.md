# Changelog

## 0.3.1
- Hebrew: the player's seek bar and buttons keep their direction (time runs left to right, next/previous arrows point the way they act); log lines stay left to right.

## 0.3.0
- P2: songs from YouTube as audio, no API key (NewPipeExtractor): search by words or paste a link, results play as a queue, plays with the screen off.
- Full player: seek bar, back 10 s, forward 30 s, next/previous (also from the notification), shuffle, repeat (off/all/one), speed, volume, Open on YouTube, share the song link (WhatsApp/other).
- Add a result to the queue; "continue where you were" now also remembers a song and its position.
- Guide: songs from YouTube.

## 0.2.0
- P1: radio. Galgalatz, Reshet Gimmel, Galei Tzahal and 99FM (streams verified by a CI probe; backup URLs tried on errors), played by a foreground media service so it keeps going with the screen off, with a notification and lock-screen controls. Mini player on every screen.
- "Continue where you were" card on Home (radio, up to 30 days).
- Log screen (filter, search, copy, share, clear); crashes are written to the log.
- Permissions screen in Settings (notification, battery, install updates) with plain-language reasons; optional keep-screen-on while playing.
- Guide: radio, permissions, log.

## 0.1.2
- Better contrast for outlined buttons on the dark look, "More…" no longer wraps, clearer +/- in the guide (found in the first screenshot review).

## 0.1.1
- The real logo: launcher icon (adaptive + themed monochrome), Android 12 splash and the symbol on Home, from the ChatGPT brand kit (stages 1-10 delivered; the rest of the kit waits in `design/os-music-kit-v1/` for the screens that use it).

## 0.1.0
- First version (P0 skeleton): Hebrew (default) and English, dark/light look, home with the three sources as placeholders, in-app guide, About with the rights/AI notice, Settings with language, appearance, updates from inside the app (daily check, verified download, installs as an update) and sharing the app (WhatsApp, other apps, copy link), What's New after an update.
- Placeholder launcher icon until the logo round from ChatGPT arrives.
