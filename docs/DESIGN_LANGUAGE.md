# SoundLikeIt - design language (single source of truth for every ChatGPT prompt)

**Personality (3 words):** alive, glowing, playful. A late-night dance floor that is still easy for anyone to use.
**Audience:** the owner (Android phone, Hebrew-first RTL, English equal). Big targets (>= 48 dp), one primary action per screen.

## Motion and holidays
- The mini player and the player card share their bounds: the card grows out of the bar and shrinks back (no motion at all when the phone has animations off). The mini player is not shown on the player itself.
- On a holiday Home gets one banner (the holiday's two colours as a gradient, its symbol, a short greeting). Fasts and memorial days are never dressed up.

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

## Adaptive rules (0.15.1)
- Below 360 dp width or font scale 1.3: choice rows stack one per line; picture thumbnails shrink to 56x32; header rows with more than a title and a back button split into two rows.
- Never put more than four 52 dp controls in one row; a second row is fine.
- Buttons that carry words (not icons) are full width when two would not fit side by side at 320 dp.

## New look (0.17.0)
- Every screen sits on `AppBackdrop` (a top glow fading into the base colour); the Scaffold is transparent.
- Brand gradient violet `#7C3AED` to blue `#3B82F6` (`BrandBrush`): the main button (`BigButton`, pill, glow), the play button and the "continue" card. Disabled = flat grey.
- Shapes: 14 / 20 / 28 / 32 dp. Headings bold, titles semibold.
- Home tiles: one gradient per source (radio violet-magenta, YouTube red-orange, library teal-blue, playlists green-blue), white text, a large symbol, at least 140 dp high; one column on narrow screens or big fonts.
- Reference apps for the feel: Find My Car (dark gradient, glowing pill button) and StepUp (big numbers, rounded outlined cards, characters).
- `accentOf(key)` gives one of six gradient pairs, stable per key: playlist covers and the player card tint.
- Rows: `rowColors` / `rowBorder` (translucent card, 24 dp). Secondary buttons: soft tonal pill (`OutlinedBtn` keeps its name but is no longer outlined).

- Motion: `AnimatedContent` over a `Dest` (tab or screen+arg+depth) with `navTransition`: deeper = slide in from the end, back = from the start (old on top), player = rises from the bottom, tabs = cross-fade. Screens must read their destination (`d.sub`, `d.arg`), never the live `sub`, so a leaving copy shows its own screen.
- Ambient: the player glow and play button use `rememberAmbient` (picture colour, else `accentOf`). `SoundBars` = playing indicator. The player enters with `ScreenEnter(fromBottom = true)`.
- Chips: `AppChip` in `ui/Common.kt` (replaces the stock FilterChip) - soft pill, chosen = brand gradient with white text.
- Home tiles: gradient + giant faint corner symbol + frosted badge + glow + press-in scale.
