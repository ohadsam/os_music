# ChatGPT prompt 3 - OS Music dancers (cartoon characters + dance sprite sheets)

Paste after the logo round. Staged, wait for "continue". Lessons from earlier rounds are built in: flat magenta key background (no alpha), identical registration between frames, no cross-dissolved in-betweens.

```
You are the character designer for the Android music app "OS Music". Create FOUR original, funny, cute cartoon dancers (chibi proportions: big head, small body, expressive faces, thick clean outlines) that dance to the beat. ORIGINAL WORK ONLY: no existing characters, mascots, brands, celebrities, or living artists' styles; free to use. Family-friendly, no sexualised poses, no logos, no text. Each has a distinct silhouette so they are told apart at 96 px: (1) "Beanie" - a round bean-shaped character with big headphones; (2) "Noodle" - a very tall, bendy, noodle-limbed character in a scarf; (3) "Pip" - a tiny round bird-like character with a feather crest; (4) "Boxy" - a square robot-ish character with a speaker-grille belly and antenna that glows. Colours only from: violet #7c3aed, cyan #22d3ee, amber #fbbf24, coral #fb7185, mint #34d399, ink #f4f1ff, outline #14122e, skin tones may be any natural/neutral tone. NEVER use magenta/pink-purple (#FF00FF family) anywhere on a character, because #FF00FF is the background key colour.

STAGE 1 - CONCEPT + MODEL SHEET: one sheet with the four characters, front view, neutral pose, on flat #FF00FF, plus the same four in a happy pose. Then stop.

STAGE 2 - DANCE LOOPS. After "continue", for EACH character deliver 4 dance styles as PNG sprite-sheet rows: bounce (easy beat), sway (slow), groove (side steps and arm waves), hype (jumps, fast). Each style = ONE ROW of exactly 8 frames, frame size 512x512 px (row = 4096x512), flat #FF00FF background, no alpha, no shadow, no glow, no motion lines. A perfect LOOP: frame 8 flows into frame 1. Identical ground baseline, scale and horizontal centre in every frame (like a registered animation cell); the character stays inside the frame with 24 px margin; limbs never clipped. No in-between blur; each frame is a crisp drawn pose. Frame 1 is a calm, readable still pose (used for reduced motion).

STAGE 3 - EXTRAS per character: 1 "idle/waiting" row (8 frames, gentle breathing and a blink), 1 "celebrate" row (8 frames), and 3 single poses (512x512): wave, sleeping (for the sleep timer), thumbs-up. Same rules.

STAGE 4 - WIDGET STILLS: for each character, 4 still poses (256x256, transparent-free, same magenta key) meant for a home-screen widget that swaps pose slowly: stand, left-step, right-step, arms-up.

VALIDATION after every stage, honestly: list any frame where a limb is clipped, scale/baseline drifts, magenta appears on the character, or the loop does not close. Name files `char-<name>-<style>.png` (lowercase), and end with a MANIFEST. Do not claim fixes you did not make.
```
