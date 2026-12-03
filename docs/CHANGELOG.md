# Changelog

## 0.6.1
- When YouTube refuses to give a song's audio ("confirm you are not a bot"), the player now says so in plain words and points to Open on YouTube. The canary tells a refused address (skipped) from a broken search (red).

## 0.6.0
- P3c-1: songs from the phone. "Add songs from this phone" in My library opens the system picker (several files at once, no storage permission needed); names come from the file's tags or its name, then the song is tagged, filed, favourited and searched like any other and plays with the screen off. A 📱 marks them; nothing is copied.
- Library file format v3 (device songs); older libraries load as before. Sharing a phone song shares its name only.
- New weekly "YouTube canary" workflow (real search + stream read) to learn early when YouTube changes.

## 0.5.0
- P3b: automatic tagging on the device (no AI, no network): ~35 built-in bilingual tags (events, holidays, audience, mood, style, language, type) found from the song's name and artist, Hebrew with the usual prefixes (ל/ב/ה...). Tags the person adds win; a tag removed from a song does not come back.
- Search finds a tag in both languages; tag chips filter the library (all of them / any of them); each song shows its folder and tags.
- Song menu: add/remove tags (⚙ marks automatic ones). Tags screen: add your own (matched by their own names), rename (he + en), hide, merge, delete, bring back the built-ins.
- Libraries saved by 0.4.x are tagged once on first start.
- Fix: the folder line of a song is no longer cut off.

## 0.4.0
- P3a: My library. Save songs (from search or the player), smart views (Recent, Favorites, Most played, All, No folder, Not played for a while) and your own folders; the heart marks favorites; plays as a queue.
- Automatic filing: a new song goes to the folder you last used for its artist, else to the default folder (both can be switched off/changed in Folders).
- Rename a song: the app suggests clean names ("Official Video", "[HD]", emoji removed, "Artist - Song" swapped), free editing, and "original name" always brings the original back. Search in Hebrew or English ignores niqqud and quotes.
- Plays are counted (once per start) for Most played. The library is one small file in private storage.
- Guide: library and folders.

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
