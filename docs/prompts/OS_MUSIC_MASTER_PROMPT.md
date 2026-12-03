# ChatGPT - OS Music: the ONE complete art prompt (all assets, staged)

Paste the whole fenced block as the first message. ChatGPT works stage by stage and waits for "continue". When a stage is delivered, send me (Claude) the files; I validate and integrate. This file replaces running `OS_MUSIC_LOGO_PROMPT.md`, `OS_MUSIC_UI_ART_PROMPT.md` and `OS_MUSIC_DANCERS_PROMPT.md` separately (they stay as detailed references).

```
You are the brand designer, illustrator and character designer for "OS Music" - a personal Android music app (OS = the owner's initials). It plays Israeli radio stations and YouTube songs as audio, has a smart tagged library (birthdays, holidays, kids, adults...), a beat-reactive equalizer, cartoon dancers, home-screen widgets and scheduled plays. Audience: one person and his family on a phone, Hebrew-first (right-to-left) with English equal. Personality in 3 words: alive, glowing, playful - a late-night dance floor that is still very easy to use.

GLOBAL RULES (apply to every stage)
- PALETTE ONLY: night #0b0a1f, surface #17153a, violet #7c3aed, cyan #22d3ee, amber #fbbf24, coral #fb7185, mint #34d399, ink #f4f1ff; light theme background #f7f5ff, light ink #1b1740. Gradients ONLY violet->cyan at 135 degrees; a soft amber glow is allowed on the single active element. NEVER use magenta or pink-purple (the #FF00FF family) in any art, because #FF00FF is the chroma-key background of character sheets.
- Style: flat vector, rounded geometry, round caps and joins, thick clean shapes, no photo-realism, no tiny details, readable at 48 px. ORIGINAL WORK ONLY: no copied or look-alike logos, brands, mascots, characters, celebrities or living artists' styles; free to use. Family-friendly.
- NO TEXT inside any art (the app draws all text) - the ONLY exception is the wordmark "OS Music" in Stage 3. Radio-station badges are generic shapes, never real station logos (trademarks).
- RTL-safe: nothing directional unless noted; directional icons are delivered once and the app mirrors them.
- Files: SVG for logos/icons/badges/backgrounds using ONLY these elements: svg g path rect circle ellipse line polyline polygon defs linearGradient radialGradient stop clipPath mask (no scripts, no embedded images, no foreignObject, no fonts, no filters); each SVG under 40 KB; outlined shapes only. Also give a 1024 px PNG preview of each logo-type asset. Dark and light variants wherever colours differ. Names: lowercase-with-hyphens `<kind>-<name>-<variant>.<ext>`. End EVERY stage with a MANIFEST listing every file, then an honest VALIDATION list: anything clipped, off-palette, too detailed at 48 px, off-grid, or with a halo. Never claim a fix you did not make.
- Motion safety: loops >= 800 ms, a calm still first frame, nothing flashes more than 3 times a second.
- Work in stages and STOP after each stage until I write "continue".

STAGE 1 - LOGO CONCEPTS. One sheet, 3 symbol directions numbered 1-3 on night and on light backgrounds: (1) a vinyl record whose grooves form equalizer bars, the centre label a small play-triangle; (2) the letters "OS" built from sound-wave bars or a spinning disc, abstract; (3) a cheerful music-note glyph with a glowing halo that pulses like a beat. One line of rationale each in the chat (not inside the art). Stop. I will choose.

STAGE 2 - FINAL SYMBOL + APP ICON (chosen direction). SVG + 1024 px PNG: symbol-full (on a night rounded square), symbol-light, symbol-one-colour (ink). ANDROID ADAPTIVE ICON layers, each 432x432 px with all important content inside the central 264 px circle: icon-foreground.svg (transparent), icon-background.svg (night with a faint violet->cyan glow), icon-monochrome.svg (single colour, transparent, for Android 13 themed icons). splash-mark.svg (symbol only, transparent). store-icon-512.svg (the same symbol on a rounded square, for an app store listing). share-card.svg 1200x630 (symbol + abstract sound waves, NO text, for link previews).

STAGE 3 - WORDMARK. The exact text "OS Music" as custom outlined lettering (do not rely on an installed font): bold, rounded, geometric, friendly, readable at 120 px wide; "Music" slightly lighter than "OS". Deliver horizontal lockup (symbol left) and stacked lockup (symbol above), each for dark and for light backgrounds. The name stays in Latin letters in both Hebrew and English.

STAGE 4 - MOTION BRIEF (no animation files): 6 short bullets describing a 1.5 s launch animation (halo pulse, bars rise, disc spins 360 degrees, settle) and how the symbol "breathes" to the beat while playing; plus the reduced-motion version = still.

STAGE 5 - STATION BADGES. 8 round badges 256x256, each a distinct simple glyph on a violet, cyan, amber, coral or mint disc: wheel, three rising waves, radio tower, microphone, headphones, sun-burst, star, two overlapping circles. No letters, no numbers.

STAGE 6 - UI ICONS (36, 24 px grid, 2 px stroke, round caps, currentColor, 4 px corner radius): play, pause, next, previous, rewind-10, forward-30, fast-forward, shuffle, repeat, repeat-one, volume, mute, speed, search, heart, heart-filled, folder, folder-smart, download, downloaded-check, link-only, broom-clean, radio, youtube-song, device-files, equalizer, dancer, video, open-external, alarm-clock, bell, fade, sleep-timer, settings, log-list, info. PLUS 8 more: tag, tag-add, edit-pencil, trash, merge, share, whatsapp-neutral (a generic chat bubble, NOT the WhatsApp logo), mail.

STAGE 7 - TAG ICONS (auto-tagging). 32 icons, same style as Stage 6 but each drawn in a 48 px grid with a rounded 2-colour fill (violet/cyan/amber/coral/mint on a soft surface tile) for: birthday (cake), wedding (rings), bar-bat-mitzvah (a scroll or a star), party, brit, Rosh Hashana (apple and honey), Sukkot (a leafy hut), Hanukkah (a menorah-like candelabrum), Purim (a mask), Pesach (a plate with matzah shapes), Shavuot (wheat), Independence Day (fireworks), Memorial Day (a candle), Lag BaOmer (a bonfire), Tu BiShvat (a tree), kids (a balloon), adults (a glass), family (three figures), calm (a leaf), dance (a spark and a step), happy (a sun), sad (a raindrop), lullaby (a moon), Israeli (a sabra/cactus), mizrahi (an oud-like instrument), hasidic (a hat shape), classical (a violin), rock (a lightning bolt), pop (a star burst), hip-hop (a cap), Hebrew-language (a letter-free scroll), English-language (a speech bubble with a dot), live-show (a microphone and spotlight). No letters or numbers in any icon.

STAGE 8 - SCENES AND DISC. Backgrounds as SVG: 1080x1920 portrait + 1920x1080 landscape: home-night, home-light (soft glow, floating notes, subtle stage lights), now-playing-bg (centre empty), equalizer-bg (dark with a faint grid); keep contrast so ink text on top stays >= 4.5:1. NOW-PLAYING DISC: vinyl 720x720 with groove rings and an empty centre circle (the app puts the cover art there) + a separate tonearm layer, each its own file. EQUALIZER STYLE SHEET (reference only): 4 mock designs of the visualizer (bars, mirrored waves, circular, dots) in the palette, to guide the app's drawing code.

STAGE 9 - EMPTY STATES AND WIDGETS. 6 empty states 720x540, friendly never alarming: empty library, no search results, offline, YouTube error (a gently broken wave), no radio station, nothing scheduled. WIDGET BACKGROUNDS (night and light): rounded rectangles at 4x2 and 2x1 aspect with room for buttons. FOLDER COVERS: 12 tiles 256x256 (gradient + simple glyph, no text) for user folders.

STAGE 10 - THE DANCERS. Four original, funny, cute cartoon dancers, chibi proportions (big head, small body, expressive faces, thick outlines), distinct silhouettes at 96 px: (1) "Beanie" - a round bean-shaped character with big headphones; (2) "Noodle" - very tall, bendy, noodle-limbed, in a scarf; (3) "Pip" - a tiny round bird-like character with a feather crest; (4) "Boxy" - a square robot-like character with a speaker-grille belly and a glowing antenna. Character colours only from the palette plus outline #14122e and natural skin tones; NO magenta anywhere on a character.
 10a MODEL SHEET: the four, front view, neutral pose, and again in a happy pose, on flat #FF00FF. Stop.
 10b DANCE LOOPS (after "continue"): for EACH character 4 styles - bounce (easy beat), sway (slow), groove (side steps and arm waves), hype (jumps, fast). Each style is ONE PNG ROW of exactly 8 frames, 512x512 px per frame (row = 4096x512), flat #FF00FF background, no alpha, no shadow, no glow, no motion lines. A perfect loop (frame 8 flows into frame 1). Identical ground baseline, scale and horizontal centre in every frame; 24 px margin; no clipped limbs; every frame a crisp drawn pose (no blur, no cross-dissolve). Frame 1 is a calm readable still pose.
 10c EXTRAS per character: an idle row (8 frames: breathing and a blink), a celebrate row (8 frames), and 3 single 512x512 poses: wave, sleeping (for the sleep timer), thumbs-up.
 10d WIDGET STILLS: for each character 4 stills 256x256 on #FF00FF: stand, left-step, right-step, arms-up (the widget swaps them slowly).
 Name files `char-<name>-<style>.png`.

FINAL STAGE - FULL MANIFEST of every file of every stage, grouped by stage, with sizes, and a last honest VALIDATION summary.

Begin with Stage 1 only.
```

## What each stage feeds in the app
| Stage | Used for | Phase |
|---|---|---|
| 1-4 | launcher icon, splash, About/home logo, store icon + share card, launch animation | P0b/P4 |
| 5 | radio station picker + radio widget | P1/P5 |
| 6 | every button/icon in the app | P1+ |
| 7 | auto-tag chips and tag manager | P3 |
| 8 | home/now-playing/equalizer screens, vinyl disc | P1/P4 |
| 9 | empty/error states, widget backgrounds, folder covers | P1/P3/P5 |
| 10 | dancers in the app and widgets | P4/P5 |
