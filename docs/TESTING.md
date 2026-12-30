# Testing

| Layer | Tool | Where it runs |
|---|---|---|
| Pure logic (`:core`) | `./gradlew :core:test` (kotlin.test, JUnit 5) | sandbox + CI |
| Repo guards | `npm run check` (core purity, he/en string + placeholder parity, banned APIs, manifest exported count/cleartext, version sync) | sandbox + CI |
| Docs/version | `npm test` (file map in CONTEXT.md, guide sections parity, CHANGELOG entry, signing key present) | sandbox + CI |
| Android build | `testDebugUnitTest`, `lintDebug`, `assembleRelease` | CI only (no Android SDK in the sandbox) |
| Screens | Paparazzi (`ScreenshotsTest`, he/en x dark/light; CI job `screenshots` records them and uploads the artifact; large font/320 dp to add) | CI only; images feed the guide + store |
| Dance logic | `DanceTest` (FFT band of a tone, tempo of a steady kick, silence, loop choice, frame clock); the audio tap and sprites need a device/CI | sandbox + CI; feel on the owner's device |
| Playlist share text, listening stats, queue moves, theme by hour | `PlaylistShareTest`, `ListeningStatsTest`, `QueueRulesTest`, `ThemeRuleTest` | core |
| Dancer crew (count, mix) | `CrewTest` | core |
| Hebrew calendar and holidays (known dates, Hanukkah across the month, Independence Day shifts, the evening before) | `HolidaysTest` | core |
| Mixes (daypart, holiday, kids, similar), duplicate and version groups | `MixesTest`, `DiscoverTest` | core |
| Kids mode | `ScreenshotsTest` (kids) | Paparazzi |
| Fade between songs, loudness levelling | `PlaybackMathTest` | core |
| Equalizer source (real or demo, fallback when silent) | `EqSourceTest` | core |
| Home holiday banner, dancer crew (1-3), My listening | `ScreenshotsTest` (home-holiday, dancer-crew, listening) | Paparazzi |
| Share-in, queue dialog, listening screen | phone only (the share sheet) / screenshots | manual |
| Song of the day, duplicates, Shabbat preset | `DiscoverTest`, `ScheduleTest.shabbatEvePresetIsFridayAfternoonAndSane` | core |
| Video toggle, tile | static checks (tile permission); the picture, the tile and data use are phone-only | manual |
| Driving mode, tag lessons, budget | UiBehaviorTest `drivingModeButtonsWork`, `TagLessonsTest`, screenshots `driving`, `storage-budget` | readability at a glance in a car (phone only) |
| Backup | `BackupTest` (round trip, whitelist, rejection of wrong/truncated files, clean-up for a new phone), UiBehaviorTest `restoreDialogShowsWhatIsInTheBackup` | picker flow, restoring on a second phone (phone only) |
| Scheduled plays | `ScheduleTest` (next time once/weekly, Sunday bit, clock change night, one-time off, fade-in curve, codec + sanitising), UiBehaviorTest `scheduleDialogSavesTheChosenPlay`, screenshot `schedule` | alarm firing with the screen off, boot re-arm, exact-alarm permission (phone only) |
| Widgets | `WidgetSnapshotTest` (codec, cleaning, pose), `LibraryPicksTest` (buttons, caps, queue order); Glance widgets have no screenshot test (Paparazzi cannot render them) | tap -> playback only on the owner's device |
| Search rules | `SearchRulesTest` (narrow, sort, formats, per-song settings in the file, old file still loads) | sandbox + CI |
| Playlists, surprise, selection | `PlaylistTest` (rules, codec round trip, shuffle stability, expiry, mix properties) | sandbox + CI |
| Duplicates, versions, history, global search, trail | `FindersTest` | sandbox + CI |
| UI behaviour (taps, selection, trail, history, dialogs) | `UiBehaviorTest` (Robolectric + Compose test rule, in `./gradlew test`) | CI |
| Notification text | `NotifRulesTest`; buttons and Next line = phone only | sandbox + CI / phone |
| Saved copies, cleanup suggestion, archive, disk reconcile | `StorageTest`; cleanup buttons + confirm: `UiBehaviorTest`; real downloads, Wi-Fi wait and share = phone only | sandbox + CI / phone |
| YouTube canary | `youtube-canary.yml` runs `YouTubeLiveTest` (real search + stream read) weekly/on demand; a data-center address may be refused, so red = a hint | CI |
| YouTube | `youtube-probe.yml` checks the library release is on JitPack; live search/resolve only on a phone (the sandbox cannot reach YouTube) | CI + the owner's device |
| Player glue | not unit-testable in CI (needs a device): `PlaybackService`, `PlayerController` | the owner's device |
| Only a phone can prove | background playback, widgets, exact alarms, real streams, installer/update-over-install | the owner's device |

New logic => unit test in `:core`; new screen => screenshot test; fixed bug => regression test. After a "dead code" cleanup grep every deleted Kotlin name first (CI is the only compiler).

## Smart search
`SmartTest` (9 cases: catalogue, queries, junk filter, ranking), `UiBehaviorTest` (home and wizard enable rules), screenshots `smart` and `smart-wizard`. The real YouTube results and their ordering can only be judged on a phone with internet.

## Stress screenshots (320 dp wide, 200% font, Hebrew)
12 key screens are also shot as `stress_<screen>_he_<theme>` (Paparazzi, width 880 px at 2.75 density = 320 dp, fontScale 2). They are how P4c (large font / small phone) is reviewed: look for clipped text, buttons off screen, overlaps.

## Song editor (0.87.0)
`EditPlanTest` (core, JVM) covers the editing rules, exact fades, mixing, limiter, normalize, undo / redo, waveform and resampler on small in-memory sounds. UI: `songMenuOffersTheEditorOnlyWhenGivenAndItOpens`, `songMenuHasNoEditorWithoutTheCallback`, `waveformDescribesTheChosenPartForScreenReaders`, `editTimeShowsMinutesSecondsAndTenths`. Not covered (CI cannot decode or play audio): the MediaCodec decode / encode and the AudioTrack preview; try on a phone: open a saved song, Edit the song, drag the handles, Play chosen part, Remove, Undo, fades, Save, play the new song.

0.88.0: `EditPlanTest` also covers layer change / removal and a layer that starts before the song; UI `permissionsListShowsTheMicrophoneRowWithItsReason`. Phone-only checks: Record with headphones, stop, Play to hear it, move the voice with the small buttons, add a song underneath, Save; deny the microphone permission and see the message; the recording is gone after leaving the editor.

0.89.0: `EffectsTest` (off = unchanged, echo repeats at the delay and fades, same sound for any block size, reverb tail fades and stays stable, bass and treble change only their range, plan clamps values). Phone-only: listen to echo / reverb / bass / treble with Play and judge the taste; hide the section in Settings, Song editor.

0.90.0: `EffectsTest` pitch tests (note moves an octave, length kept, block-size independent). Phone-only: listen to pitch +-3, +-12 on a voice and judge the warble.

0.91.0: `TimeStretchTest` (length and note kept for 2x slower and 2x faster, identity, silence/empty). Phone-only: stretch a real song to 80 % and 125 %, listen for flutter, Undo.

0.92.0: `MultiTrackTest` (clips, move to another track, trim start / end keeping place and giving back, split sounds the same, duplicate, mix of two tracks with lane and clip volume, mute / solo, exact clip fades, render from the middle, normalize, snapping, history). Phone-only: drag blocks and edges, snap, zoom, solo, preview, save and play the remix.

0.93.0: `AdvancedEditTest` (reverse, reverse then cut / trim, silence finding and shortening, compressor). Phone-only: reverse a vocal phrase and listen, run Remove silences on a podcast-like recording, Even out the volume on a song with quiet and loud parts.

0.99.0: `AutoBrowseTest` (core, 6), `SessionListTest`, `YouTubeLinkTest`. NOT tested: Android Auto itself (needs a car or the Desktop Head Unit), the service callbacks (compiled only).
0.98.0: `QueueRulesTest` (clearRange), `UiBehaviorTest` (queue search/clear/cut, shrink). Not run on a real phone.
0.97.0: `FeedTasteTest` (core, 7), `SuggestFeedTest`, `YouTubeLinkTest` (list links), `UiBehaviorTest` (dismiss a card, clipboard mix link, tick and create from a mix). Not run on a real phone: the real YouTube mix read.
0.96.0: `SessionListTest` (core, 4), `UiBehaviorTest` (UpNextPanel x3, history row menu). Not run on a real phone: the suggestion search, dragging in the player page.
0.95.0: `VideoPlanTest` (5, core), `UiBehaviorTest` (More opens a list, not Settings; the Studio shows the Films card only with its callback). Not run on a real phone: film export, widget Continue and the background update notification are checked only by CI compile/lint.
0.94.0: `UiBehaviorTest` Studio tests (one button in the song menu, the Studio's three tools, online song explanation). Phone-only: song menu > Go to the studio > each tool opens with the song; Home > Studio > choose a song; back returns to the Studio.
