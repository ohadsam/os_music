# OS Music - design language (single source of truth for every ChatGPT prompt)

**Personality (3 words):** alive, glowing, playful. A late-night dance floor that is still easy for anyone to use.
**Audience:** the owner (Android phone, Hebrew-first RTL, English equal). Big targets (>= 48 dp), one primary action per screen.

## Palette (tokens; dark is the default theme)
| token | dark | light |
|---|---|---|
| background | #0b0a1f | #f7f5ff |
| surface | #17153a | #ffffff |
| violet (primary) | #7c3aed | #6d28d9 |
| cyan (accent) | #22d3ee | #0891b2 |
| amber (highlight) | #fbbf24 | #d97706 |
| coral (alert/heart) | #fb7185 | #e11d48 |
| mint (ok/saved) | #34d399 | #059669 |
| ink | #f4f1ff | #1b1740 |
Gradients: only violet -> cyan at 135 degrees (and a soft amber glow on active elements). **No magenta anywhere in character art** (magenta #FF00FF is the chroma-key background of sprite sheets).

## Visual rules
Flat vector, rounded geometry, round caps/joins, soft glow only on active elements, no photo-realism, no tiny details, original work only (no copied logos, characters, brands, living artists' styles), no text inside art (the app draws all text) - **except the wordmark files in the logo prompt**. Radio-station badges are generic shapes, never real station logos (trademarks).
Icons: 24 dp grid, 2 dp stroke, round caps, 4 dp corner radius, `currentColor` tinting.
Motion: calm by default, beat-reactive only while playing; every loop >= 800 ms; a still first frame; "reduce motion" (app setting + system) shows still art; no flashing > 3 Hz.

## Technical contract for delivered assets
- Logo / icons / badges / backgrounds: SVG (only `svg g path rect circle ellipse line polyline polygon defs linearGradient radialGradient stop clipPath mask`, no scripts/images/foreignObject/fonts), plus a 1024x1024 PNG preview each. Light + dark variants where colours differ.
- Android app icon: adaptive layers 432x432 px safe zone 264 px (foreground + background separate), plus a **monochrome** layer for themed icons.
- Characters: PNG sprite sheets, flat #FF00FF background (no alpha, no shadows), 8 frames per row, 512x512 px per frame, identical baseline/scale/registration between frames.
- Size budget: all art together <= 6 MB in the APK (WebP conversion by script, originals kept in `design/`).
- File naming: lowercase, hyphens, `<kind>-<name>-<variant>.<ext>`; a `MANIFEST.md` listing every file.
