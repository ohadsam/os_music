# Changelog

## 0.99.2
- Request 134 (owner): **Song editor split into parts** - the long "Song" dialog (`SongDialog`) now shows one part at a time, chosen with chips: Actions (default), Name, Tags, Playback (speed / volume), Folder.
- **Small player widget** now also shows the next song in small type ("Next: ..."), like the big one (`PlayerWidget`).
- **UI/UX pass over the remaining dialogs and screens** (read in code; dialogs have no screenshots): the restore-backup question ends with Cancel; the player's old queue dialog duplicated the inline Up next list, so the chip is now "Songs that fit" and opens only the quick fill (sleep / driving / ...); touch targets of all dialogs checked (>= 48 dp, no change needed).
- Tests: `songEditorIsSplitIntoPartsShownOneAtATime`.
## 0.99.1
- UI/UX pass over the dialogs (request 133, second part): question dialogs now end with **Cancel** instead of "Close" (`ConfirmDialog`, `NameDialog`); the name dialog opens the keyboard at once and its Done key confirms; the **song menu** (long press / more) shows the everyday actions first (play, add to queue, later, save, add to playlist, share) and the rest (phone copy, other versions, select several, tags and speed, send nearby, open on YouTube) behind "More options", instead of 14 equal buttons. Tests: song menu fold, confirm dialog Cancel.
## 0.99.0
- Request 133 (owner): **Android Auto**. The phone now shows up as a media app on the car screen: `PlaybackService` became a `MediaLibraryService` (manifest: media browser actions + `automotive_app_desc.xml` with `media`). The car sees a short tree built by `core/auto/AutoBrowse.kt`: Recently played, My favourites, Playlists (each opens into its songs), All my songs, Radio. Picking a song queues the list it came from (browsed folder or search), radio stations play like in the app, and voice search ("play X") finds saved songs first and otherwise the best YouTube result. Only the system, the car (Android Auto) and Google's own apps may browse the library (other apps get "permission denied"). Everything else (play, pause, next, the notification) is the same session the phone uses.
- **Bug sweep** (from a review of 0.96-0.98, all fixed): the ＋ on library rows did nothing (not wired); history "Play next / Add to queue" lost phone-file info; "Save what played" mishandled phone songs (`SessionList.idOf` now strips `file:` too); a long YouTube-Music mix id (`RDCLAK...`) built a made-up video link (`listUrl` now derives a video only from 13-character ids); with "pick the next song for me" on, an emptied queue (cleared / last song removed) is now refilled; the suggestions "loading" line could stay forever (try/finally); song radio and the refill could add the same songs twice (the refill waits 0.6 s); coming back to the player no longer forgets which playlist this listening session was saved to; saving a card or editing a made list no longer redraws the Suggestions menu (only "Not for me" does).
- UI/UX passes 4 and 5 (screenshots of 0.98.x, compared with YouTube / Spotify): the **Shrink** button of the player is now a clear pill; the **mini player** shows the song's picture; the earlier passes' changes were checked again and are consistent.
- Tests: core `AutoBrowseTest` (6), `SessionListTest` (+1), `YouTubeLinkTest` (+1).
- Honest limits: Android Auto was NOT tried (no car in the build environment). The app is installed outside Google Play, so Android Auto must be told to accept it: on the phone, Android Auto settings -> tap "Version" ten times -> three-dot menu -> Developer settings -> "Unknown sources". Songs play through the phone, so the car screen needs the phone's internet; the car shows at most 100 items per list.
## 0.98.2
- UI/UX review rounds 2 and 3 (from the screenshots of 0.98.1: Home, Playlists, Settings, History, Playlist, Radio, Library, Search). Round 1 results confirmed: the wide Home search box and the shorter Playlists screen read clearly. Fixes: **History dates follow the app language** (they showed "Dec 29, 2025" in the Hebrew screen); the quick "add to queue" button on library and playlist rows is now a tinted ＋ (the colour emoji looked grey and unclickable). Looked at and left as they are: Radio, Settings, Library selection bar, Search everywhere (clear and consistent).
- Honest limits: judged from screenshots only; more ideas for later (a thumbnail and a Next button in the mini player; fold the search filters by default).
## 0.98.1
- UI/UX review round 1 (from the CI screenshots, in the style of Spotify / YouTube Music). **Home**: the small round search icon is now one wide, big search box under the app name ("Search songs, artists, playlists..."). **Playlists**: the two things people do most come first ("＋ New playlist", "🎲 Surprise me"); the other six ways to make a list (smart search, wizard, by tags, from my searches, receive, import) fold under one "More ways to make a playlist" button, so the lists themselves start higher. **Player**: shuffle and repeat buttons are bigger.
- Honest limits: judged from the screenshots only, not on a real phone.

## 0.98.0
- Request 132 (owner): **the play queue made easy** (like Spotify / YouTube Music). (1) **The keyboard's Search key now searches** in every search box (`SearchTextField` always uses the Search key: it runs the search, or for a filter just closes the keyboard; the lyrics box and the mix-link box do the same). (2) **Add to queue everywhere**: the suggestions under the player have a labelled "Add to queue" button; library rows and playlist rows have a ➕ button; search results already had one (and it also shows while a song plays). (3) **Search while a song plays**: a big "Search a song to add to the queue" box at the top of the player's queue block opens the search; every result has the ➕ button. (4) **Clear**: "🗑 Clear the queue" (asks first; the playing song stays) and, in the ⋮ menu of any queued song, "Clear this song and all after it" (`QueueRules.clearRange`, `PlayerController.clearUpcoming`). The ⋮ menu also has "Play next" (moves the song to the top) and "Another song instead". (5) **Shrink**: a "⤡ Shrink" button at the top of the player turns the big player into one slim bar (picture, title, play, next, progress) so the queue, search and suggestions fit on the screen; "⤢ Enlarge" brings it back. The queue title shows how many songs are waiting.
- Tests: core `QueueRulesTest` (+1); `UiBehaviorTest` (queue search / clear / cut / play next; shrink and enlarge).
- Honest limits: not run on a real phone; the shrink state is not kept after the app restarts.
## 0.97.0
- Request 131 (owner): **mixes that learn**. The Suggestions menu now always shows **five** cards (it used to show six); each card has a big "✕ Not for me": the card is replaced at once by another one (the others stay where they are), is not offered again for 14 days, and the app leans away from its artist / style (`core/suggest/FeedTaste.kt`: scores per card, artist and style, kept in one preference `feed_taste`, small and on the phone only).
- It also **learns from what you keep**: saving a card (or adding it to a list) = you like that style; in a card's list view, the songs you keep count as liked artists and the songs you untick as disliked (ticking none = a "no" to the card); taking songs out of a list the app made (origin smart / yt-mix) = less of those artists, and the songs left = more. Artists you keep choosing, even if you have none of their songs, get their own "In the style of" card. The songs you put in your own playlists and your most played artists rank cards higher (`SuggestFeed.build(..., taste, listed)`). Cards still rotate every 6 hours (a seed), and the refresh button gives different ones.
- **Playlist from a YouTube Mix**: paste a Mix (list=RD...) or playlist link in the Suggestions menu (or tap "Use the link I copied" when the copied text is such a link). `YouTubeLink.listId/listUrl` recognise it (a single video inside a normal list stays a video); `YouTube.playlist` reads up to 100 songs with NewPipe (`PlaylistInfo`); `ui/MixImport.kt` shows them with tick boxes, a name field, play from any row, and "Make a playlist (n)" that creates a normal playlist (origin yt-mix) and opens it, so it can be edited like any other (remove, reorder, add, rename, share).
- Tests: core `FeedTasteTest` (7), `SuggestFeedTest` (5 cards), `YouTubeLinkTest` (+2); `UiBehaviorTest` (dismiss + clipboard mix link; mix tick and create).
- Honest limits: not run on a real phone; the mix import depends on NewPipeExtractor reading YouTube (a mix is infinite, so the first ~100 songs are taken, and YouTube may refuse anonymous access, then "Try again" is shown); learning is simple scoring, not machine learning, and starts after a few choices.
## 0.96.0
- Request 130 (owner): easier listening while cooking or driving. **History**: every played song has a ⋮ button with big lines: play, play next, add to the queue, add to a playlist, save to the library, remove from the history (`ui/History.kt` `PlayMenu`).
- **The player now shows what comes next, right under the controls** (`ui/UpNext.kt`, `UpNextPanel`), like YouTube's own mixes: the queued songs as a list with a picture (tap = jump to it, 🎲 = another song instead, ✕ = take out, ☰ = drag to reorder, TalkBack gets move up / down), and under it the **suggested songs** (tap one to add it, "Add all", "Others"). The old "Up next" (3 lines) and the separate switch moved into this block; the queue window (☰ chip) still exists for the rest.
- **"Pick the next song for me"** (the switch in that block) now keeps **five songs ready** in the queue and adds one as each song starts (it used to add one only when the queue ran out). The choice follows the song's own style/tags AND the artists you play most (`AutoNext.seeds`, `AutoNext.favoriteArtists`), never songs played lately, queued already or by the artist of the last songs. With the switch off the suggestions are listed to add by hand.
- **Save what played**: one button saves what already played (plus the current song) as a playlist without leaving the player (`SessionList.songs`); afterwards the button becomes "Add new songs to <name>" and brings only the songs the list does not have yet (so the songs that kept playing by themselves can be added later, no repeats). "Add to a playlist" adds the same songs to any existing list and makes it the one that "Add new songs" continues.
- Tests: core `SessionListTest` (4); `UiBehaviorTest` (the panel lists only what is next and each row acts; save then add-to-same-list; suggestions add with a tap; the history menu).
- Honest limits: not run on a real phone; suggestions come from YouTube searches, so offline there are none (the music simply continues with what is queued); dragging inside the long player page is checked only by the code path shared with the queue window.

## 0.95.0
- Two bugs fixed (owner report 2026-12-21). (1) **"More"** used to jump straight to Settings. It now opens a short list with big rows: Settings, Studio, Guide, About. (2) **Updates were only checked when the app was opened** (once a day) and nothing showed otherwise. Now `update/UpdateWorker.kt` (`UpdateWatch`, WorkManager, about every 12 hours, only with a network) looks in the background and shows ONE notification per new version; tapping it opens the app, which checks again at once and offers the install. The in-app check now repeats every 6 hours (was 24). The switch "Check automatically" in Settings turns both on and off. Needs the notification permission the app already asks for.
- Request 129 (owner): the three open items. **Widget "Continue"**: when nothing is playing and there is something to continue, both player widgets show one big "Continue: <title>" button instead of the transport row (`widget/Widgets.kt`: `ContinueAction`, `continueLast`); the play button of the small widget does the same when the player is empty.
- **Films** (new card in the Studio, `ui/Video.kt`, `edit/VideoExporter.kt`, pure `core/.../video/VideoPlan.kt` + `VideoPlanTest`, 5 tests): add films from the phone, set where each starts and ends (two small pictures show the ends), reorder, remove, keep / mute / replace the sound with a song of the library (repeated or cut to the film's length, volume, fades out). Nothing is re-encoded (MediaExtractor + MediaMuxer): fast and no quality loss. Result is kept in the app, copied to the gallery (Movies/SoundLikeIt) on Android 10+, and can be played or shared.
- Honest limits: not run on a real phone; a cut starts at the key picture just before the chosen start; films that are joined must have the same size, turn and sound format (otherwise a clear message); no moving preview inside the app (pictures + play the result); on Android 9 the result is only in the app / share.

## 0.94.0
- Request 128 (owner): everything that edits music lives in its own wing, the **Studio** (`ui/Studio.kt`, `Sub.Studio`). It holds three tools as big cards: the song editor, the multi-track mix and the karaoke maker. The song menu now has ONE button, "Go to the studio", which opens the Studio with that song already chosen (the three separate buttons are gone from the song menu); the Home screen has a "Studio" row that opens it and asks which song. In the Studio you can change the song, and the tools open with it. Online-only songs are told to be saved to the phone first.
- Tests: `UiBehaviorTest` (the song menu has one Studio button and no old buttons; none without the callback; the Studio opens each tool; an online song gets the "save first" explanation).
- Honest limits: not run on a real phone; the karaoke maker keeps its own progress dialog and result.

## 0.93.0
- Request 127 (owner): more advanced editing tools, taken from song editors such as Audacity and WavePad. In the editor: "Reverse the part" (plays the selection backwards; again undoes it), "Remove silences" (shortens every quiet stretch, under -45 dB for 0.4 s, to 0.15 s and says how many it found), and in the effects part "Even out the volume" (a compressor: loud parts come down, the whole comes back up).
- Pure and tested (`core/.../audio/Silence.kt`, `EditPlan.reverse` + `Piece.rev`, `Fx.evenOut` in `Effects.kt`, `AdvancedEditTest`, 4 tests): reverse twice gives the original, cut and trim still read the right frames after a reverse, silences are found at the right seconds and shortened, the compressor narrows the gap between loud and quiet.
- The web version got its own editor in the store (see the store changelog 1.5.110).
- Not done, said plainly: editing VIDEO (cutting and joining films) needs a video encoder pipeline and is a project of its own, not part of this version. What does work today: the web editor opens a video file and edits its sound track.
- Honest limits: not run on a real phone; the compressor is a simple one-knob version (no attack / release setting); silence detection is by level only.

## 0.92.0
- Request 126 (owner), part 1: a multi-track timeline for remixes. The song menu has "Multi-track mix (remix)" (songs saved on the phone or from the phone's files). The screen shows lanes (tracks) on one timeline, a ruler and a red line (where playing starts); the song opens as the first track. Add other library songs on a new track, or on the chosen track at the red line (up to 8 tracks and 12 songs). Drag a block to move it, also onto another track (it snaps to the edges of other blocks, to the red line and to a twentieth of a second); drag the left or right edge to trim (and give back what was trimmed); drag empty space to scroll; zoom with - / + / Fit. Every block has its own volume and fades, "Move the block" steps (-1 s, -0.1, +0.1, +1 s) for fine work, Split at the red line, Copy after it and Remove; every track has a volume, M (mute) and S (only this track), and can be removed; the whole mix has a master volume and "as loud as is safe". Play previews the mix from the red line, Undo / Redo (50 steps) cover every change, and "Save the mix as a new song" mixes it into "Title (remix)" in the library. The original songs are never changed; temporary sound files are private, deleted on leaving.
- Pure and tested (`core/.../audio/MultiTrack.kt`, `MultiTrackTest`, 12 tests): `Clip`, `Track`, `MultiTrack` (immutable; add / move / trim / split / duplicate / remove, volumes, mute and solo, snapping), `MixRenderer` (per-block mix, clip fades, lane and master volume, soft limiter, normalize), `History<T>` (the undo list, now generic; `EditHistory` is its alias for plans). App: `ui/Remix.kt` (`RemixModel`, `RemixScreen`, the drawn timeline), `PlanPlayer.playRender` and `EditExporter.exportRender` (the preview and the export take any renderer).
- Honest limits: not run on a real phone (touch dragging, preview timing and the decoding are phone-only); each song is decoded to a temporary 44.1 kHz file (about 10 MB per minute), so a big mix needs free space; no tempo matching or automatic beat alignment between songs (do it by eye and ear, with the step buttons); no effects per track (use the song editor first); recording a voice is in the song editor, not in the mix.
- Tests: `MultiTrackTest`, `UiBehaviorTest.songMenuOffersTheMultiTrackMixWhenGivenAndItOpens`.

## 0.91.0
- Request 125 (owner): time stretch in the editor. In the effects part: a Speed slider (50 % to 200 %) showing the new length, and "Apply the speed change". The pitch stays the same. Because it changes the length, it first mixes everything so far (cuts, extra sounds, fades, volume, effects) into one temporary sound and stretches that; the song becomes that one sound, and Undo brings back the previous version (the earlier sounds are kept until the editor closes). Needs free space of about three times the song; it checks first; it can be cancelled by leaving the editor.
- Pure and tested (`core/.../audio/TimeStretch.kt`, `TimeStretchTest`, 4 tests): WSOLA, 46 ms pieces overlapped by half, each moved up to 10 ms to where its waves line up with the last piece; streams from a `PcmSource`. Tests: twice as slow gives twice the length and the same 440 Hz note and level; twice as fast gives half the length and the same note; no change gives the same sound; silence and empty are fine.
- Honest limits: quality is good between about 75 % and 133 % and gets "phasey" (a slight echo or flutter on drums and voices) at the extremes; very short songs and sounds with no clear beat or pitch may sound smeared; effects, fades and extra sounds are baked in when it is applied, so do the speed change before adding them if you still want to change them; not run on a real phone.

## 0.90.0
- Request 124 (owner): pitch change in the editor. A slider "Pitch" (-12 to +12 semitones, one octave each way) at the top of the effects part; the speed and the length stay the same. Pure and tested: `Fx.pitchSemis`, done in `FxProcessor` before the other effects by two cross-faded taps of a 60 ms delay line whose delay slides (a streaming pitch shifter: no extra length, same sound for any block size). `EffectsTest.pitchMovesTheNoteAndKeepsTheLength` (440 Hz up / down an octave doubles / halves the zero crossings, length unchanged) and `pitchStaysLoudAndSameForAnyBlockSize`.
- Honest limits: this simple method adds a slight warble on voices, more at large shifts (+-12), and sounds best within about 4 semitones; the whole song is delayed by about 30 ms when pitch is used (not heard); a high-quality shifter (phase vocoder) was not built; not run on a real phone, so how it sounds is not judged.

## 0.89.0
- Request 123 (owner): echo and reverb in the editor, and the other sound effects, in a separate part that can be shown or hidden. Editor section "5. Sound effects" (Save is now step 6) has a switch "Show the effects"; open, it offers Echo (amount, delay 100-800 ms, repeats), Reverb (amount, room size), Bass and Treble (-12 to +12 dB) and "Turn all effects off". Each slider applies when let go, goes into undo / redo and can be heard with Play before saving; when the part is closed and effects are on, a line says so. Settings has a new card "Song editor": a switch "Show sound effects in the editor" (`Prefs.editorEffects`, on by default); off hides the whole part for a simpler editor (effects already added to the song being edited stay in it).
- Pure and tested (`core/.../audio/Effects.kt`, `EffectsTest`, 6 tests): `Fx` (clamped values, all off by default), `FxProcessor` (bass and treble split, feedback echo, a small Schroeder reverb: four damped combs and two all-passes per side, the right side a little longer for width), keeps its state between blocks so any block size gives the same sound; `EditPlan.withFx`, `EditRenderer` applies it after the mix and before fades and volume, so the preview, the picture and the saved file all have it.
- Not built: a multi-track timeline (pitch change came in 0.90.0, time stretch in 0.91.0). Honest limits: the echo and the reverb stop where the song ends (no tail), the effects are on the whole song (not a selected part), not run on a real phone (the maths is tested, the sound taste is not).

## 0.88.0
- Request 122, part 2: add sound on top of the song. The editor now has "4. Add sound on top": (a) "Record my voice from the white line" records the microphone (mono 44.1 kHz) while the song plays from the white line, so you sing along; stopping (or the end of the song) adds the recording as a layer called "My voice"; (b) "Add a song underneath" mixes another library song starting at the white line (6 dB quieter to begin with). Each layer has a volume slider (-24 to +12 dB), small time moves (-0.5 s, -0.05, +0.05, +0.5 s) to line up a voice that sounds late or early (phones differ: the microphone and the speaker each add a small delay, so it cannot be fixed automatically), and Remove. Layers are mixed with the song in the same renderer as the preview and the export (soft limiter, no hard clipping), move with the sound when parts are cut or trimmed, and the picture shows the mix.
- Privacy and security: RECORD_AUDIO was added to the manifest with a comment, but it is asked only when the person taps "Start recording" (a plain-words box first: use headphones, the recording stays on the phone, is never sent anywhere and is deleted when the editor closes unless saved); the permission is also listed in Settings, Permissions (Microphone: what it is for, and a button to the phone's app settings); `uses-feature microphone required=false` so phones without one can still install. The recording is a private temp file in the app cache (`edit/MicRecorder.kt`), also swept when the app starts; there is no network code in the editor. Nothing can be recorded in the background: the recorder stops when the editor closes.
- Pure and tested: `EditPlan.withLayer` (+ tests: layers changed and removed, a layer that starts before the song, gain). UI test: `permissionsListShowsTheMicrophoneRowWithItsReason`.
- Honest limits: not run on a real phone (the microphone, the AudioRecord / AudioTrack timing and the headphone advice cannot be tested in CI); without headphones the microphone also hears the speaker; the voice is recorded as it is (no noise removal, echo or tuning); some phones pause the microphone while another app uses it.

## 0.87.0
- Request 122 (owner): a song-editing screen with a picture of the sound. Survey of what other apps offer (BandLab, Audacity / WavePad, GarageBand, Smule, ringtone makers): trim, cut out a part, split, paste / join songs, fade in / out, volume and normalize, undo / redo, play before saving (all built now); extra layers (another song under it) and recording your own singing from the microphone over the song (next version, 0.88.0, because the microphone permission and the timing need their own care); not built: effects such as echo, reverb and pitch (little value for the family use, more to test), multi-track timeline (too heavy for a phone screen).
- Where: the song menu (library ⋮) has "Edit the song" for songs saved on the phone or from the phone's own files. The editor (`ui/Editor.kt`, `Sub.Editor`) shows the sound as a picture (it redraws after every change), two round handles to choose a part (drag them, or use the Start / End rows: -1 s, -0.1, +0.1, +1 s and "Start = here" / "End = here"), a white line (the playhead; tap the picture to move it), Play and Play chosen part, then: keep only the chosen part, remove the chosen part, add another song at the end, undo and redo (50 steps), fade in and fade out (0-10 s, never more than half the song), volume (-12 to +12 dB) and "make it as loud as is safe", and Save: a new song "Title (edited)", or two songs "(part 1)" and "(part 2)" cut at the white line. The original file is never changed; leaving with unsaved changes asks first.
- How (pure, tested in `core/.../audio/`): `EditPlan` keeps what was done as a list of kept pieces of the source sounds plus fades, volume and layers (every edit makes a new plan, so undo is keeping the old one; cut and trim move layers with the sound), `EditRenderer` plays a plan into blocks (also used for the preview and the export; soft limiter above 90 %, so mixing never clips hard), `Waveform` draws the plan's real sound, `LinearResampler` brings other sample rates to 44.1 kHz, `EditHistory` is undo / redo, `PcmSource` / `ArrayPcmSource` read sound at any position.
- App (`app/.../edit/`): `PcmDecoder` decodes any song the phone can play to 44.1 kHz stereo 16-bit in a temporary file in the app's private cache (limit 15 minutes, checks free space first, deleted when you leave the editor and at app start), `FilePcm` reads it at any position, `PlanPlayer` previews the plan through an AudioTrack from the playhead, `EditExporter` writes the new .m4a (AAC 160 kbps) into the private `edits` folder (swept like the karaoke folder).
- Performance and privacy: memory use is a few blocks (never the whole song), decode and export run off the main thread and can be cancelled, the picture is redrawn in the background (480 bars). Nothing is sent anywhere, no new permission, no network, the temporary sound is private to the app. The player is paused when the editor opens.
- Honest limits: not run on a real phone (CI cannot decode audio): the editing rules, the mixing and the resampling are covered by tests, the MediaCodec decode / encode and the AudioTrack preview are not; a join at the end has a hard cut (no crossfade); the picture shows the final sound after fades and volume; the work stops if the app is closed while saving.
- Tests: `EditPlanTest` (19: source reproduction, trim, cut, split, join / insert, exact fades, gain, layers and how they move, render from the middle, stop, soft limit, normalize, undo / redo, waveform, resampler), `UiBehaviorTest.songMenuOffersTheEditorOnlyWhenGivenAndItOpens`, `songMenuHasNoEditorWithoutTheCallback`, `waveformDescribesTheChosenPartForScreenReaders`, `editTimeShowsMinutesSecondsAndTenths`.

## 0.86.0
- 0.85.0 (the words screen) failed two of its own new UI tests (a button label has an emoji in front, the test matched the exact text), so it was never released; it ships in this version, test fixed.
- Request 121 (owner), part 1: make a karaoke version of a song. Feasibility study: (a) the simple trick (left minus right) removes the centred voice but also the bass and the kick and makes the song mono; (b) AI separation (Spleeter / Demucs through ONNX or TFLite) is much cleaner but needs a 30-300 MB model download, a runtime of tens of MB and minutes of phone CPU per song, and could not be tried or tested here, so it was not built; (c) built: a frequency-domain centre cut. Each short slice of the sound (2048 samples, 50 % overlap) is transformed, left and right are compared bin by bin, and the bins where they agree (the centred voice) between 200 Hz and 6.5 kHz are turned down with a smooth mask, while sounds panned to a side, the bass and kick below 100 Hz and the cymbals above 9.5 kHz stay (`core/.../audio/CenterCut.kt`, `Fft.kt`, streaming, pure, any block size; `CenterCutTest`: voice -20 dB or more, side instruments within 1.5 dB, bass within 1 dB, no leakage, same sound for any block size, mono detection, silence).
- App: `library/KaraokeMaker.kt` decodes any song file the phone can play (MediaExtractor + MediaCodec), runs the cut in streaming fashion and encodes AAC 160 kbps into an .m4a (MediaCodec + MediaMuxer) in the app's private `karaoke` folder; it checks for a mono song after 15 seconds and stops with a clear message; Cancel deletes the half file. The song menu (library ⋮) has "Make a karaoke version" for songs saved on the phone or from the phone's own files (online-only songs say to save first); the result is a new library song "Title (Karaoke)" (a phone-file entry, auto-tagged Karaoke) that plays, queues and sings along like any other (`ui/Karaoke.kt` progress dialog, `makeKaraoke` in `Root.kt`). Karaoke files of songs that were removed are swept when the app starts.
- Honest limits: a voice mixed to one side or in mono cannot be removed; the voice's reverb stays as a faint echo; a centred snare or lead guitar in the voice range is reduced too; the quality depends on the song (best on older stereo studio recordings); the work stops if the app is closed or the screen is rotated while it runs; it was not run on a real phone (CI cannot decode audio), only the signal processing is covered by tests.
- Tests: `CenterCutTest` (8), `UiBehaviorTest.karaokeProgressDialogShowsPercentAndCancels`, `songMenuOffersKaraokeOnlyForSongsWithAFile`, `songMenuTellsToSaveFirstWhenThereIsNoFile`.

## 0.85.0
- Request 121 (owner), part 2: find the words of a song automatically and show only the words on a screen of their own. The player's Lyrics chip now opens `ui/WordsScreen.kt` (`Sub.Words`): the first time it asks once (it uses the same switch as the synced lyrics: the song's name and artist go to lrclib.net, nothing else), then it looks the song up (`lyrics/PlainLyrics.kt`): the name is cleaned and tried as "title + artist" in the likely orders ("Artist - Title" both ways, no "(Official Video)", "(karaoke)" or "feat."), then as a free-text search; words already on the phone from the synced lyrics need no network; answers are cached (an empty file = none found, a network problem is never cached). The screen shows only the words (big, selectable, Copy), a box with the name that was guessed so a wrong guess can be fixed and searched again, and a web search button (the old behaviour of the chip).
- Pure rules in `core/.../lyrics/LyricsLookup.kt` (+ `LyricsLookupTest.kt`) and `Lrc.plainFromJson / plainFromSynced / tidy / searchUrl` (`LrcTest` and the new tests cover them).
- Honest limits: the free service does not have every song (Hebrew coverage is patchy); other lyrics sites are not scraped (their terms forbid it); not verified on a real phone.
- Tests: `LyricsLookupTest`, `UiBehaviorTest.wordsScreenAsksFirstThenShowsOnlyTheWords`, `wordsScreenOffersASecondSearchWhenNothingIsFound`.

## 0.84.1
- Build fix: `Tour.kt` was missing the `rememberSaveable` import (0.84.0 did not compile and was never released); its content ships in this version.

## 0.84.0
- Request 120, stages D and E. Stage E: (c) the first-run welcome is now a three-step tour with Next / Back (the old text, the player, the look; `ui/Tour.kt` `WelcomeTour`, test `welcomeTourWalksThreeStepsAndFinishes`). Already in the app, so not rebuilt: sharing a playlist (Playlist menu, Share: the songs as text/link, `PlaylistShare`), sharing the playing song as a picture card (player chip), the Continue card on Home. Not done: a "Continue" button on the home-screen widgets (it needs a widget callback that can only be tried on a real phone; the widgets already open the app on a tap). Stage D: (a) Home shelves under the Home tiles (not in Easy mode): Recently played, Most played this week (from the play log, at least two plays in seven days) and Daily mixes (one per biggest tag with at least five songs, the order changes each day); a tap plays (`core/.../library/HomeShelves.kt` + `HomeShelvesTest.kt`, `ui/Shelves.kt`, `HomeScreen.shelves`, `homeShelves` in `Root.kt`). (b) Artist page: the new "Artist" chip on the player opens the person's songs by that artist (play all, shuffle, tap a song), a "More on YouTube" search and similar artists and styles (`ui/Artist.kt`, `Sub.Artist`).
- Tests: `HomeShelvesTest`, `UiBehaviorTest.shelfRowShowsCardsAndTapsPlay`, `emptyShelfDrawsNothing`, `artistPagePlaysTheSongsAndOffersMoreOnYouTube`.
- Limits: not verified on a real phone.

## 0.83.0
- Request 120, stages B and C. Stage C: (d) "Song radio" chip on the player: turns Pick-the-next-song on and queues eight songs like the one playing (`songRadio` in `Root.kt`, same search phrases as the switch). (e) Smarter autoplay: `AutoNext.pick(..., recentArtists)` prefers an artist other than the last three (never leaves the music empty); `AutoNextTest.pickPrefersAnArtistOtherThanTheRecentOnes`. (f) Already existing, so unchanged: fade between songs (Settings, Playback) and the bedtime timer's gradual fade (Sleep). Stage B: (a) Mini player: swipe it sideways for the next / previous song (same rule as the player card, `swipeSongs`; `MiniPlayer.onPrevious`). (b) "Up next" on the full player: the next three songs of the queue with their artist, tap one to jump to it (`UpNextList`, `ui/NowPlaying.kt`); the Queue chip still opens the whole list to reorder by dragging. (c) Long-press on a song row: already starts the multi-select bar (queue, playlist, tag, folder), so no second menu was added; the row's ⋮ menu stays.
- Tests: `UiBehaviorTest.upNextListShowsTheNextSongsAndJumps`, `upNextListIsEmptyWhenThereIsNothingNext`.
- Limits: not verified on a real phone.

## 0.82.0
- Request 120 (owner: build all the ideas, one after the other), stage A: a narrower, icon-based look. Settings -> "Buttons": "Icons and names" (default) or "Icons only" (`Prefs.density`, `LiveLook.compact`). In icons-only mode the bottom bar and the player's action chips show only icons (names stay as accessibility descriptions) and the Home tiles are shorter. A small "Aa" button is always at the top (`PeekButton`, next to the crumbs): one tap shows the names for four seconds with a grow/fade animation, then they go away again by themselves (`LiveLook.peek`, timer in `Root.kt`). Settings theme choice: four long options now sit two per line (`ChoiceRow`).
- Tests: `UiBehaviorTest.peekButtonShowsNamesOnlyInIconsOnlyMode`.
- Limits: not verified on a real phone; only the bar, the player chips and the Home tiles change in icons-only mode in this stage.

## 0.81.0
- Request 119, phase 4 (Storage): each cleanup suggestion had three full-width buttons stacked under it; now they sit in one wrapping row (`StorageScreen.kt`, `SuggestionCard`), so the list is much shorter. Reviewed from the CI screenshots without change: Home, Playlists, Settings, History, Schedule, Smart search, Listening, YouTube search.
- Limits: not verified on a real phone.

## 0.80.0
- Request 119, phase 4 (player, continued): the "More options" fold and the radio player now use small chips in a wrapping row (speed, driving, screen-off look, sleep, open on YouTube, send nearby) instead of one full-width button each (`NowPlaying.kt`); the "Show video" toggle is a small chip. Radio screen is much shorter (three tall buttons became one row).
- Limits: not verified on a real phone; the CI screenshots show the layout.

## 0.79.0
- Request 119, phase 4 (first screen fixes): Library header: the back button no longer touches the Tags/Folders buttons (spacing between the two header rows, `Library.kt`). The rest of the screen-by-screen review (radio hint vs "Playing", button sizes) continues.
- Limits: not verified on a real phone.

## 0.78.0
- Request 119, phase 3 (player): the full player had a tall stack of full-width buttons. Now Queue, Lyrics, Sing, Similar, Voice, Save, Share and Share-card are `PlayerChip`s in a `FlowRow` (`ui/NowPlaying.kt`); then the lyrics, suggestions and "Keep the music going" cards; speed, driving, dark, sleep, volume, open on YouTube and send nearby are in a collapsible "More options" (`player_more`, remembered while the screen lives; radio shows it open). Mini player (`ui/Radio.kt`): a next button when a song has a next one, and a thin progress line (`Root.kt` position loop now also runs while a song plays).
- Limits: not verified on a real phone; the CI screenshots show the layout.

## 0.77.0
- Request 118, phase 2 (navigation): the bottom bar was Home / Settings / Guide / About, so the screens people use most were two taps deep. Now: Home, 🔎 Search, 🎵 Library, 🗂 Playlists, ⋯ More (`Root.kt`, `goMain`); More opens Settings, which has Guide and About buttons at the top (`SettingsScreen.onGuide/onAbout`). The Home tiles, breadcrumbs, back button, shortcuts, voice and share routes are unchanged (they still set `tab`/`sub`). Tapping the tab you are already on does nothing (no duplicate crumbs).
- Limits: not verified on a real phone; the next phases (player and mini player, then a screen-by-screen review with the CI screenshots) follow.

## 0.76.0
- Request 118 (owner, first part; screenshot of the search screen): (a) The big gap on the search screen: the "Look first in" row held a "🔥 Most popular first" chip that got squeezed into a tall one-letter-wide sliver (seen in the CI screenshot `youtube_he_dark`), making the row very tall with the chips centred in it. It is now a `FlowRow` that wraps. (b) Links from YouTube Kids (`youtubekids.com`) are read like the others (`YouTubeLink`); YouTube Music was already read and searched (the search uses YouTube Music songs first, then videos; YouTube Kids has no search to use). (c) "Open with" / sharing: new `VIEW` intent filters for YouTube, YouTube Music, YouTube Kids and youtu.be video links (`AndroidManifest.xml`, `MainActivity.sharedText`) next to the existing share target; Settings has "YouTube links" with a button to Android's "Open by default" page (Android 12+ lists an app for web links only after the person adds the addresses there). (d) "Keep the music going" at the bottom of the full player: `core/.../queue/NextLists.kt` (+ `NextListsTest.kt`) picks the person's playlists that share the artist or tags with the song playing and the time-of-day mix; `NextListsRow` (`ui/Queue.kt`) shows them as cards, one tap adds the songs to the queue. (e) Playlists screen: the seven full-width buttons are now tidy pairs (`Duo` in `ui/Plus.kt`), one under the other when the text is big or the phone narrow.
- Tests: `NextListsTest`, `YouTubeLinkTest` (Kids), `UiBehaviorTest.nextListsRowAddsAPlaylistToTheQueue`.
- Still to do from the same request (planned as the next versions, screen by screen): a full UX pass on every screen. Not verified on a real phone.

## 0.75.0
- Request 117 (owner): a Settings switch to stop asking the station's site, and then hide the artist and song. Settings -> "Radio: the song now playing" -> "Show the song, artist and programme on radio" (`Prefs.radioInfo`, default on; `SettingsStore.radioInfo` has a default so test fakes need no change). Off: `PlayerController.watchFallback` stops (no request to kan.org.il / glz.co.il), `refreshRadioInfo()` clears the answer at once, and the player, mini player, Radio list and widget show no song, artist, programme or "not sending the song name" hint (`PlayerUi.radioInfo`, `PlaybackService.pushWidget`).
- Limit: the system notification and lock screen still show whatever title the stream itself puts in its metadata (the streams we tried send none); not verified on a real phone.

## 0.74.0
- Request 116 (owner): the stations send no song names, try a fallback (Media Forest). Checked with the CI probe `scripts/probe-radio-meta.mjs` (workflow "Radio now-playing probe", read its log): (a) all four reachable Israeli streams (Galgalatz, Galei Tzahal, Kan Gimel, 99FM backup) support ICY metadata but send an EMPTY `StreamTitle` for 2 minutes of listening, so there is nothing to read from the stream; (b) Media Forest has no usable public now-playing source (`mediaforest.biz` serves a wrong TLS certificate, the group site is a company page; they monitor plays, they do not publish them). (c) What does exist: Kan's own site answers `kan.org.il/api/arc-cloud/get-live-track-data?channelId=N` (title + artists + programme; Gimel is 9, Kan 88 is 4; HTTP 204 when nothing is identified) and Galgalatz's site publishes its programme schedule (`glz.co.il/umbraco/api/playerv2/LiveSchedule?rootId=1051`, no songs).
- Built: `core/.../radio/RadioFallback.kt` (+ `RadioFallbackTest.kt`: addresses per station, reading the answers, ignoring old answers), `radio/RadioSite.kt` (one GET), `PlayerController.watchFallback` (asks every 20 s only while that station plays; the stream's own title wins when it has one), `PlayerUi.liveProgram`. Kan Gimel shows "🎵 song" + artist (+ "📻 programme"); Galgalatz shows "📻 programme"; other stations are unchanged ("The station is not sending the song name right now"). No Settings switch yet; the only request is a plain GET to the station's own site while it plays.
- Not covered: Galei Tzahal and 99FM (no known source; 99FM's site did not answer from CI). Note from the probe: the main 99FM stream address `eco-live.mediacast.co.il` has an EXPIRED TLS certificate (the app falls back to the second address). These are the broadcasters' unofficial site addresses and can change without notice.
- Limits: not verified on a real phone; Gimel returned a song only some of the time during the probe (204 in between).

## 0.73.0
- Request 115 (owner): show the artist and song a radio station is playing now. Radio streams carry this as in-stream metadata (ICY "StreamTitle" for Shoutcast/Icecast streams, timed ID3 for HLS), which Media3 already exposes as the player's media metadata, so no network or server is added. Before, the raw text was one line (and was not cleaned); now `core/.../radio/RadioNow.kt` (+ `RadioNowTest.kt`) cleans it (removes `StreamTitle=` and quotes, ignores the station name, adverts, "unknown", links) and splits "Artist - Song" (or uses the ID3 artist), `PlayerUi.liveArtist/liveSong` carry it, the full player shows "🎵 Song" with the artist under it (and "The station is not sending the song name right now" when there is nothing), and the mini player, Radio list, notification and widgets use the cleaned line.
- Tests: `RadioNowTest`.
- Limits: only what the station sends; many stations send nothing or only their own name (the line then says so). The split assumes "Artist - Song" (the usual order). Not verified on a real phone or with real stations.

## 0.72.0
- Request 114 (owner): (a) The search screen could not be scrolled to the bottom while its top part (box, buttons, chips) was open, because only the small results area scrolled. Now the top part is the first item of the results list (`item(key = "top")` in `ui/YouTubeScreen.kt`), so the whole screen scrolls to the last result; the ⌃ arrow still folds the top part, but it no longer folds by itself while scrolling. (b) Search and add to the queue while a song plays: every result row has a quick ➕ (`canQueue`, shown only when a song is loaded) and the queue window has "🔎 Search and add songs" (`PlayerActions.addSongs`), which opens the search; the queue window already reorders by dragging.
- Tests: `UiBehaviorTest.searchRowHasAQuickAddToQueueWhileSomethingPlays`; the year test now scrolls to the row.
- Limits: not verified on a real phone.

## 0.71.0
- Request 113 (owner): import a playlist from Spotify. Spotify has no export button in its app, so the import reads what Spotify and its free tools do give: the "Download your data" JSON (`Playlist1.json`), an Exportify CSV, or plain text (one song per line, "Artist - Title" or just the title). New screen Playlists -> "🎧 Import a playlist" (`ui/ImportScreen.kt`): choose a file (system file picker in `MainActivity`) or paste text, read the list (if the file holds several playlists, pick one), look every song up on YouTube (4 at a time, with progress and a Stop button), see what was found (a ⚠ marks a doubtful match, untick wrong ones; songs not found are listed), name it and make a normal playlist (same path as Smart search, `makeSmart`).
- Core: `core/.../playlist/ImportList.kt` (parser for JSON / CSV / text, a small JSON reader, `pick` = best result by title and artist words, penalising covers, karaoke, remixes unless asked for; at most 300 songs) + `ImportListTest.kt`.
- Limits: matching is by words, so a rare song can match the wrong upload (that is why doubtful ones are marked); the YouTube lookups and the file picker were not verified on a real phone; Spotify links (a playlist address) are not read because that needs Spotify's servers.

## 0.70.0
- Request 112 (owner): search by popularity. (a) "🔥 Most popular first" in the search options: new searches come sorted by views, and the choice is remembered (`Prefs.searchPopularFirst`). (b) The sort "Most viewed" is now "Most popular (views)". (c) A popularity row under the year row filters the results to those with at least 10K, 100K, 1M or 10M views (`SearchRules.popularEnough`, `POPULAR_STEPS`); popular results show 🔥 (1M+) or 🔥🔥 (10M+) next to the view count (`SearchRules.level/flames`). Music-song results come without a view count, so sorting by popularity, the popularity filter or "Read the years" reads views and the year together from the video pages (`YouTube.details`, four at a time, at most 60 per search).
- Tests: `SearchRulesTest.popularityLevelsFlamesAndFilter`, `UiBehaviorTest.pastedLinkShowsOneSongWithPlayQueueAndYearFilter` extended.
- Limits: views come from YouTube's page, one request per result whose count is unknown; while a minimum is set, results with an unknown count are hidden until read. Not verified on a real phone.
## 0.69.0
- Request 111 (owner): (a) Work with a copied YouTube link. The YouTube screen has "Paste a YouTube link" (reads the clipboard when you press it) and, when a link is already copied, a card "A YouTube link is copied - tap to use it". A link (typed, pasted or from the clipboard) is shown as one song card with Play now, Add to queue and "More: playlist, save, similar songs..." (the usual song menu: play next, add to a playlist, save to the phone, other versions, similar songs, share). (b) Search by year added: a year row under the sort chips ("All years", then the years found in the results, newest first; `SearchRules.years/inYear`) and "Read the years" which reads the missing dates (music-song results come without one) from the video pages; picking a year filters the results to that year.
- Tests: `SearchRulesTest.yearFilterAndYearChips`, `UiBehaviorTest.pastedLinkShowsOneSongWithPlayQueueAndYearFilter`.
- Limits: video links only (a link to a whole YouTube playlist or channel is not read); the clipboard card appears when the screen is shown or the app returns to the front and Android may show its own "pasted from clipboard" note; a year filter hides results whose date is not known until "Read the years" has finished. Not verified on a real phone.
## 0.68.0
- Request 110 (owner): (a) Choose what the search looks in first: under the search button, "Look first in: 🎵 Songs / 🎬 Videos" (`Prefs.searchVideosFirst`; `SearchSession` puts the chosen kind first in the merged list; changing it repeats the search). (b) "Show more results" now stays after every search and after every press: it brings the next page of songs and videos, and when YouTube has no further page it widens the search with another word (official, live, lyrics, audio, hits, mix) so pressing again keeps bringing results; when a press adds nothing the app says so and the button stays.
- Test: `UiBehaviorTest.searchShowsTheYearAndAMoreResultsButton` extended (two presses, the order switch).
- Limits: widened pages are other searches, so some results are only loosely related; at most six widenings, then "No more results right now". Not verified against live YouTube.
## 0.67.0
- Request 109 (owner): "Pick the next song for me". A switch on the full player (🎲): while it is on and the song that plays is the last in the queue, the app searches one similar song (same artist, similar artists, style, mood, topic or language, picked at random from `AutoNext.phrases`, never karaoke or instrumental versions) and adds it to the queue, so similar songs keep playing. The choice (`AutoNext.pick`) skips the last 40 played songs and any song with the same title (re-uploads), keeps to normal song lengths (1-20 minutes) and is random among the first six results. The switch is remembered (`Prefs.autoNext`). Offline or blocked: nothing is added and it tries again at the next song.
- Tests: `AutoNextTest`, `UiBehaviorTest.autoNextSwitchTogglesAndShowsItsState` (the full player itself never goes idle in a unit test because of its endless animations).
- Limits: the similar song comes from a YouTube search on the song's artist/style words, so it is "similar" by words, not by sound; only on the full player for now (not in the driving screen). Not verified on a real phone.
## 0.66.0
- Request 108 (owner): (a) Search showed only the first ~25 results. Now the YouTube screen has "Show more results": it reads the next page of songs and videos (`YouTube.SearchSession.more()`, new ones appended, nothing repeated, `SearchRules.fresh`). (b) Videos were never shown: the search asked for music songs and used plain videos only when no song matched at all. A search now asks for both and merges them, songs first then videos (`SearchSession.first()`, `SearchRules.merge`). (c) Every result shows the year it was added to YouTube (`SearchRules.year`; was a full date and often missing), and the two date sorts are named "Newest / Oldest (year added)". Music-song results come without a date, so choosing a date sort reads the missing dates from the video pages, four at a time, with a "Reading the year…" note (`YouTube.uploadedMs`).
- Tests: `SearchRulesTest.yearMergeAndFreshForVideosAndPaging`, `UiBehaviorTest.searchShowsTheYearAndAMoreResultsButton`.
- Limits: reading missing dates costs one request per video (at most 60 per sort); YouTube's own pages decide how many results exist, so "more" ends when it has no next page. Not verified against live YouTube from the build machine.

## 0.65.0
- Request 107 (owner, 2026-12-09): let ClockWise show what plays, without a notification-listener permission (Google Play Protect blocks side-loaded apps that declare one).
  - `integration/NowPlaying.kt`: a dangerous permission `com.ohadsam.osmusic.permission.READ_NOW_PLAYING` and a read-only `NowPlayingProvider` (authority `com.ohadsam.osmusic.public`) whose `call("session")` hands the media-session token to a caller that holds the permission. `PlaybackService` publishes/clears the token.
  - Contract documented in `docs/CLOCKWISE_INTEGRATION.md`. Not verified on a real phone.
## 0.64.0
- Request 106 (owner): (a) the player widgets (small and big) have a small ✕ next to the song title: it stops the music, clears the queue, empties the widget and removes the Continue card (`TransportAction` cmd `close`). (b) In the suggestion "View and choose songs" screen every song shows its small picture like normal search results (`Thumb` + `thumbSize()`, falling back to the YouTube picture of the video id). (c) ✕ buttons to close/remove what plays: the mini player's old ■ is now ✕ (still "Stop and close the player"), the full player has a ✕ at the top, the Home Continue card has a ✕ (forgets what to continue), and the Home History row has a ✕ that asks, then clears the play and search history (the History screen already had Clear play history / Clear searches and a ✕ per entry).
- Test: `UiBehaviorTest.nowPlayingAndContinueCanBeClosedWithAnX`.
- Limits: the widget ✕ clears the queue (nothing left to resume), as asked "remove it from the widget"; not verified on a real phone.
## 0.63.0
- Request 105 (owner): a smart song repository, whole-playlist saving and a smarter playlist delete.
  - One file per recording. Saving a song first asks `SongRepo.plan` (`core/.../library/SongRepo.kt`): already saved = nothing; the same recording already on the phone under another video id (same title and artist, length within 6 s) = only a link (`songs/<id>.alias` holds the owner's id, no download); otherwise a download. After a download the file is hashed (SHA-256, only against files of exactly the same size) and, if the bytes already exist, the new file is dropped and linked (`Saves.sameBytes`). The link address of a song is its video id, so the same link can never be saved twice.
  - Deleting a saved copy goes through `Saves.release`: the file goes only when no other song uses it; if others do, it is handed to one of them (renamed) and the rest are re-pointed. Removing songs, deleting a copy and archiving all use it; the storage screen counts a shared file once (`Cleanup.used/count`). `Saves.scan` understands links and never removes a file somebody still uses.
  - Playlist screen: "Save all N missing songs to the phone" saves (or links) every missing song, tags them with the automatic tagger and files them by the artist rule (`SongRepo.classify`); the songs stay members of the list.
  - Deleting a playlist now asks, when some of its songs are in no other playlist (favourites excluded): "Delete the list and those N songs" (the songs and their saved copies, shared files kept while used) or "Delete the list only".
- Tests: `SongRepoTest` (plan, release, exclusive, missing, classify, shared space), `UiBehaviorTest.playlistOffersSavingAllAndDeletingItsSongs`.
- Limits: a saved song of a different upload is detected by title, artist and length, so two genuinely different recordings with the same title, artist and length are linked; two downloads running at the very same moment can still both download once (the hash check then links them). Undo after "delete the list and songs" restores the songs but not the list or the saved files. Not verified on a real phone.
## 0.62.0
- Request 104 (owner): (a) tapping any of the four widgets (player, big player, library, radio) now opens the app; before, only the buttons worked. (b) The big player widget has a 🎵 button that opens the app on the Playlists list, where each playlist has play and shuffle. This reuses the shortcut route (`com.ohadsam.osmusic.SHORTCUT`, `to=playlists`, added to the allowed places in `MainActivity` and handled in `Root.kt`).
- Request 103 follow-up: adding the chosen songs to an existing playlist was already in "View and choose songs" ("Add N chosen to a playlist", opens the playlist picker) and in smart search; with the buttons folded away (0.61.1) it is one tap on "Show the buttons".
- Limits: a Glance widget cannot show a dropdown, so the playlist pick happens inside the app. Not verified on a real phone.
## 0.61.1
- Request 103 (owner screenshot): in "View and choose songs" the buttons under the list took too much of the screen. A "Hide the buttons" / "Show the buttons (N chosen)" toggle folds them away so the song list gets the whole screen (state survives rotation). Test extended in `UiBehaviorTest`.
## 0.61.0
- Request 102: the app detects a new version by itself and offers it. `ui/UpdatePrompt.kt` is a dialog ("A new version is ready: X", Install now / Later) shown on Home when the daily check (now also run each time the app comes back to the screen, still at most once a day, only if "Check automatically" is on) finds a newer version. Install now runs the same download, SHA-256 check and Android installer as Settings, and asks to allow installing (Android's unknown-sources screen) first when needed. Later is remembered per version (`Prefs.updateLater`), so it asks again only for a newer one; the Home banner and Settings keep working.
- Limits: Android always asks for the final confirmation; an install cannot be silent. Not verified on a real phone.
## 0.60.0
- Request 101: (a) Suggested playlists / songs (Home > Suggestions) now have "View and choose songs": the songs of the card with a tick box each (all ticked at first), select all / none, play from any row, "Find more songs in the same style" (other search words on every press plus a similar-style search; new songs arrive ticked), and play, add to a playlist or save as a new playlist with ONLY the chosen songs (`FeedCard.moreQueries`, tested). (b) Random play everywhere a list shows: a Shuffle button on every row of the Playlists screen, on each suggestion card, in its song review, and in the smart-search / wizard result list (the playlist screen already had one).
- Limits: "more songs" are ordinary YouTube searches; shuffle of a suggestion plays this shuffled order once (it is not remembered for "Continue").

## 0.59.0
- Batch 3 follow-up (request 100): (5) drag in the play queue: each row has a ☰ handle; drag it up or down and the song moves by the number of rows you passed (`QueueRules.dragDelta`, tested). The old up / down buttons became TalkBack custom actions on the row ("Move up" / "Move down"), so nothing is lost for screen-reader users. (4) Continue the whole playlist: when you play a playlist the app remembers it; the Home "Continue" card then shows the playlist's name and, if the song you stopped on belongs to it, brings back the whole list (songs still in the library) from that song and second (`core/.../queue/ResumeList.kt`, tested).
- Limits: a shuffled playlist continues in its saved order, not the shuffled one; the dragged row moves when you lift the finger, not live.

## 0.58.0
- Batch 3, step 3 (request 99): (7) Easy mode: Settings > Easy mode makes Home show only six big buttons (Radio, My songs, Playlists, Suggestions, YouTube, Driving) and hides the rest; the resume and holiday cards stay. (17) Sing along: the player has a new "Sing along (big lyrics)" button that opens the synced lyrics full screen - the sung line huge (five sizes with A- / A+), the next line dim, the screen stays on; without synced lyrics it offers a karaoke-version search. The similar-things chips now include "Karaoke version" and "Without vocals" for the song that plays.
- Limits: synced lyrics come from lrclib.net and exist for popular songs only (opt-in, unverified live from the build machine); karaoke / instrumental searches are plain YouTube searches, so the result quality varies.

## 0.57.0
- Batch 3, step 2 (request 99): everyday comfort. (6) Undo: removing songs from the library or a playlist and deleting a playlist now show an "Undo" bar for a few seconds (the whole library is put back; a saved copy already deleted from the phone stays deleted). (5) The play queue can be saved as a playlist in one tap (Queue > Save the queue as a playlist; only YouTube songs are kept); moving songs stays with the up / down buttons (works with TalkBack and big fingers) - no drag, on purpose. (3) The global search (Home magnifier) now has a one-tap "Search YouTube for ..." row and the similar-things chips, so one box reaches the library, playlists, history, actions and YouTube. (4) "Continue where I stopped" already existed (song, radio, position); the Home card now also shows the time you stopped at.
- Limits: undo restores the whole library, so changes made during the few seconds are undone too; no drag-and-drop.

## 0.56.0
- Batch 3, step 1 (request 99): driving mode v2 and accessibility. Driving: previous / play / next stay huge; new big buttons for back 10 s, forward 30 s, save (heart) and shuffle; swiping the song name sideways skips; two round switches at the top - keep the screen on (default on) and dim the screen for night driving (both remembered); in landscape the song is on one side and the buttons on the other; haptic tick on every press. Settings > Text size and contrast: four text sizes (A to A+++, on top of the phone's own font size) and a strong black-and-white contrast mode, applied to the whole app at once (`core/.../access/TextScale.kt`, tested).
- Limits: the dim level is fixed (12%); swipe is left = next, right = previous in every language; text above 1.3x can make some older screens scroll more. Safety is the driver's call; not testable without a phone.

## 0.55.0
- Upgrade batch 2, step 4/4 (request 98, item 1): send a song or a playlist to a nearby phone that has the app. Buttons: the player ("Send to a nearby phone"), the menu of a search result, and the playlist menu. The song or playlist becomes a small `.osmlist` file (the same text format as the playlist message, cleaned and capped on arrival) and goes to the system share sheet, where the person picks Bluetooth or Quick Share (the successor of Android Beam; phones that support it start it with an NFC tap). On the receiving phone the file opens in SoundLikeIt (share sheet, or tapping the file), or use "Receive from another phone" on the Playlists screen; a playlist is added to the library and a single song arrives as a playlist of one.
- Honest limits: Android Beam (direct NFC file push) was removed by Google in Android 10, so there is no app-controlled NFC send; the NFC tap works only through Quick Share when both phones have it on. Only YouTube songs can be sent (phone files are not). The receiving phone needs this version of the app and internet to play. Not testable without two phones.

## 0.54.0 (released together with 0.55.0)
- Upgrade batch 2, step 3/4 (request 98, item 3): the playlist wizard (Playlists > wizard) already asked for subject, artist, audience, language (Hebrew / foreign / any = mixed), mood, era and how many songs, then showed a review list where songs can be ticked, filtered and refined ("search deeper"), played, added to a playlist or saved as new. Now also: several subjects at once (comma, plus or new line; each gets its own searches), "Find more songs" (different search words on every press; new songs are added and ticked), and "Play now (once)" to hear the list without saving it. A saved playlist is edited in the normal playlist screen (add, remove, reorder).
- Limits: all filters stay optional; the quality of the result is the quality of YouTube search.

## 0.53.0
- Upgrade batch 2, step 2/4 (request 98, item 4): the Suggestions menu. Home has a new "Suggestions" card. It shows six cards, each a set of new songs or an automatic playlist: your most played artist (and artists like them), your favourite style or mood, the moment (a holiday, Shabbat, late night) and a few surprises from the ready-made topics. The cards are chosen by `core/.../suggest/SuggestFeed.kt` (tested) and change every 6 hours by themselves; "Find new suggestions" asks for different ones at once. Each card loads its songs from YouTube when it shows, and can be played, added to an existing playlist or saved as a new playlist.
- Limits: the songs of a card come from ordinary YouTube searches, so quality depends on the search; the menu needs the internet. No screenshot test (it loads from the network).

## 0.52.0
- Upgrade batch 2, step 1/4 (owner request 98, item 2): "Similar things" suggestions. A row of chips (same artist, similar artists, style, mood, topic, language) now appears under the player, in the menu of a search result, inside every playlist and under the YouTube search box while typing. Tapping a chip runs that YouTube search. The ideas come from the song title and artist only, through the existing automatic tagger (`core/.../suggest/Suggestions.kt`, tested); nothing is sent until a chip is tapped.
- Limits: style, mood and topic chips appear only when the tagger recognises words in the title or artist; the artist comes from the YouTube channel name ("- Topic" / VEVO decorations are removed).

## 0.51.0
- Upgrade batch, step 11/13: the library health check can now REPLACE songs that are gone from YouTube. After "Are my songs still there?" finds gone songs, "Find another version of each" searches YouTube (artist + title without the brackets), picks a result that is clearly the same song (`core/.../library/Replacement.kt`: length within 15%, at least 60% of the title words, not already in the library, most viewed first), shows what it found, and "Replace them" (after a confirmation) swaps the video while tags, favourite, folder, play count, names and playlist places stay (`Library.replaceVideo`). Songs with no convincing match stay listed and can still be removed. Tests: `ReplacementTest`.
- Limits: the match is by title words and length only; the person sees the first four pairs before confirming. The YouTube calls are only provable on a phone.

## 0.50.0
- Upgrade batch, step 10/13: weekly automatic backup. Settings, "Weekly automatic backup": pick one folder once (the system folder picker; the app gets access to that folder only, no storage permission). The first backup is written at once, then every week (WorkManager periodic job, plus a catch-up at app start when one is overdue); the newest four automatic files are kept (`os-music-auto-backup-YYYY-MM-DD.txt`), the person's own files in that folder are never touched. It is the same backup format as the manual one, so Restore reads it. `core/.../backup/AutoBackup.kt` (+`AutoBackupTest.kt`: due, file name, rotation), `backup/AutoBackupRunner.kt` (folder access via DocumentsContract, worker), `Prefs.autoBackupUri/lastAutoBackup`, Settings card.
- Honest limits: it works with any folder the system picker offers (a cloud-drive app's folder works only if that app offers its storage there). The weekly job runs when the system allows (battery rules); the app-start catch-up covers late runs. Needs a real phone to prove; the folder choice and writing cannot be tested in the sandbox.

## 0.49.0
- Upgrade batch, step 9/13: smart library cleanup. The Storage screen already finds duplicates and saved copies not played for 60 days; it now also lists the SONGS in the library nobody played for over a year (or never, and added over a year ago): count, the first four, and "Remove them from the library" with a confirmation. Never included: favourites, songs inside a playlist, archived songs. `Cleanup.forgotten` in `core/.../library/Storage.kt` (+ test in `StorageTest.kt`), card in `ui/StorageScreen.kt` (removes through the same path as the duplicate cleanup: the saved file goes too).
- Nothing is removed without the person's confirmation.

## 0.48.0
- Upgrade batch, step 8/13: a bigger widget, "SoundLikeIt big player" (4x2, resizable): a large dancer (the same slow calm dance as the small widget), the song, the artist, the NEXT song, and previous / play-pause / next. It is a new Glance widget (`BigPlayerWidget` in `widget/Widgets.kt`, `res/xml/big_player_widget_info.xml`, manifest receiver) fed by the same stored snapshot; the snapshot now also carries the next song's title (`WidgetSnapshot.next`, `PlaybackService.pushWidget`; old stored lines still read). Test: `WidgetSnapshotTest`.
- Add it from the home screen's widget list; how it looks on a given launcher is only visible on a phone.

## 0.47.0
- Upgrade batch, step 7/13: "More like this" is now one button on the player for every song (before, only for saved songs): for a saved song it plays similar songs from your library, otherwise it searches YouTube for the artist (or the title). Next to it, "Say a song" (microphone): the phone's speech screen listens until a short silence, then Hebrew or English commands act at once (next / skip / back / pause / play / more like this: `core/.../playback/VoiceCommand.kt` + `VoiceCommandTest.kt`) and anything else plays that song or artist from your library or searches for it (the same logic as voice play from the assistant). `rememberVoiceListener` in `ui/SearchField.kt` is shared with the search boxes. No new permission.
- Not done on purpose: continuous hands-free listening while a song plays (it would need the microphone permission and a listening service; the tap-to-speak button is the safe version).

## 0.46.0
- Upgrade batch, step 6/13: a queue that fits the moment. In the play queue, "Add songs that fit": Sleep (songs tagged Sleep, then Calm), Driving (Dance, Party, Run, Workout) and Shabbat (Shabbat); the one that suits the clock is highlighted (Shabbat from Friday 14:00 to Saturday 20:00, Sleep from 22:00 to 05:00). The songs are added after the queue, best fit first, lightly shuffled. `core/.../queue/ContextQueue.kt` (+`ContextQueueTest.kt`), `ui/Queue.kt`, `PlayerActions.queueFill`.
- Limits: it works from the song tags (the app has no tempo or mood analysis of whole songs); with no tagged songs it says so. Sleep still uses the existing bedtime timer for the quiet fade; this does not start it by itself.

## 0.45.0
- Upgrade batch, step 5/13: "Your year". A colourful card at the top of My listening: songs heard and added this year, your three kinds of music (tags), your favourite dancer (the chosen one, else the one the most-heard songs get), your most played song, and Share (text). `core/.../library/YearSummary.kt` (+`YearSummaryTest.kt`).
- Honest limits: a song's play count is for all time, so "most played" means most played among the songs heard this year; "songs heard" combines each song's last-played date with the play log (kept since 0.41.1), so the card gets more accurate as the year goes on. Everything is computed on the phone.

## 0.44.0
- Upgrade batch, step 4/13: a share card. On the player, "Share as a picture" draws a 1080x1350 picture (a gradient that is the same for the same song, the song's own picture, its name and artist, a dancing character, "My song of the day", the app name) and opens the share sheet (WhatsApp and others) with the picture plus a short text and the song link. The picture is saved only in the app's cache (`share/`, FileProvider) and replaced on the next share. `core/.../share/ShareCard.kt` (+`ShareCardTest.kt`: fit, colours, caption), `share/ShareCardRender.kt` (+`ShareCardRenderTest.kt`: size, gradient, no network).
- No new permission. The song picture comes from YouTube's image host like the player background; if it cannot be fetched the card is drawn without it. How the card looks on a real screen/WhatsApp is not proven here (no phone).

## 0.43.0
- Upgrade batch, step 3/13: live (karaoke) lyrics on the player. A card under the Lyrics button shows the line being sung big and the lines before and after dim, following the song's position (`core/.../lyrics/Lrc.kt`: LRC parser, `indexAt`, request address, JSON reader; `ui/LiveLyrics.kt`; `lyrics/SyncedLyrics.kt` fetch + cache).
- Source: the free lrclib.net service, looked up by title, artist and length. OPT-IN: the card first asks, in plain words, that the song name and artist will be sent to lrclib.net; only the person's tap on "Show live lyrics" switches it on (`Prefs.syncedLyrics`, off by default). Answers are cached on the phone (an empty cache file means none found) so each song is asked about once. This is the only new outbound host; nothing else is sent, no account, no identifiers (generic User-Agent).
- Tests: `LrcTest` (parsing, line lookup, URL encoding, JSON escapes). NOT verified here: the live call to lrclib.net (the sandbox cannot reach it) and how well its lyrics match a given YouTube version of a song; many Hebrew songs may have none. The phone shows that.

## 0.42.0
- Upgrade batch, step 2/13: a song as a wake-up call. In Schedule, "Wake me with a song" (Sunday-Thursday 07:00, the volume rises from silence over 5 minutes, stops itself after 30) and "A Shabbat song on Friday" (Friday 15:00, rises over a minute, stops after 15; the time is editable). The schedule's source list now also offers single library songs (`song:<id>`; Shabbat-tagged first for the Shabbat song, then favourites and most played). A song source repeats until it stops itself (`ScheduleReceiver`, repeat-one). The existing alarm machinery is reused (exact alarms, plays with the screen off, not late after the phone was off).
- Tests: `ScheduleTest` (presets, song keys, picks, codec round trip).
- Honest limits: the Shabbat song fires at a fixed clock time, not at the exact candle-lighting time (that needs the person's location, which the app does not use). The dancer appears when the player is opened; the app does not force the screen on at alarm time (that would need the full-screen-intent permission, not requested). Whether the alarm rings on a given phone depends on its battery rules for the app; only a real phone proves that.

## 0.41.1
- Hebrew root cause (found with a test that failed in CI, then confirmed in the built APK, whose resource table holds both a `he` and an `iw` configuration): Android names Hebrew `iw` internally and the Hebrew texts lived only in `values-he`, so choosing Hebrew gave the right-to-left layout but the English texts. The Hebrew strings are now also shipped as `values-iw` (an exact copy, kept equal by a static check: after editing `values-he/strings.xml` run `cp` to `values-iw`).
- History: one screen (Home, "History") with every play (newest first, by day; tap to play again) and every search (tap to search again); each line can be removed and each list cleared. `core/.../history/PlayLog.kt`, `ui/History.kt`, `Prefs.playLog`.
- The YouTube search screen folds its search part away with an animation when you scroll the results (or with the arrow) so the results get the room; the list also has bottom space so the last songs are no longer stuck under the player.
- Fix (owner report with screenshot): Hebrew chosen in Settings but the texts stayed English while the layout turned right-to-left. The language is now applied as a full locale list (`LocaleHelper.apply`: `setLocales` + layout direction) and the activity re-applies it whenever the system hands it its own configuration (`MainActivity.applyOverrideConfiguration`), so the system's language can no longer win over ours. New Robolectric test `LanguageTest` (English phone + Hebrew choice gives Hebrew strings and the other way round). The exact cause on the owner's phone could not be reproduced in the sandbox; the phone check is: choose Hebrew, everything must be Hebrew after the app restarts itself.
- Search boxes (YouTube search, Library, global search) get an X that clears the text and a microphone: it opens the phone's own speech recogniser (no new permission), which listens until about 2.5 seconds of silence, then the words are searched (`ui/SearchField.kt`, `SearchTextField`). A phone without speech recognition shows a short message.
- Also folded in: 0.41.0 (dancers react to the song) had one Robolectric Maven download flake in CI.

## 0.41.0
- Upgrade batch, step 1/13: the dancers react to the song. `DanceStyle.of(tags)`: calm and sleep songs keep the dancer swaying, kids songs at most bouncing, party/dance/workout songs at least grooving. When the music is nearly silent for 2.5 seconds (a quiet intro, a gap) the dancer stops and waits, and starts again at once when the sound returns (`Choreography.pick(..., style, silentMs)`, new defaults keep old callers unchanged).
- The Home "mix for this time of day" card (`MoodCard`) now also works with little history: it first uses what you play at this hour, otherwise songs whose tags suit it (morning lively, evening calm, night calm and lullabies), favourites first; needs at least three songs. New texts "A lively morning mix for you" etc.
- Tests: `MoodTest` (style from tags, loop limits, silence, mood card). Only the phone shows the dancer reacting.

## 0.40.0
- The designed SoundLikeIt wordmark replaces the stock-font one on Home (dark and light versions, trimmed and stored at 768 px wide; shown 36 dp high instead of 22 dp because the new lettering is taller): rounded lettering, "Like" in coral, sound bars either side and a small play button under the name.
- Known differences from the brief: the capital I has no serifs (it reads close to a lowercase l in "It"), and the stacked version (symbol above the name) was delivered but is not used in the app yet.
- Round 5 art is now complete: Mochi (0.38.1), Cloudy (0.39.0), holiday symbols (0.39.1), covers (0.39.2), wordmark (0.40.0).

## 0.39.2
- The 16 playlist covers (kids, driving, party, calm, workout, sleep, family, road-trip, morning, evening, love, dance, classic, rock, hebrew-songs, favorites) are replaced by new round-5 covers, each drawn as its own 512 px picture (the old set was cut from one small image and was soft). Same names, same sizes in the app.
- Still missing from round 5: the designed wordmark.

## 0.39.1
- Five holiday symbols redrawn from new round-5 icons (512 px transparent PNGs, real alpha, 40 px margins; stored at 256 px): Purim (mask and rattle), Pesach (matzah and wine cup), Independence Day (waving flag), Lag BaOmer (bonfire), Shavuot (wheat and a milk-and-fruit basket). Two small differences from the brief: the Lag BaOmer bonfire has no bow and arrow, and the flag carries the Star of David (it is the national flag).
- Still missing from round 5: 16 covers, the designed wordmark.

## 0.39.0
- Cloudy redrawn: idle, celebrate, singing and poses come from new round-5 sheets (native 1774x887, poses 1536x768, brought to the 2048x1024 grid by `scripts/make-dancers.py`, one scale for the whole sheet: 400 px standing, soles on one line). Crisper than the old low-resolution Cloudy sheets.
- `make-dancers.py` accepts 1536x768 sheets too.
- Known limits (from the chat's own report and our check): the background of the sheets is not perfectly flat magenta, so the key may leave a faint violet fringe on edges (not visible on the dark player); the finger snap on idle frame 5 is approximate; the celebrate sheet was drawn with tight margins in one frame (the sprite is still whole).
- Still missing from round 5: 16 covers, 5 holiday symbols, the designed wordmark.

## 0.38.1
- Mochi sway and Mochi hype redrawn from new round-5 sheets (native 1774x887, resized to the 2048x1024 grid by `scripts/make-dancers.py`, then to 256 px cells): crisper, one scale (360 px standing), soles on one line, no frame lines. The new "hype" sheet is a lively arms-up dance with a kick, not a jump with flight frames.
- `make-dancers.py`: accepts 1774x887 sheets; a sheet drawn too big is now scaled down (it only handled too small before); both Mochi sheets use the one-scale rule.
- Still missing from round 5: Cloudy sheets, 16 covers, 5 holiday symbols, the designed wordmark (the chat delivered only concept boards for those, not used).

## 0.38.0
- Move to a new phone (P13): Settings, "Move to a new phone". Old phone: "Send to my new phone" writes the backup file to the private cache and opens the system share sheet (Bluetooth, Quick Share, WhatsApp, Drive...). New phone: "Receive from the old phone" (file picker), or share the file straight to SoundLikeIt (it opens the restore question). Same file format and rules as the existing backup (the library is first copied aside; saved audio and phone files do not travel).
- Needs a phone to prove: the share sheet and Bluetooth hand-off between two real devices.

## 0.37.0
- Art (P12): the SoundLikeIt wordmark above the Home title (dark and light versions); six holiday symbols replaced by the independently drawn ones (Rosh Hashanah, Yom Kippur, Sukkot, Simchat Torah, Hanukkah, Tu BiShvat); a playlist whose name has a holiday in it shows that holiday's symbol as its cover (`ArtRes.forPlaylist`).
- Known: the wordmark is plain outlined lettering (a stock bold font), usable but not a designed logo; five holiday symbols, 16 covers (soft) and six dance sheets (Mochi sway/hype, Cloudy idle/celebrate/singing/poses) still wait for the round 5 art. Raw files: `docs/art-inbox/round4/`.

## 0.36.0
- Name: the app is now called SoundLikeIt (launcher, titles, guide, widgets, share texts, report text, docs). It was "OS Music". On purpose NOT changed: the repository name `os_music`, the package `com.ohadsam.osmusic`, the APK file `os-music.apk` and the store id `os-music`, so existing installs update over the old one and nothing is lost.
- The logo symbol carries no text, so it is unchanged; a SoundLikeIt wordmark is requested in the round 4 ChatGPT prompt.

## 0.35.0
- Art (P12): the 11 holiday symbols replace the emoji on the Home greeting banner; a playlist whose name says Kids, Driving, Party, Calm, Workout, Sleep, Family, Trip, Morning, Evening, Love, Dance, Classic, Rock, Hebrew songs or Favorites (Hebrew or English) gets one of 16 illustrated covers; the opening shows the logo with its six sound bars bouncing (about 1.5 s, once per start, tap to skip, none when animations are off).
- Core: `CoverArt` (name to cover) + `CoverArtTest`. App: `ArtRes` (explicit drawable maps), `LogoSplash`/`LogoFrame`. Screenshot tests: logo splash and an art sheet.
- Known: the covers are soft (small source images); the logo's colours come from the supplied layers, not re-checked against the palette.

## 0.34.0
- Dancers (P12): two new characters, Mochi (a coral cat) and Cloudy (a cloud with a rainbow scarf), each with all eight loops, in Settings and in the "surprise me" and crew pool (six characters now).
- Art pipeline: `scripts/make-dancers.py` now drops stray specks and thin frame lines left by the generator and can normalise a sheet drawn at the wrong scale (Mochi sway per frame, Mochi hype per sheet). Checked per sheet: soles on y=470 (256-cell 234), body centre x=128, no magenta left.
- Known: Cloudy idle, celebrate, singing and poses come from a low-resolution source and look softer; the Cloudy sleeping pose is cut at the left edge. To be re-drawn.

## 0.33.0
- Player (P12): the glow at the top of the player breathes with the music (Settings, Look, one switch); the card slides sideways when the song changes (the way you swiped or pressed).
- Lists (P12): rows slide in one after another (first dozen only) and the favourite heart pops; nothing moves when animations are off.
- Look (P12): a choice of background colour (violet, ocean, sunset, forest) and, with the theme "by the hour", a gradual colour of the time of day (dawn amber, day blue, dusk coral, night violet) in the glow.
- Player buttons (P12): Lyrics (opens a web search for the song's lyrics, the phone browser, nothing sent by us), Screen-off look (pure black, dimmest brightness, three big buttons, for sleeping or night driving).
- Song menu (P12): Listen later puts the song in a playlist of that name (made on first use) in one tap.
- Core: `ThemeRule` backdrops, `mix`, `dayTint`; `LyricsLink`; `LookTest`.

## 0.32.0
- Look (P11): on a holiday the glow at the top of every screen takes the holiday's colour (Settings, "Dress up the Home screen on holidays", turns both off).
- Lock screen (P11): the notification and the lock screen show the song's own picture (YouTube songs; it is the same thumbnail the player already shows).
- Voice and shortcuts (P11): "play X on OS Music" (the phone's voice assistant) plays a matching song or artist from the library, else opens the search; long-press the app icon for Radio, My listening, Driving mode and Kids mode.
- Library health (P11): Storage, "Are my songs still there?" checks up to 100 songs against YouTube (slowly, one by one, cancelable) and offers to remove the ones that are gone. Nothing is removed without confirming.
- Reports (P11): the Log screen has "Send the report on WhatsApp".

## 0.31.0
- Mixes (P10): Home shows "A mix for this time of day" (the songs you tend to play in the morning, afternoon, evening or night, worked out on the phone) and, on a holiday, the holiday banner plays "Songs for Hanukkah" from the songs tagged for it. The player has "More like this" (same artist, shared tags, same folder).
- Kids mode (P10): a new Home button opens big colourful song tiles (the songs tagged Kids, else favorites) and one big play button. No menus, no bottom bar, Back does nothing; leaving needs a long press on the lock. It is a simple screen, not a lock on the phone.
- Duplicates (P10): uploads of the same recording ("Official Video", "Lyrics", "[HD]") now count as duplicates. The same song as a live show, acoustic or remix is listed separately as "other versions" and nothing is removed for you.

## 0.30.0
- Smooth playback (P9): Settings, Playback: a fade between songs (off, 2, 4, 6 or 8 seconds) and "Even out the loudness" (loud songs are turned down a little, never turned up; off by default). The next song is also looked up and buffered early, so gaps are shorter.
- Sleep (P9): the bedtime dialog has two quick choices, "Until this song ends" and "Until the list ends", with no minutes to pick.
- Player (P9): swipe the player card sideways for the next or previous song (the buttons stay). A long title in the mini player slides instead of being cut. A screen reader now says the new song by itself and describes the dancers.

## 0.29.0
- Holidays (P4): the app now knows the Hebrew calendar (worked out on the phone, no library, no network). On Rosh Hashanah, Yom Kippur, Sukkot, Simchat Torah, Hanukkah, Tu BiShvat, Purim, Pesach, Independence Day, Lag BaOmer and Shavuot (from 18:00 the evening before) Home shows a banner in the holiday's colours with a greeting. Settings can turn it off.
- Player (P4): the mini player and the player's card are now one shape: opening the player grows the card out of the bar, and closing it shrinks back (shared bounds; none when the phone has animations off). The mini player is hidden on the player screen itself.
- Look (P4): the theme choices (four of them, one with a long name) now stack one per line instead of squeezing the fourth. New screenshot tests: Home on a holiday, one to three dancers, My listening.
- Equalizer (P4): Settings, "Equalizer bars": from the music (default) or our animation. The bars already followed the real sound the player plays, so no microphone and no permission were added; when the music cannot be measured the animated bars appear by themselves.

## 0.28.0
- Dancers (P4): Settings, Dancer: choose one, two or three dancers on the player, and whether they are different characters (a crew of three always has three different ones, starting with your chosen or the song's dancer) or all the same. Smaller dancers when there are several so they always fit.
- Look (P4): Settings can turn off the blurred song picture behind the player. The dancer stage now has its own solid backing, so the picture never shows through behind the dancer.

## 0.27.0
- Share to OS Music (P8): the app now appears in the phone's Share list. A YouTube link opens the search with it; a playlist message sent from another OS Music becomes a playlist. A playlist's Share button now sends the playlist in a form OS Music can open (no server; ids checked, text cleaned, 300 songs at most).
- Listening (P8): a new "My listening" tile: plays, different songs, songs this week, the most played songs (tap to play) and artists. Computed on the phone from the play counts; nothing is sent.
- Play queue (P8): the player's "Play queue" lists the songs, tap to jump, up / down arrows to reorder, remove (the playing one stays).
- Look (P8): a theme "by the hour" (dark from 19:00 to 06:00) in Settings.

## 0.26.0
- Home (P8): "Song of the day": one song from your library, the same all day (favourites twice as likely), tap to play. Shown only when the library has songs.
- Storage (P8): "Possible duplicates" finds songs with the same name and artist (case, spaces and punctuation ignored) and removes the extra copies after a confirmation; the best copy stays (saved file, then favourite, then most played, then oldest).
- Schedule (P8): a "Shabbat eve" shortcut opens the new-schedule form already set to Friday 15:00, fading in, stopping after two hours.
- Songs (P8): "Play next" in a song's menu puts it right after the current one.
- First run (P8): a short welcome with the three things to know (fresh installs only).
- Look (P8): the player has the song's own picture, blurred and faint, behind it (Android 12+); the driving-mode buttons give a firm tick when pressed.
- Cleanups: the stream-link caches keep only the 60 newest; the manifest check is now an allowlist table (one row per exported component); the chip no longer needs a height from its callers.

## 0.25.0
- Navigation (P4): real screen transitions. The arriving screen slides in while the leaving one slides out (deeper from the end side, back the reverse, mirrored in Hebrew); the player rises from the bottom and sinks back; tabs cross-fade. Built on `AnimatedContent` over the shared state: each screen reads the shared state and its own destination, never "the current screen", so the leaving copy cannot show another screen's data. No transitions when the phone has animations off.

## 0.24.0
- Look (P4): going deeper into the app slides the new screen in from the end side, going back slides it in from the start side (mirrored in Hebrew); changing a tab still rises. Entrance only, so nothing is drawn twice.
- Cleanups from the review: one `reduceMotion()` check, `AppChip` (no longer shadows the stock chip), sound bars no longer recompose every frame and stand still when paused, a song with no muxed video is remembered (no repeated fetch), the video surface is bound once.

## 0.23.2
- Review fixes (P4): chips are 48 dp tall again; no colour flash between songs and the picture colour is computed off the main thread; the screen entrance is skipped when the phone has animations off; the home tiles read their name once to TalkBack; the English What's New matches the Hebrew.

## 0.23.1
- Accessibility (P4): the selection checkboxes in the library, search results, playlists and the wizard now announce the song name to TalkBack.
- Docs: the requests ledger now matches reality; the video deviation from the plan (extractor stream instead of the official IFrame player) is recorded for the owner to confirm.

## 0.23.0
- Look (P4): the full player glows in the colours of the song (the average colour of its YouTube picture, made livelier; a stable colour from the song for phone files and radio; fades in); the play button and the stage take the same colours.
- Look (P4): the player now grows up out of the mini player (rises, widens, top corners round off) instead of the plain fade.
- Look (P4): dancing sound bars in the mini player and on the playing radio station.

## 0.22.1
- Look (P4): the home tiles are livelier (a giant faint symbol bleeding off the corner, a frosted badge, a soft coloured glow, a small press-in when touched); the chips everywhere are soft pills and the chosen one is filled with the brand gradient; the library search field is a rounded pill with a magnifier, and "Tags" / "Folders" are tonal buttons.

## 0.22.0
- Video (P7): on the player of a YouTube song, "Show video" opens a picture (up to 480p, with sound) under the controls, with "Bigger picture". Off by default because it uses more data; hiding it, or leaving the player, returns to audio only. If YouTube has no muxed video for a song, only the sound plays.
- Quick Settings tile (P7): "Play / pause" in the notification shade, showing the current song.

## 0.21.0
- Driving mode (P7): the player's "Driving mode" button opens a screen with only the song name, three huge round buttons (previous, play/pause, next) and Quieter / Louder; the screen stays on, the mini player and the bottom bar are hidden. Layout only: the owner decides when it is safe to touch the phone.
- Learning from tag corrections (P7): when you remove the same automatic tag from at least two songs of an artist, that tag is no longer suggested for that artist's new songs; when you add the same tag by hand to at least two of their songs, it is suggested for their new ones (shown with the automatic mark, removable). Per artist, only from your own corrections (`Library.lessonsFor`).
- Bulk tagging (P7): the library selection bar gains "Remove tag" next to "Tag".
- Storage budget (P7): the Storage screen has a space limit (none, 500 MB, 1, 2, 5 GB), a usage bar, and when the limit is passed the cleanup suggestions also list the least recently used songs until it fits. Nothing is deleted without a tap.

## 0.20.0
- Backup and restore (P7): Settings, "Backup and restore". "Save a backup file" writes one text file (you pick where, with the system file picker) holding the library (songs, tags, folders, playlists), the schedules, the search history and a few settings (language, theme, dancer, equalizer, keep screen on, Wi-Fi-only saving, auto update check). "Restore from a backup file" shows what is inside (date, songs, playlists, schedules), asks, keeps a copy of the current library aside (`library.before-restore.txt`), and replaces. Audio files are not in the backup: saved songs stream again, phone songs that can no longer be opened are dropped from lists. The format is length-prefixed and validated (a wrong, truncated or oversized file is refused). Phone must prove: the file picker flow and a restore on a second phone.

## 0.19.0
- Scheduled plays (P6d): Home, "Scheduled plays". Each schedule has a time, days (none = once), what plays (a radio station, a playlist or a shuffled mix of the library, favorites or most played), a volume fade-in (at once, 1, 5, 10, 20 minutes) and an optional stop-after (30, 60, 120 minutes, with a gentle fade). It uses an exact alarm, so it plays with the screen off; alarms are set again after a reboot, a time or time-zone change and an app update. A one-time schedule switches itself off after firing. New permissions: exact alarms (`USE_EXACT_ALARM`, `SCHEDULE_EXACT_ALARM` up to Android 12L) and `RECEIVE_BOOT_COMPLETED`; one new exported receiver that only re-arms alarms (static check updated). Phone must prove: playing from a cold start with the screen off, battery-saver behaviour, the exact-alarm permission on Android 12.

## 0.18.2
- New look, step 5: a newly opened screen fades in and rises a little (240 ms, `ScreenEnter`). Only the arriving screen animates, so the earlier worry (the old screen reading the new state) does not apply; it follows the phone's animation setting. Phone must confirm it feels smooth.

## 0.18.1
- New look, step 4 (polish): song and list rows are calm translucent cards (ticked = blue tint, playing = violet tint), secondary buttons and unselected choices are soft tonal pills instead of outlined boxes, and the Playlists buttons sit in tidy rows.

## 0.18.0
- New look, step 3: playlists show as rows with a coloured cover (each list keeps its own colour pair), the Playlists header no longer crowds the Back pill, and the player card takes a colour from the song (stable per song). Screen-to-screen animations were considered and left out for now: the Root screen switch reads outer state, so a cross-fade would briefly show the new screen twice; to be done with a proper navigation host.

## 0.17.2
- New look, step 2: every sub-screen has the same soft rounded Back pill, and the radio station that plays glows with the brand gradient.

## 0.17.1
- Home: the tiles are taller, the logo has rounded corners, and the screen scrolls on small phones. The mini player is now a floating gradient card with a round white play button.

## 0.17.0
- New look, step 1 (the owner found the app dated next to Find My Car and StepUp; native Compose stays, the engine is untouched): a soft glowing gradient behind every screen, rounder cards and shapes, bolder headings, a violet-to-blue glowing main button, a Home with four big coloured tiles (radio, YouTube, library, playlists) and a gradient "continue" card, and a player with the dancer on a tinted card and a glowing round play button. Next steps: the library and list rows, the mini player, the search screens, motion.

## 0.16.0
- Library widget (P5b): a third home-screen widget, "OS Music library". Up to four big buttons: everything, favorites, most played, then your folders and playlists (ones with no songs are hidden). One tap starts a shuffled mix (most played keeps its order). It updates when the library changes. Phone must prove: the tap starting playback from the home screen, and the look on real launchers.

## 0.15.2
- P4c second pass: on a narrow phone or with a big font, YouTube and smart-search result rows drop the picture and let the details wrap to three lines (words were cut mid-word before); settings switch rows keep a gap between the text and the switch.
- In-app guide: two new sections, "Smart search and the wizard" and "Bedtime, mute and calls", in Hebrew and English.

## 0.15.1
- Small phones and big fonts (P4c, first pass, found from the new 320 dp / 200% stress screenshots): the player's seven controls no longer run off the screen (shuffle and repeat move to a second row on narrow screens), the library title is no longer squeezed to one letter per line, choice rows (language, theme) stack one per line instead of cutting words, the Playlists buttons are full width, list pictures shrink so titles keep their room, and playlist rows show two lines of detail.

## 0.15.0
- Bedtime fade (replaces the one-tap timer): choose how long until the music ends (15-120 min), how slowly the volume falls (1 minute up to the whole time), how low it goes (silence, 10/25/50 percent) and what happens at the end (stop, or keep playing quietly). The fall is smooth (eases in and out), runs inside the service so it works with the screen off, and the last choice is remembered.
- Quick volume buttons on the player: Mute / Unmute (remembers the old level) and 25 / 50 / 100 percent.
- Calls and other apps: the player already asks Android for audio focus, so a phone call (and alarms, navigation voice) pauses songs and radio and playback resumes by itself when it ends; if another music app takes over for good, it stays paused. Unplugging headphones also pauses. Documented and covered by the service settings; only a real phone can prove it.

## 0.14.0
- Smart search (Playlists -> Smart search): pick a ready-made subject (holidays, events, styles, moods, a few artists) or type your own. It runs several YouTube searches at once, removes mixes/compilations and duplicates, and orders by popularity (views; YouTube shows no star ratings any more, so views are the honest measure, plus a bonus for songs several searches found). Tick songs, search inside the results, or search again deeper, then make a playlist from all or only the ticked ones, or add them to an existing playlist.
- Playlist wizard: subject, artist/band, audience (kids/teens/adults/seniors), language, mood, era and how many songs, then the same review list.
- Playlist editing: search inside a playlist, and in reorder mode a drag handle (hold and drag) next to the up/down buttons. Remove and add were already there.
- Pure rules in `core/.../smart/` (topics catalogue, query builder, ranking) with tests; UI tests and screenshots for both screens.

## 0.13.0
- Sleep timer (P6 first part): a button on the player cycles off / 15 / 30 / 45 / 60 / 90 minutes. The service counts down (so it works with the screen off and the app closed), fades the volume over the last 30 seconds, then pauses and restores the volume. Pure rules in `core/.../sleep/SleepTimer.kt` with tests.

## 0.12.1
- Fix (found in the screenshots): sizes such as "7.8 MB" were shown as "MB 7.8" inside Hebrew text; numbers with units are now isolated left-to-right.

## 0.12.0
- Save to the phone: "Save to the phone (works offline)" in a song's menu downloads the original audio stream as is (no conversion) to the app's private folder, in 1 MB pieces, as background work that waits for Wi-Fi by default (Settings: "Save only on Wi-Fi") and survives closing the app. Saved songs show "💾 size" (or "⬇ 42%", "waiting for Wi-Fi", "failed - try again") and play from the file without network.
- Share the audio file (WhatsApp, e-mail...) of a saved song or a phone file, after a note that it is for personal and family use only (the file goes through a private FileProvider).
- Storage screen (Settings, global search): how much the saved songs take, every saved song with size and last played, share/delete file per song.
- Smart cleanup suggestion: saved copies not played for 60 days (never favourites), biggest first, with the reason ("Never played - saved 91 days ago - 4.2 MB"). Per song: delete the file only (link, tags and history stay), move to the archive (file removed, link and tags stay, shown in an Archive view you can search, restorable), or delete everything (asks first). Nothing is deleted unless you press.
- The library always agrees with the files on disk (checked at start and after each save); files of songs no longer in the library are removed.
- Still to come: the optional real MP3 conversion (original audio stays the default).

## 0.11.1
- The dancer in the player widget now dances while music plays: a new frame every 1.5 s and a new dance (bounce, sway, groove) every 6 s, only while the screen is on (nothing runs with the screen off or when nothing plays). It is a calm slow dance, not smooth animation: a widget cannot animate.

## 0.11.0
- Notification (and lock screen): play/pause, next, volume down, volume up and **Close** (stops and removes the player completely), for songs and radio alike; songs also show a small "Next: ..." line under the title. The volume buttons change the phone's music volume and show the system volume panel (a notification cannot hold a slider).
- The remove button of a search-history chip is now its own 44 dp button (found by the new UI behaviour tests; the old one was too small to tap).
- New: UI behaviour tests (Robolectric + Compose) run in the normal build.

## 0.10.1
- Fix: bulk actions (add to playlist, tag, move, queue, remove) now act only on the songs you can see ticked; a song ticked and then hidden by a filter or the narrow box is no longer included.
- Faster loading of big libraries with many playlists.

## 0.10.0
- Playlists: make, rename, duplicate, delete; add and remove songs; play in order or shuffled; sort, reverse, reorder; save the ticked songs as a new playlist (part of a list); share a list as text. Lists can also be made from tags (all or any), from "Surprise me" (a new mix with musical sense: same style next to each other, not the same artist twice in a row, avoids the last surprise) and from your recent searches. Surprise and search lists are temporary (kept 7 days) until you press Keep. Playlists are stored in the library file (format v5; older apps still load the rest).
- Select several: press and hold a song in search results, the library or a playlist; select all, clear all; then add to a playlist, tag, move to a folder, add to the queue, or remove from the library (asks first).
- Search: it first looks in your library and offers what you already have with a "Search YouTube anyway" button; playing a result you hold under another upload asks whether to use yours. Recent and often-searched phrases as chips (remove one, clear all, and also in Settings). "Other versions" in the result menu searches the same song and marks live, acoustic, remix, cover, lyrics, instrumental, official.
- Global search (magnifier on Home) over songs, playlists, folders, tags, actions (Settings, Guide...) and past searches.
- A breadcrumb trail under the top of inner screens (Home > Songs from YouTube > Other versions) to jump back.

## 0.9.0
- Search results show a small picture, the length, the upload date, the views and "saved" if already in the library. New: sort (best match, newest, oldest, shortest, longest, most viewed) and a box that narrows the results on the phone (all words must match title or artist). The queue follows the narrowed, sorted list.
- One three-dots menu on every result: play now, add to queue, save to the library (or to a chosen folder), tags/speed/volume/rename, share the link, open on YouTube. The library song menu got the same speed and volume controls.
- Each library song remembers its own speed and volume (applied when the song starts; changing speed or volume in the player is remembered for that song). Library file format v4 (an extra `X` line per song; older files still load, and older apps ignore the new lines).
- Pictures come from YouTube's image server through the Coil library; they are not stored.

## 0.8.2
- Boxy hype: the new candidate sheet (both arms fully overhead in the two jump frames). The four "Updated QC" zips were the same eight sheets already used in 0.8.1.

## 0.8.1
- Boxy: the improved ChatGPT replacement sheets (sway now clearly leans both ways; cleaner groove, idle, singing, celebrate, poses). Known and left as is: Boxy hype arms not fully overhead, a slightly lighter head in the bow pose, speckled purple in some sheets.

## 0.8.0
- P5a: two home-screen widgets (Jetpack Glance). **Radio**: the stations as big buttons, the playing one highlighted, tap to listen. **Mini player**: title, previous / back / play-pause / forward / next and a small dancer pose (still image: it changes when the song or state changes, it never animates; off with the dancer setting). The playback service writes one small line (`WidgetSnapshot`, text cleaned and clamped) and redraws the widgets only when it changed; taps connect a short-lived MediaController. The widget receivers are exported only for APPWIDGET_UPDATE; the static check now allows exactly those.
- Not yet: library widget with folder choice, shuffle and random play (P5b); radio backup addresses from the widget (the app still tries them). Only a phone can prove the widget taps start playback from the background.

## 0.7.0
- P4a: a dancer and an equalizer on the player screen. The audio chain has a small "beat tap" (only analyses while the player screen is visible and a song plays) that feeds a 12-band spectrum and a beat/tempo detector (all pure logic in `:core`). The dancer (Beanie, Noodle, Pip, Boxy; one per song by default, or the chosen one) picks a loop to fit the tempo (sway, bounce, groove, hype; idle when paused) and steps on the beat, at most 8 frames a second. Settings: Dancer and equalizer. Still frame when the phone has animations off.
- The 32 ChatGPT dance sheets are keyed and aligned into 256 px sprite sheets (`scripts/make-dancers.py`, about 3.3 MB). Back 10 / forward 30 / repeat / repeat-one now use the vector icons from the kit.
- Illustrated empty/error pictures: empty library (Pip), nothing found (Noodle), no connection (Boxy), YouTube refused (Beanie), no stations (Beanie). The schedule picture waits for P6.
- Guide section 12. Not done in P4a: the new theme/animations polish, widgets (P5), scheduling (P6).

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
