# Art inbox

Raw art from ChatGPT, kept here until it is integrated (P12). Nothing in the app uses these files yet.

- `round7-compact/` (received 2026-12-05; replaces the earlier partial kit): 11 holiday symbols, 16 covers, the logo layers, and 16 dance sheets (Mochi and Cloudy: bounce, sway, groove, hype, idle, celebrate, singing, poses; 2048x1024, 4x2 cells, magenta background).
  Its own `QA-REPORT.md` says NOT production approved:
  - Cloudy idle, celebrate, singing and poses are low-resolution drafts (extracted from one composite image, upscaled): visibly soft and jagged on the sheet.
  - Frame-5 mirror, 8-to-1 loop continuity, sole baseline and sizes are not verified (the QA CSVs only measure bounding boxes).
  - Covers are upscaled crops (soft). Palette is not certified.
  - The source logo has SIX sound bars (the prompt said five): the splash must use six.
- Before integrating: our own pipeline check (keying magenta, baseline and centre per frame, mirror and loop tests) in `:core`/scripts, then a look at every frame on a phone-size preview.
