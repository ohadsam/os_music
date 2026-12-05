# Pending ChatGPT prompts - OS Music

| # | Prompt | Covers | Blocks | Status |
|---|---|---|---|---|
| 1 | `prompts/OS_MUSIC_LOGO_PROMPT.md` | symbol, adaptive icon (+monochrome), splash, wordmark lockups, motion brief | P0 icon, P4 | written, waiting for owner to run |
| 2 | `prompts/OS_MUSIC_UI_ART_PROMPT.md` | station badges, 36 icons, backgrounds, vinyl disc, empty states, widget backgrounds, folder covers | P4, P5 | written (run after #1) |
| 3 | `prompts/OS_MUSIC_DANCERS_PROMPT.md` | 4 dancers, dance sprite rows, extras, widget stills | P4, P5 | written (run after #1) |
| 4 | `prompts/OS_MUSIC_ROUND3_ART_PROMPT.md` | 11 holiday symbols, 16 playlist covers, two new dancers (Mochi, Cloudy), logo split into base + 5 bars for the splash animation | P12 | written 2026-12-05, waiting for owner to run |

Process (`app-development/references/design-assets.md`): owner pastes a prompt, returns the zip -> validate in an empty dir (untrusted, `python -I`) -> originals into `design/` -> generated app assets by a script -> tests (existence + size budget) -> DESIGN_LANGUAGE + CONTEXT + CHANGELOG. Anything off-model gets a correction prompt, not an "almost fine" integration.

**Use `prompts/OS_MUSIC_MASTER_PROMPT.md`** (one paste, ten stages incl. tag icons and share card); the three files above stay as detailed references.

## Status after the first delivery (2026-12-03, `design/os-music-kit-v1/`)
Delivered and validated (171 SVGs allowed-elements only, all < 40 KB; PNG sizes right; dancer rows 4096x512 x24): logo, adaptive icon, wordmark, 8 badges, 44 UI icons, 33 tag icons (dark/light), scenes + disc, 6 empty states, 12 folder covers, widget backgrounds, 4 dancers.
Integrated now: launcher icon, splash, Home symbol. The rest is wired in by the phase that needs it.
Weak spots to ask ChatGPT to improve (correction round, only when the screens that use them are built): (1) the wordmark's letter spacing ("Music" spaced out, "O" looks like a zero) and it uses strokes, not outlines; (2) dancers are simple rigs - the 8 frames differ little, little "funny" character, sleeping = standing with closed eyes, thumbs-up unclear; (3) empty states are only a small icon on a disc, not illustrations; (4) rewind-10/forward-30 icons lack the 10/30 (the app adds labels); repeat vs repeat-one nearly identical; (5) flat colours only - none of the glow/gradient in the design language.

## Round 2 (written 2026-12-03): `prompts/OS_MUSIC_ROUND2_ILLUSTRATED_PROMPT.md`
Fixes the weak spots above: StepUp-quality illustrated dancers (4 characters, 8 loops each, registered, flat #FF00FF), illustrated empty states, wordmark + 4 icons redo, glow/gradient on the symbol. Blocks P4/P5 dancers and the empty-state screens. Status: written, waiting for the owner to run. Style source: StepUp ROUND10/ROUND11 prompts (`ohadsam/distance_analyzer`).

## Round 4 (written 2026-12-05): `prompts/OS_MUSIC_ROUND4_FIXES_PROMPT.md`
Fixes found when integrating round 3/7: redo Mochi sway + hype (scale, floating, frame lines), Cloudy idle/celebrate/singing/poses (low-res, cut-off pose), 16 covers at true 512 px, 11 holiday symbols each independent, logo splash preview GIF + exact bar table. Status: written, waiting for the owner to run.

## Round 5 (written 2026-12-05): `prompts/OS_MUSIC_ROUND5_PROMPT.md` + `art-inbox/round5-references/`
Round 4 delivered only 6 holidays, a plain-font wordmark and the splash preview; this asks for the rest: 6 dance sheets, 16 covers at 512, 5 holidays, a designed wordmark. Status: written, waiting for the owner to run.
