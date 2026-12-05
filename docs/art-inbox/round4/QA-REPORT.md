# SoundLikeIt — round 4 pixel / artifact QA

## Performed
- Existing Round 7 ZIP enumerated (60 entries), and source logo retained rather than redesigned.
- Wordmark exact source text checked programmatically: `SoundLikeIt` (11 characters, uppercase S/L/I). The built SVG contains 11 glyph outline paths.
- SVG checked for allowed tags: svg, defs, linearGradient, stop, g, path, with no text or font declarations.
- Two horizontal wordmark PNGs at 2048×512, stacked at 1024×1024; upper left pixel alpha 0 for all three.
- Preview comparisons generated with 24/32/48 pixel-size glyphs against dark and light backgrounds. No human legibility test guaranteed.
- Six holiday PNGs validated as 512×512 with transparent corner.
- Six sound-bar source layer geometry available from source PNG alpha bounds in logo-bar-geometry.csv.
- Existing logo GIF verified at 480×480, 15 frames, 1500 milliseconds.
- Archive integrity test run after packaging.

## Outstanding / limitations
- Source-connected image generation was unavailable for new raster illustration. Thus **six animation replacements, sixteen independent cover paintings, and five holiday redrafts were not created**.
- The stacked logo is a composition of the existing approved symbol plus generated vector letterforms; not an independently rendered whole image.
- Wordmark outlines were produced using installed DejaVu Sans Bold paths; rasterized at final resolution; no font files bundled.
- Exact sole positions, mirror-frame equality, connected-component dust checks and animation loop polish were NOT verified. No such claims are made.
- Exact hues of glow are a distribution of translucent samples; not a single hex. See logo-color-audit.md.
- Symbol composition fits SoundLikeIt semantically, with headphone-like circle, play and sound columns. No changes to approved symbol.
