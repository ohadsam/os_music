# ChatGPT prompt - SoundLikeIt round 5: the art that is still missing

Use in a brand-new chat. Attach ALL the images of `docs/art-inbox/round5-references/` (12 files, named `ref-N-...`; also sent as a zip). GOOD = approved style and quality, BAD = shows a defect to avoid, TO-REDO = redraw it.
Work in stages: paste the whole prompt, answer "continue" after each stage.

---

You are the art director and illustrator for "SoundLikeIt" (formerly "OS Music"), a personal Android music app (Hebrew first, right-to-left). The attached images are our approved characters MOCHI (coral cat-like blob with headphones, yellow bell collar, cream belly, curly tail, purple sneakers) and CLOUDY (white-and-pale-violet cloud with headphones, rainbow scarf, blue-white sneakers), the logo symbol and some finished art. Match their style exactly: premium flat-vector illustration, soft two-tone shading, rounded shapes, thick friendly dark outlines, light from the top-left, cute, no text or letters in the art, original work only.

PALETTE families: night #0B0A1F, surface #17153A, violet #7C3AED, cyan #22D3EE, amber #FBBF24, coral #FB7185, mint #34D399, white #F4F1FF. NEVER use magenta (#FF00FF) inside any art: it is the chroma-key background of the character sheets.

IMPORTANT, READ FIRST: the previous chat could not generate new images and silently delivered nothing for these items. Every picture below must be a NEW picture made with image generation, drawn at its native size. If you cannot generate images in this chat, say so in your very first message and STOP: do not substitute crops, enlarged small images, code-drawn shapes or re-used files. After every stage show the images and the numbers asked for, then wait for "continue". Never claim a check you did not run on the real pixels.

## STAGE 1 - SIX DANCE SHEETS (one sheet per message)
Each sheet is ONE image, 2048 x 1024 px, 8 cells in a 4 x 2 grid (cell 512 x 512), background exactly flat #FF00FF in every pixel that is not the character.
1. `char-mochi-sway.png` - 1.6 s loop, weight shifts side to side, arms sweep overhead, eyes half closed. Defect before: frames of different sizes, feet floating at y about 415.
2. `char-mochi-hype.png` - 0.8 s loop, jumps with both arms up, two flight frames, joyful shout. Defect before (see ref-5): the character was only about 255 px tall and a thin dark rectangle was drawn around every cell.
3. `char-cloudy-idle.png` - 1.6 s, standing, head bobbing, a finger snap on frame 5, a blink on frame 3.
4. `char-cloudy-celebrate.png` - one-shot: crouch, take-off, apex with a big laugh, descent, landing squash, victory pose held on frames 7-8.
5. `char-cloudy-singing.png` - frames 1-4 sing into an imaginary microphone with changing mouth shapes, frames 5-8 a calm repeat with a different head angle.
6. `char-cloudy-poses.png` - still poses: wave, thumbs-up, listening with eyes closed, pointing right, finger on lips, sitting hugging knees, sleeping on a small cushion with solid "z" marks (keep the WHOLE cushion and cloud inside the cell, at least 24 px margin), taking a bow.
Cloudy sheets 3-6 before were low resolution (see ref-6): draw them as crisp as ref-3 (the good Cloudy hype sheet).
Rules for ALL six:
- Registration in every cell: lowest sole at y = 470 (only jump frames may be higher), body centre x = 256, no drift, the SAME scale in every frame: standing height sole-to-top of head 360 px for Mochi, 400 px for Cloudy (+-3 %). Crouches and jumps keep that scale.
- Nothing but the character and solid opaque effects (notes, sparkles, "z", at least 30 px big, never magenta): no rectangle, border, guide line, shadow, glow, gradient, dust, speck or stray pixel anywhere.
- Seamless loops: frame 8 flows into frame 1; for 8-frame loops (sway, idle) frames 5-8 are the exact left/right mirror of frames 1-4.
- Before sending each sheet, run a check with your code tool on the REAL pixels and report per frame: lowest-sole y, body-centre x, standing height, bounding box of the character only, and the list of any non-#FF00FF connected shape smaller than 250 px (must be none). Limits: sole +-4 px, centre +-6 px, height +-3 %. Also a check strip (8 frames side by side at 25 %).

## STAGE 2 - 16 COVERS AT TRUE QUALITY
Square covers, 512 x 512 px PNG, opaque, each its OWN picture drawn at 512 px (the current set, ref-9, was cut from one small image and is soft). Content 48 px from the edges, one bold simple scene with one clear symbol, a violet/cyan/coral/amber/mint gradient background, same outlined style, no text:
kids (teddy bear with headphones), driving (a road with a car and music notes), party (disco ball and confetti), calm (a moon over still water), workout (a dumbbell with a flame), sleep (a crescent moon with a sleeping cloud), family (a house with a heart), road-trip (a mountain road at sunset), morning (a sunrise over a coffee cup), evening (a city skyline at dusk), love (two hearts with a note), dance (dancing shoes with sparkles), classic (a violin), rock (an electric guitar), hebrew-songs (a drum with an olive branch), favorites (a big glowing heart). Files `cover-<name>.png`. Do 8 per message. Then a contact sheet at 96 px on dark and light. Report each file's pixel size. Stop.

## STAGE 3 - FIVE HOLIDAY SYMBOLS TO REDRAW
512 x 512 PNG, transparent background, symbol centred with a 40 px margin, readable at 56 px, no text, same quality and outline as ref-10 and ref-11 (GOOD), each drawn independently (ref-12 is a weak one). Darker outline so it works on dark and light backgrounds:
purim (a masquerade mask with a small rattle, violet and amber), pesach (a matzah with a wine cup, coral), independence-day (a waving blue-and-white flag, no emblem, cyan), lag-baomer (a small bonfire with a bow and arrow, amber), shavuot (wheat stalks with a milk-and-fruit basket, amber). Files `holiday-<name>.png`. Confirm each PNG has real alpha (corner pixel alpha 0) and list the alpha bounding box. Contact sheet at 56 px on dark #0B0A1F and light #F7F5FF. Stop.

## STAGE 4 - A DESIGNED WORDMARK (optional upgrade)
The name is exactly "SoundLikeIt" (S-o-u-n-d-L-i-k-e-I-t). The current wordmark (ref-8) is a stock bold font and looks generic. Draw a real wordmark: friendly rounded geometric lettering that matches the logo symbol (ref-7) with its ring and sound bars (for example the dot or a stroke of a letter echoing a sound bar; the "Like" part may be coral #FB7185 or amber, the rest a violet-to-cyan gradient). The capital I must be clearly different from the lowercase l (give the I serifs or a slab). Deliver `wordmark-horizontal.png` (2048 x 512, transparent, for dark), `wordmark-horizontal-light.png` (same with a darker outline), `wordmark-stacked.png` (1024 x 1024 with the unchanged symbol above) and a contact sheet at 24, 32, 48 px height on dark and light. Spell it back letter by letter. This is the ONLY text allowed in any art. Stop.

## DELIVERY
When everything is approved: one zip with ONLY the new files, same names, in folders (dancers/mochi, dancers/cloudy, covers, holidays, wordmark) and a `MANIFEST.md` listing each file's size in pixels and bytes and saying honestly which checks were run on real pixels and which were not.
