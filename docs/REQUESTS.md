# OS Music - requirements ledger

Status: `todo` · `doing` · `done` · `proposed` (suggested by Claude, awaiting owner) · `deviation` (needs owner OK). Nothing is dropped silently; each phase = PLAN.md §6.

| # | Request (owner, 2026-12-03 and later) | Phase | Status |
|---|---|---|---|
| 1 | New native Android app "OS Music" with widgets, private APK, not for the store of Google | P0 | done |
| 2 | Radio channels: Galgalatz, Reshet Gimmel, Galei Tzahal, 99FM | P1 | done |
| 3 | YouTube songs without an API key; show songs, not videos; search | P2 | done |
| 4 | Save links + save locally; efficient MP3-like download | P3 | declined for now: Android has no MP3 encoder and the only candidate library (jump3r) could not be verified (Maven Central refused the check, HTTP 429); needs a phone-side test before adding |
| 5 | Smart auto-filing of songs for replay (link + local) | P3 | done |
| 6 | Auto-save songs replayed often; auto-clean unplayed for long -> back to URL-only; smart memory management | P3 | done |
| 7 | Folder management (how/what to save, folders) | P3 | done |
| 8 | Very beautiful design, animations, special logos (ChatGPT prompts) | P4 | done (dancers, icons, scenes, theme, motion, glow in 0.23.0) |
| 9 | Automatic equalizer by the beat, as one display option | P4 | done in 0.7.0 (phone to confirm with real streams) |
| 10 | Volume, playback speed, fast-forward/rewind, faster seek, skip forward, shuffle | P1/P2 | done |
| 11 | Choose source: radio / YouTube (default one of them) | P1 | done |
| 12 | Load songs from the device, not only YouTube | P3 | done |
| 13 | Logging mechanism to find problems | P1 | done |
| 14 | "Remember where I was" | P1 | done |
| 15 | Funny cartoon dancer characters dancing to the beat, in app and (as feasible) widgets | P4/P5 | done (app 0.7.0, widget pose swap 0.9.0+) |
| 16 | Widget: radio with station picker | P5 | done in 0.8.0 (phone to confirm) |
| 17 | Widget: saved songs with folder choice + start/play/ff/rew/random | P5 | done (mini player 0.8.0, library widget with mixes 0.20.0) |
| 18 | Name "OS Music" + nice, special logo | P0/P4 | done (logo delivered, see PENDING_CHATGPT_PROMPTS) |
| 19 | Simplicity, usability, looks above all | all | rule |
| 20 | Notifications / reminders; scheduled song (e.g. birthday morning) from a playlist; fade in/out | P6 | done |
| 21 | Copyright handled smartly (private use) | P0 | done (private APK, About notice, no cloud copies); the video deviation is #25 |
| 22 | Token-efficient, modular, planned in parts | all | rule |
| 23 | Play with screen off; optional keep-screen-on | P1 | done |
| 24 | Button to open the song on YouTube | P2 | done |
| 25 | Embedded video view, off by default, expandable | P7 | done in 0.22.0 with the extractor stream in the native player (not the official IFrame player named in PLAN 3 and 5); owner confirmed this approach on 2026-12-07 |
| 26 | Release checklist adapted like other repos (incl. store step) | P0 | done (draft: `release-checklist.SKILL.md`) |
| 27 | Sleep timer | P6 | done |
| 28 | Backup/restore library to JSON | P7 | done |
| 29 | Driving mode (huge buttons) | P7 | done |
| 30 | Share song / receive YouTube share | P2 | share-out done earlier; receive (Share to OS Music) done 0.27.0 |
| 31 | "What takes space" cleanup screen | P3 | done |
| 32 | Quick Settings tile | P7 | done 0.22.0 (phone check pending) |
| 33 | Automatic tagging of YouTube songs (events, birthdays, holidays, kids, adults...) usable in search | P3 | done (rule-based on device, PLAN 3.10) |
| 34 | Smart automatic name suggestions, Hebrew and English | P3 | done |
| 35 | App in Hebrew (default) and English | all | rule |
| 36 | User guide (in app + docs) | P0+ | done |
| 37 | Create/edit/delete tags; edit song names in the app | P3 | done |
| 38 | Share song links (WhatsApp, e-mail, user's choice) | P2 | done |
| 39 | In-app update, store entry, share-the-app, smart update checks, like the other apps | P0 | done |
| 40 | Share a song through WhatsApp and e-mail, both as a link and as the audio file (mp3) | P3c-2 | link done 0.3.0; file share done in 0.12.0 |
| 41 | On any song: "Save as mp3" stores it on the phone with all tagging, library and sharing abilities | P3c-2 | done in 0.12.0 as m4a (the MP3 format is #4) |
| 42 | A view of how much storage the saved songs use | P3c-2 | done in 0.12.0 |
| 43 | Smart suggestion to clean saved songs not used for a long time, with a choice per song: delete the file but keep the link (and tags), move to an archive that stays searchable, or remove everything (file, link, tags) | P3c-2 | done in 0.12.0 |
| 44 | Save format: original audio (.m4a) by default, with an option to download as real MP3 for whoever wants it | P3c-2 | m4a default done in 0.12.0; MP3 option declined for now, see #4 |
| 45 | Search: small picture, upload date, sorting, and narrowing inside the results | P4b | done in 0.9.0 (date/picture depend on what YouTube returns) |
| 46 | A menu (three dots) on every item with all actions: volume, speed, download, tags, save, add to folder... | P4b | done in 0.9.0 for search results and the library; "download" arrives with P3c-2 |
| 47 | Make sure the app is really in Hebrew; much better text boxes, buttons, backgrounds and overall look/UX, accessible and simple | P4c | done (Hebrew audited, new look 0.18-0.23); owner to review the look on the phone |
| 48 | The dancer animations also in the widgets | P5b | done in 0.11.1 as a slow frame-by-frame dance while playing and the screen is on (widgets cannot animate smoothly); feel and battery only provable on a phone |
| 49 | A notification/banner visible over other apps: stop, close completely, volume, next song (with the next title under it), same for radio | P4d | done in 0.11.0 as notification buttons (volume = phone music volume buttons; an overlay over other apps would need an extra permission, offered later); only a phone can prove the layout |
| 50 | After the above: go back to the remaining planned phases (P5b library widget, P6 scheduling, P7), verify everything is finished, then propose more features | all | done |
| 51 | YouTube playback confirmed working on the owner's phone (0.8.x) | - | done (owner report) |
| 52 | Breadcrumbs for going back (searches and so on) | P4b | done in 0.10.0 (a trail bar under the top of every inner screen) |
| 53 | One global search over the whole app: songs, playlists, folders, tags, actions, past searches | P4b | done in 0.10.0 (magnifier on Home) |
| 54 | Better look, maybe through a wrapped JavaScript UI as in StepUp | P4c | decision: stay native (Compose). A web view would lose the lock-screen, widget and offline behaviour and double the code; the look gets a Compose design pass in the redesign phase. Owner can overrule |
| 55 | On a searched song, a menu item "other versions" that shows the versions with picture and details to choose from | P4b | done in 0.10.0 (labels live/acoustic/remix/cover/lyrics...) |
| 56 | Before searching or playing, check if we already hold it (file or link), offer to use it, with a "search YouTube anyway" button | P4b | done in 0.10.0 (link/stored copy: files arrive with P3c-2) |
| 57 | Select several songs on every relevant screen (select all / clear all) and add them to a playlist, tag them, etc. | P4b | done in 0.10.0 for search results, library and playlists |
| 58 | Playlists: create, save, edit, add, remove, duplicate, play in order or shuffled, from tags, "surprise me", temporary lists, save part of a list as a new list, more creative extras | P4b | done in 0.10.0 (also: sort, reverse, reorder, merge in core, share as text, expire temporary lists after 7 days, list from my recent searches) |
| 59 | Keep search history and repeat searches fast; make a quick playlist from my searches automatically | P4b | done in 0.10.0 |
| 60 | Clear searches and similar | P4b | done in 0.10.0 (Clear on the history, remove one, and a button in Settings) |
| 61 | Sleep timer with fade (roadmap P6) | P6 | done in 0.13.0 (player button; scheduling, reminders and alarms still to do) |
| 62 | Smart search by subject (holidays, events, army bands...) showing high-rated songs, choose from the list and make a playlist from all or chosen | P6b | done in 0.14.0 (rating = views; see honesty note) |
| 63 | Search within a search, and suggestions for common smart searches (also artist/band) | P6b | done in 0.14.0 (filter + search again deeper; topic chips + artist chips) |
| 64 | Smart wizard with parameters (age, subject, artists...) that builds a playlist | P6b | done in 0.14.0 |
| 65 | In those playlists: remove, add, reorder by drag and buttons, inner search | P6b | done in 0.14.0 (remove/up-down existed; added drag handle, inner search, add-to-playlist from results) |
| 66 | Bedtime: smooth gradual volume fall to help falling asleep, optional full shut-off | P6 | done in 0.15.0 |
| 67 | Control how long the fade takes and the minimum level (down to silence) | P6 | done in 0.15.0 (fade length, floor 0/10/25/50, stop or keep quiet) |
| 68 | Quick mute buttons | P6 | done in 0.15.0 (player: mute/unmute + 25/50/100) |
| 69 | Incoming call detection: stop songs and radio, resume afterwards | P6 | done by audio focus (already on); proven only on a phone |
| 70 | Library widget (folder choice, shuffle) | P5b | done in 0.16.0 (buttons chosen automatically; no settings screen) |
| 71 | Scheduling / alarms / reminders: play a station or list at a set time, with fade | P6d | done in 0.19.0 (time, days, source, fade-in, stop-after); phone-only proof |
| 72 | Backup and restore | P7 | done in 0.20.0 (one file; audio files not included) |
| 73 | Driving mode | P7 | done in 0.21.0 |
| 74 | Learning from tag corrections | P7 | done in 0.21.0 (per artist, 2 corrections) |
| 75 | Bulk tagging | P7 | done (add existed; remove added in 0.21.0) |
| 76 | Storage budget UI | P7 | done in 0.21.0 |
| 77 | (owner, 2026-12-05) Real navigation transitions | P4 | done 0.25.0 |
| 78 | (owner, 2026-12-05) Proposed extras: song of the day, duplicates, Shabbat-eve, play next, welcome, blurred art, driving haptics | P8 | done 0.26.0 (phone check pending) |
| 79 | Queue reorder, share a playlist between phones, time-based dark mode, listening stats | P8 | done 0.27.0 (queue uses up/down buttons, not dragging, so it works with TalkBack; phone check pending) |
| 83 | (owner, 2026-12-05) Hebrew calendar for holidays | P4 | done 0.29.0: calendar by arithmetic, 11 holidays, Home banner, Settings switch |
| 84 | (owner, 2026-12-05) Navigation rewrite for the mini player to full player transition | P4 | done 0.29.0: shared bounds between the mini player and the player card; the mini player hides on the player |
| 88 | (owner, 2026-12-05) Suggestions 10, 13, 15, 16, 20, 21: holiday glow, lock-screen picture, voice play, shortcuts, library health check, WhatsApp report. Suggestion 5 (a like button in the notification) not done: the notification already holds the 5 buttons Android allows, and the service cannot safely write the library | P11 | done 0.32.0 |
| 87 | (owner, 2026-12-05) Suggestions 6-9, 19: time-of-day mix, holiday mix, more like this, duplicate versions, kids mode | P10 | done 0.31.0 |
| 86 | (owner, 2026-12-05) Suggestions 1-4, 12, 14, 17: fade between songs, smoother transitions, even loudness, smart sleep timer, swipe on the player, sliding long titles, TalkBack | P9 | done 0.30.0 |
| 85 | (owner, 2026-12-05) Real-audio waveform via the microphone, falling back to ours, with a Settings choice to always show ours | P4 | done 0.29.0 differently: the bars already read the real sound the player plays (BeatTap), so no microphone and no permission; Settings chooses real or our animation, with automatic fallback |
| 82 | (owner, 2026-12-05) Setting to turn off the blurred song picture, it must not disturb the dancer; more than one dancer, maybe mixed | P4 | done 0.28.0 |
| 81 | Seasonal / holiday colour themes | P8 | done 0.29.0 (see 83): Hebrew calendar by arithmetic, Home banner |
| 80 | Shared-element mini player expansion; real-audio waveform; Bluetooth auto-start | P8 | mini player card done 0.29.0 (see 84); waveform: see 85; Bluetooth auto-start still declined (needs a receiver and a security review) |
| 89 | (owner, 2026-12-05) Rename the app to SoundLikeIt (logo too) | P12 | done 0.36.0 (package, APK name and store id deliberately unchanged so updates install over the old app) |
| 90 | (owner, 2026-12-05/06) Integrate the ChatGPT art: Mochi and Cloudy dancers, 16 covers, holiday symbols, logo splash, designed wordmark | P12 | done: Mochi sway/hype 0.38.1, Cloudy 0.39.0, five holiday symbols 0.39.1, covers 0.39.2, wordmark 0.40.0 (earlier rounds 0.34-0.37). Open: the capital I in the wordmark has no serifs; the stacked wordmark is not used yet; phone check of all art pending |
| 91 | (owner, 2026-12-05) "Move to a new phone": send everything learned and saved to a new phone, by Bluetooth or similar | P13 | done 0.38.0: backup file through the share sheet (Bluetooth, Quick Share, WhatsApp) + receive; audio files do not travel; needs two real phones to prove |
| 92 | (owner, 2026-12-06) YouTube ads: skip them, or at least show an indicator and download without them | P14 | answered, no code needed: the app never plays YouTube's own player. Playback, the video view and saved files all use the extracted media stream (`YouTube.audioUrl/videoUrl`), which carries no ads, so there is nothing to skip or indicate. Risk to watch instead: YouTube can refuse the extractor (see CONTEXT "Known risk"); the library health check reports it |
| 93 | (owner, 2026-12-06) Implement all 13 upgrade ideas in order: 1 dancers react to the song + daily mood card, 2 song alarm + Shabbat song, 3 synced lyrics, 4 share card, 5 yearly summary, 6 context queue, 7 more like this + voice, 8 big widget, 9 library cleanup, 10 weekly auto-backup, 11 extended health report, 12 one-tap family migration, 13 store feed | P14 | in progress: 1 done 0.41.0, 2 done 0.42.0, 3 done 0.43.0 (opt-in lrclib.net; live call unverified here), 4 done 0.44.0, 5 done 0.45.0, 6 done 0.46.0, 7 done 0.47.0, 8 done 0.48.0, 9 done 0.49.0, 10 done 0.50.0 (needs phone check), 11 done 0.51.0 |
| 94 | (owner, 2026-12-06, screenshot) Hebrew is chosen but the whole app shows English: fix first | P14 | fixed 0.41.1 in code with a test; phone confirmation pending |
| 95 | (owner, 2026-12-06) Search boxes: an X button to clear the text, and a microphone to say the song name; search runs after a few seconds of silence | P14 | done 0.41.1 (system speech recogniser, 2.5 s silence, no permission) |
| 96 | (owner, 2026-12-06) YouTube search screen: results area too small and cannot scroll further; fold the search part away nicely | P14 | done 0.41.1 (animated fold, auto on scroll, bottom padding) |
| 97 | (owner, 2026-12-06) One place with all play and search history | P14 | done 0.41.1 (Home, History) |
| 98 | (owner, 2026-12-07) Batch 2: 1 share song/playlist with other phones by NFC + Bluetooth, 2 similar-things suggestions (artist/genre/topic/style) while playing, choosing, in playlists and searching, 3 wizard for an automatic playlist (topics, count, Hebrew/foreign/mixed, optional filters; play once, save, edit, find more, refine), 4 Suggestions menu (new songs and playlists every while / on a search button; play, add to a list, save as new) | P15 | done in code: item 2 done 0.52.0, item 4 done 0.53.0, item 3 done 0.54.0, item 1 done 0.55.0 (NFC only through Quick Share; Android Beam is gone) - all four done, phone check pending |
| 99 | (owner, 2026-12-07) Implement all the usability suggestions (3 unified search, 4 continue where I stopped, 5 queue save/drag, 6 undo, 7 easy mode for family, 8 text size and contrast) + 17 (karaoke / huge lyrics) + a driving mode with big simple buttons and the screen on | P16 | done in code: driving v2 + text size/contrast 0.56.0, undo + queue save + unified search + resume time 0.57.0, easy mode + sing along + karaoke chips 0.58.0 (all of request 99 done in code, phone check pending) |
| 100 | (owner, 2026-12-07) Add drag in the queue and continue a whole playlist | P16 | done in code 0.59.0; phone check pending |
| 101 | (owner, 2026-12-07) Suggested playlists: view the songs before adding/saving, choose which songs (or all), ask for more songs in the same style; random play in every playlist | P16 | done in code 0.60.0; phone check pending |
| 102 | (owner, 2026-12-07) The app detects a new version automatically and offers to install it | P16 | done in code 0.61.0; phone check pending |
| 103 | (owner, 2026-12-07, screenshot) The song-choosing area is too small; allow collapsing the area below it | P16 | done in code 0.61.1; phone check pending |
| 104 | (owner, 2026-12-07) Big widget did not open the app on tap; wants to choose an existing playlist from it and play; add chosen songs to an existing playlist | P16 | done in code 0.62.0; phone check pending |
| 105 | (owner, 2026-12-07) Save a whole playlist (tagged, classified); delete a playlist offers deleting its songs not used elsewhere; one stored copy per song, references only, file deleted with the last reference, hash-based duplicate detection | P16 | done in code 0.63.0; phone check pending |
| 106 | (owner, 2026-12-08) Close/remove from the widget; thumbnails in the suggestion song list; clear history and a ✕ to close what is playing everywhere | P16 | done in code 0.64.0; phone check pending |
| 107 | (owner, 2026-12-09) Show what SoundLikeIt plays inside ClockWise without Play-Protect-blocked permissions | P16 | done in code 0.65.0 (app side); ClockWise side follows; phone check pending |
| 108 | (owner, 2026-12-09) Search: show more results button, year added to YouTube + sort by it, videos are never shown | P16 | done in code 0.66.0; phone check pending |
| 109 | (owner, 2026-12-09) A switch to pick the next song automatically and keep playing similar songs | P16 | done in code 0.67.0; phone check pending |
| 110 | (owner, 2026-12-09) Choose whether to search videos or songs first; the "more results" button always stays and keeps bringing results | P16 | done in code 0.68.0; phone check pending |
| 111 | (owner, 2026-12-09) Copy a YouTube link and play/add/search on it; search only by a chosen year added | P16 | done in code 0.69.0; phone check pending |
| 112 | (owner, 2026-12-09) Search by most popular and sort by popularity level | P16 | done in code 0.70.0; phone check pending |
| 113 | (owner, 2026-12-10) Import a playlist exported from Spotify (or just its song list): search each song on YouTube and make a playlist | P16 | done in code 0.71.0; phone check pending |
| 114 | (owner, 2026-12-10) While a song plays, search and add songs to the queue and reorder them; the search screen must scroll all the way down without folding the top | P16 | done in code 0.72.0; phone check pending |
| 115 | (owner, 2026-12-13) Show the artist and song being played now on radio broadcasts (from the stream metadata) | P16 | done in code 0.73.0; needs a real station check |
| 116 | (owner, 2026-12-13) Stations send no song names: try a fallback (Media Forest) or log what they send | P16 | done in code 0.74.0 (Kan Gimel song, Galgalatz programme; Media Forest has no public source); phone check pending |
| 117 | (owner, 2026-12-13) A Settings switch to stop asking the station site, and hide the artist/song then | P16 | done in code 0.75.0; phone check pending |
| 118 | (owner, 2026-12-16) Fix the search gap; YouTube Music/Kids; our app in share/open-with; suggested playlists to keep playing; review every screen for look and ease (as good as YouTube/Spotify) | P16 | part 1 done in code 0.76.0 (gap, links, suggested playlists, playlists screen); the full screen-by-screen UX pass continues in the next versions |
| 119 | (owner, 2026-12-16) Go through every screen and improve usability, look and ease (menus, navigation, playing and getting more songs) like YouTube/Spotify | P16 | phase 2 (bottom bar) done in code 0.77.0; phase 3 (player chips, More options, mini player next+progress) done in code 0.78.0; phase 4 in 0.79.0-0.81.0 (Library header, player chips, Storage); screen review done from CI screenshots |
| 120 | (owner, 2026-12-16) Build all 17 ideas one after the other; narrower icon-only look with a size choice and a small always-there button that shows names for a few seconds; run release-checklist between stages and a full check at the end | P17 | stages A 0.82.0, B+C 0.83.0, D (shelves, artist page) and E (welcome tour) 0.84.0 done in code; widget Continue button not done |
| 121 | (owner, 2026-12-17) Check if possible and build: (1) turn a song into a karaoke version by removing the voices, saved and played as a karaoke song; (2) find the words of a song automatically and show only the words on their own screen | P18 | part 2 (words screen) 0.85.0 and part 1 (karaoke) 0.86.0 in code |
| 122 | (owner, 2026-12-18) A new screen of song-editing options with a visual display: trim, split, paste / join, add a layer, record my own singing from the microphone over the song, fade in / out and more; survey other apps, build the proposals and check them for quality, look, usability, security and performance | P18 | trim, cut, split, join, fades, volume, undo in 0.87.0; layers (another song) and microphone recording over the song in 0.88.0 |
| 123 | (owner, 2026-12-18) Add echo and reverb to the editor, and the other effects, in a separate section or sub-menu with a toggle, and a setting to show or hide them | P18 | 0.89.0: echo, reverb, bass, treble; pitch not built |
| 124 | (owner, 2026-12-18) Add pitch change to the editor | P18 | 0.90.0: pitch slider, one octave each way |
| 125 | (owner, 2026-12-18) Add time stretch to the editor | P18 | 0.91.0: speed 50-200 % without changing pitch |
| 126 | (owner, 2026-12-19) A multi-track timeline for remixes between songs (paste on the same or other tracks, separate volumes); and a PWA version of the app for computer, tablet and phone with an automatic layout | P18, P19 | multi-track mix in 0.92.0; PWA in 0.93.0 / store |
| 127 | (owner, 2026-12-20) Add editing to the PWA; check GitHub Pages works; add more advanced music (and video) editing, ideas from other editors | P18, P19 | PWA editor in store 1.5.110; Pages checked live; Android 0.93.0: reverse, remove silences, even out volume. Video editing: not built (said plainly), the web editor edits a video's sound |
| 128 | (owner, 2026-12-21) All music editing in its own dedicated screen (a separate wing), with a button in the song that goes straight to it with the song chosen; keep the app's rules and design | P18 | 0.94.0: Studio screen; song menu "Go to the studio"; web: Studio page in store 1.5.112 |
| 129 | (owner, 2026-12-21) Build video editing, the web multi-track and the widget Continue button; then bugs: "More" only opened Settings, and updates were not checked automatically | P18, P19 | Android 0.95.0: films in the Studio, widget Continue, More list, background update check; web multi-track in the store | 
| 130 | (owner, 2026-12-25) A burger menu on every history song (add to playlist, delete, save...); a much better player: suggested songs visible under the song, automatic next song by taste/tags with a switch, save what played as a playlist and add later without duplicates, an easy reorderable upcoming list | P18 | Android 0.96.0: history menu, UpNextPanel, autoplay buffer, session list save |
| 131 | (owner, 2026-12-25) Mixes of playlists that are always suggested, rotate, and improve from listening style and history; deleting a suggestion teaches the app; deleting some songs and keeping others teaches it; about five suggestions at a time and a new one when one is removed; saving a list teaches it; plus making a playlist from a copied YouTube Mix link, editable in the app. | 0.97.0 | done (`FeedTaste`, five cards, `MixImportScreen`) |
| 132 | (owner, 2026-12-30) The keyboard Search key must search; add-to-queue on every song and suggestion; search while a song plays; clear the queue and clear from a song onward; a much easier queue (add, reorder); a Shrink button for the player; then three UI/UX review rounds over all screens, Spotify/YouTube-like. | 0.98.0 | done (queue parts); review rounds see CHANGELOG |
| 133 | (owner, 2026-12-30) Check and fix remaining bugs; Android Auto support so the phone can play on the car's screen; another complete UI/UX pass over all screens, options and dialogs in the style of YouTube / Spotify, then a second pass, then the release checklist. | 0.99.0 | done (Android Auto not tried in a car) |
| 134 | (owner, 2026-12-30) Split the song editor into parts; widget shows the next song too; finish the UI/UX checks of the remaining screens and dialogs; run the release checklist. | 0.99.2 | done |
