# ChatGPT prompt - OS Music round 2: illustrated dancers (StepUp-quality) + fixes

Why: round 1 (brand kit v1) is integrated for the logo/icon. Its dancers were simple vector rigs, the empty states were only small icons, and the wordmark and four icons had defects (see `PENDING_CHATGPT_PROMPTS.md`). This round redraws the dancers as real illustrations in the style of the StepUp character (premium flat-vector, soft two-tone shading, thin saturated outline, light from top-left, whole figure drawn in every frame, seamless registered loops, flat #FF00FF background), and fixes the rest. Self-contained: paste the fenced block into a NEW chat (or the old one; if the old sheets are there keep the brand identical).

```
You are a senior character illustrator, animator and brand designer. I need you to GENERATE IMAGES with your image-generation tool (if you cannot, tell me now and stop) and use your code tool only to cut, align, validate and package. This is a new conversation: everything you need is here. Work in stages and WAIT for my "continue" between stages. Show every image you generate (full size plus a small preview), never only describe it. Never claim a file or a check that did not happen; list honestly anything off-model, clipped or uneven.

## 0. THE APP AND THE LOOK
"OS Music" is a personal Android music app (Hebrew first, right-to-left; English equal): Israeli radio, YouTube songs, a smart library, widgets, a beat-reactive equalizer. Little cartoon DANCERS dance to the beat inside the app (shown 96-300 px, sometimes 400 px) and as tiny stills on a home-screen widget (96 px). They must read perfectly at 96 px.
Brand palette: night #0b0a1f, surface #17153a, violet #7c3aed, cyan #22d3ee, amber #fbbf24, coral #fb7185, mint #34d399, ink #f4f1ff. Personality: alive, glowing, playful. NEVER use magenta/pink-purple (#FF00FF family) on any character, because #FF00FF is my chroma-key background.
STYLE (copy the quality of a premium sports-app mascot, like a friendly athlete companion): premium FLAT-VECTOR illustration with SOFT SHADING: clean rounded shapes, subtle two-tone shadows, a gentle rim light, light always from the TOP-LEFT, consistent line weight with a THIN OUTLINE in a deep saturated darker tone of each fill (never pure black), rounded corners everywhere. Stylised proportions: about 3.5-4 heads tall for the humanoid ones, a big expressive head, a clear line of action in every pose. Faces: big dot-or-oval eyes with a highlight, small eyebrows, a friendly mouth that changes with the pose (smile, open-mouth shout, sleepy), no realistic nose. NOT a toy blob, NOT a stick figure, NOT flat clip-art, NOT realistic. No text, no letters, no numbers, no brand logos anywhere. Originality: nothing copied from any mascot, brand, film, game character or living artist.
Must look good on dark (#0b0a1f) AND light (#f7f5ff) backgrounds: mid-tone outlines, no big pure-white or pure-black areas.

## STAGE 1 - FIXES TO THE VECTOR KIT (quick, SVG)
Allowed SVG elements ONLY: svg g path rect circle ellipse line polyline polygon defs linearGradient radialGradient stop clipPath mask; no scripts/images/foreignObject/fonts/filters; each file < 40 KB; palette only.
1. WORDMARK "OS Music" (exact text, Latin letters in both languages) redrawn as FILLED OUTLINED shapes (not strokes): bold rounded geometric friendly lettering, normal even letter spacing and kerning, a clearly round letter "O" that cannot be mistaken for a zero (make it wide and round), "Music" slightly lighter than "OS". Horizontal and stacked lockups, for dark and for light backgrounds, using this symbol: a cyan ring with a play-triangle in a circle flanked by three equalizer bars on each side (the existing OS Music symbol); keep it identical. Add a subtle violet->cyan 135-degree gradient on the symbol ring and a soft amber glow on the play-triangle.
2. FOUR ICONS (24 px grid, 2 px stroke, round caps, currentColor, no text/numbers): rewind-10 and forward-30 as a circular arrow (counter-clockwise / clockwise) with a small play-style chevron inside, clearly different from each other and from fast-forward; repeat (two arrows chasing around a rounded rectangle); repeat-one = repeat with a solid dot in the centre. The app adds the numbers as labels.
Then deliver a MANIFEST and a VALIDATION list. Stop.

## STAGE 2 - THE CAST: FOUR ILLUSTRATED DANCERS (concepts)
Four original, funny, cute, lovable dancers with distinct silhouettes at 96 px (keep the names and personalities from round 1 but redraw them fully as illustrations):
 1. BEANIE - a plump bean-shaped hero in big over-ear headphones, cyan body, violet headphones, cheerful; small stubby arms and legs, chunky sneakers.
 2. NOODLE - very tall, bendy and loose-limbed, amber, a long violet scarf that flows with movement, calm cool grin, big sneakers.
 3. PIP - a tiny round bird-like character, mint, a golden feather crest, a small beak, big sparkly eyes, quick and bouncy.
 4. BOXY - a friendly square robot, violet, a speaker-grille belly with glowing cyan bars, a glowing amber antenna ball, hinged limbs with rounded joints, comic stiff-then-groovy energy.
Each wears a few accessories that match the app (sneakers, a wristband, a headband or a tiny cap), no logos. For each: front, three-quarter and side view, and a row of 6 expressions (neutral, happy, laughing, shouting-with-joy, sleepy, proud), on flat #FF00FF. One image per character plus one line-up of all four at the same scale next to a 96 px preview on dark and on light. I will say what to change. Stop.

## STAGE 3 - FINAL MODEL SHEETS (after I choose/fix)
For each character: turnaround (front, three-quarter, side, back), exact hex palette, 6 expressions, accessory close-ups, plus the character at 96 px and 192 px on dark and on light. Stop.

## STAGE 4 - THE DANCE ANIMATIONS (one character at a time; start with BEANIE, then wait for "continue" for NOODLE, PIP, BOXY)
RULE: draw the WHOLE character in every frame with image generation, exactly like the approved model sheet. Do NOT build frames by rotating separate parts. One animation = ONE image, 8 cells in a 4 x 2 grid (cell 512 x 512, sheet 2048 x 1024), flat solid #FF00FF background, no gradients, no ground line, no shadow, no glow, no motion lines; effects (music notes, sparkles, sweat drops) are SOLID OPAQUE shapes inside the cell and never magenta.
REGISTRATION for every frame: lowest sole at y = 470 except in flight frames; centre of the body at x = 256 (the belt/centre of mass), no drift; the same scale in every frame: standing height sole-to-top = 400 px for Beanie, 440 for Noodle, 320 for Pip, 380 for Boxy (+-3 %); a safe margin >= 24 px; nothing touches the cell edge. Camera: front view for the dances (a slight three-quarter is fine), the same in all frames of a loop.
SEAMLESS LOOPS: frame 8 must flow into frame 1. For the 8-frame dances, frames 5-8 are the exact left/right mirror of frames 1-4 (limbs swapped, same proportions).
The loops (each one image):
 a) BOUNCE (easy beat, 1.2 s): knees bend and straighten, a small head nod, arms pumping alternately low, a happy smile.
 b) SWAY (slow, 1.6 s): weight shifts side to side, hips lead, arms sweep slowly overhead like holding a lighter, eyes half closed, relaxed.
 c) GROOVE (1.2 s): side step right-together-left-together with a big arm wave, shoulder bounce, a cool grin; the steps must be clearly visible at 96 px.
 d) HYPE (fast, 0.8 s): jumps with both arms up, two flight frames with both feet clearly off the ground, a big open-mouth shout of joy.
 e) IDLE-LISTEN (1.6 s): standing, head bobbing slightly, one hand at the headphone/ear (or the equivalent for the character), a finger snap on frame 5, a blink on frame 3.
 f) CELEBRATE (one-shot, 8 frames): crouch, take-off, apex with a big laugh, descent, landing squash, then a victory pose held on frames 7-8.
 g) SINGING (4 frames used + 4 spare, loop): singing into an imaginary microphone with the mouth shapes changing, one hand holding a fist like a mic.
 h) POSES (one sheet, 8 cells, still): wave, thumbs-up, listening with eyes closed, pointing to the right, finger on lips "shh", sitting hugging the knees, sleeping lying on its side on a small cushion with solid "z" marks, taking a bow.
Self-check BEFORE you send each sheet, using your code tool, and report the numbers: per frame the sole baseline y, the body-centre x, the standing height and the bounding box; maximum deviation allowed: baseline +-4 px (not in flight frames), centre x +-6 px, height +-3 %. Confirm frame 5 mirrors frame 1 and frame 8 leads into frame 1, and that the background is exactly #FF00FF with no other pixel of that colour on the character. If a frame breaks the loop or is off-model, regenerate that sheet before showing it. Also give me a check strip (the 8 frames side by side at 25 %) and, if you can, an animated GIF of each loop. Name files `char-<name>-<loop>.png` (bounce, sway, groove, hype, idle, celebrate, singing, poses). (I will take the 96 px widget stills from the groove and hype frames, so no extra sheet is needed.)

## STAGE 5 - ILLUSTRATED EMPTY STATES (6 scenes, after the cast is approved)
Full scenes 720 x 540 px PNG (opaque, rounded-corner safe: keep important content 40 px from the edges), one on a dark night background and one on a light background each (12 files), featuring the approved dancers in the same illustrated style, kind and funny, never alarming, with soft glow and floating solid music notes: (1) empty library - Pip sitting next to an open empty music box; (2) no search results - Noodle with a magnifying glass looking puzzled; (3) offline - Boxy holding a loose plug with a tiny cloud and a sleepy face; (4) YouTube error - Beanie holding a gently broken sound wave with an apologetic smile; (5) no radio station - Beanie turning a radio dial and hearing static (solid squiggle); (6) nothing scheduled - Pip asleep on a big calm alarm clock. No text anywhere.

## FINAL STAGE - FULL MANIFEST of every file of every stage (grouped by stage, with pixel sizes) and one last honest VALIDATION summary.

Begin with Stage 1 only.
```
