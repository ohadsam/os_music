# ChatGPT prompt - OS Music round 3: holiday and cover art, two new dancers, animated logo parts

Use in a brand-new chat. Before pasting, attach these reference images (they are in the repo): `app/src/main/res/drawable-nodpi/logo_symbol.png` and, from `app/src/main/assets/dancers/`, `beanie-groove.webp`, `noodle-groove.webp`, `pip-groove.webp`, `boxy-groove.webp`.
Work in stages: paste the whole prompt, answer "continue" after each stage.

---

You are the art director and illustrator for "OS Music", a personal Android music app (Hebrew first, right-to-left; English equal). I attached the app's logo symbol and the four existing dancing characters (Beanie, Noodle, Pip, Boxy). Match their style exactly: premium FLAT-VECTOR illustration with soft two-tone shading, rounded shapes, thick friendly outlines, light from the top-left, cute and funny, no photo-realism, no text or letters inside the art, original work only (no copied brands, characters or logos).

PALETTE (use only these families): background night #0B0A1F, surface #17153A, violet #7C3AED, cyan #22D3EE, amber #FBBF24, coral #FB7185, mint #34D399, ink/white #F4F1FF. Allowed gradient: violet to cyan at 135 degrees. NEVER use magenta (#FF00FF) in any art: it is the chroma-key background of character sheets.

GENERAL RULES: every image is made with image generation as a whole picture (do not assemble parts with code, except the check-numbers). After every stage show the images, report the numbers asked for, and STOP until I write "continue". If something is off-model or misaligned, fix it before showing it. Name files lowercase with hyphens.

## STAGE 1 - HOLIDAY SYMBOLS (11 pictures)
One friendly illustrated symbol per holiday, 512 x 512 px PNG with a TRANSPARENT background, the symbol centred with a 40 px margin, readable at 56 px, no text:
rosh-hashana (apple and honey jar), yom-kippur (a calm white dove), sukkot (a sukkah with a palm branch and etrog), simchat-torah (a Torah scroll with a ribbon), hanukkah (a nine-branch menorah with glowing flames), tu-bishvat (a young tree with fruit), purim (a masquerade mask with a small groggers rattle), pesach (a matzah with a wine cup), independence-day (a waving blue-and-white flag on a pole, simple, no emblem), lag-baomer (a small bonfire with a bow and arrow), shavuot (wheat stalks with a milk-and-fruit basket).
Each uses one dominant colour from the palette (rosh-hashana coral, yom-kippur white and soft grey-blue, sukkot mint, simchat-torah violet, hanukkah cyan, tu-bishvat mint, purim violet and amber, pesach coral, independence-day cyan, lag-baomer amber, shavuot amber) so they work on dark and light backgrounds (use a darker outline on the light parts). Also show a contact sheet of all 11 at 56 px on dark #0B0A1F and on light #F7F5FF. Files: `holiday-<name>.png`. Stop.

## STAGE 2 - COVER ART FOR PLAYLISTS AND FOLDERS (16 covers)
Square covers, 512 x 512 px PNG, OPAQUE, a rounded-square look is added by the app (so keep important content 48 px from the edges), each a bold simple scene with a violet/cyan/coral/amber/mint gradient background and ONE clear symbol, no text:
kids (a teddy bear with headphones), driving (a road with a car and music notes), party (a disco ball and confetti), calm (a moon over still water), workout (a dumbbell with a flame), sleep (a crescent moon with a sleeping cloud), family (a house with a heart), road-trip (a mountain road at sunset), morning (a sunrise over a coffee cup), evening (a city skyline at dusk), love (two hearts with a note), dance (dancing shoes with sparkles), classic (a violin), rock (an electric guitar), hebrew-songs (a drum and a small olive branch), favorites (a big glowing heart). Provide a contact sheet at 96 px on dark and light. Files: `cover-<name>.png`. Stop.

## STAGE 3 - TWO NEW DANCERS (concepts, then the dances)
Two new original characters with distinct silhouettes at 96 px, in the same family as the four attached:
5. MOCHI - a soft round cat-like blob in coral #FB7185 with tiny triangle ears, a curly tail, a little cream belly patch, sleepy-happy eyes, chunky sneakers, a small bell on a yellow collar (a warm, playful, slightly lazy groover).
6. CLOUDY - a fluffy white-and-pale-violet (#EDE9FE) cloud with a darker violet #6D28D9 outline (so it stands out on light backgrounds), a tiny rainbow scarf made only from palette colours, rosy cheeks (coral, never magenta), big joyful eyes, short arms, sneakers (a floaty, dreamy, bouncy character).
First show concept art of both: front, three-quarter and side view, six expressions (neutral, happy, laughing, shouting-with-joy, sleepy, proud) on flat solid #FF00FF, and a line-up of the six characters (the four attached plus the two new) at the same scale, with a 96 px preview on dark and on light. Wait for my choices ("continue" or changes). Then, for MOCHI first and then CLOUDY (one character per message), produce the dance sheets with these exact rules:
- One animation = ONE image, 8 cells in a 4 x 2 grid (cell 512 x 512, sheet 2048 x 1024), flat solid #FF00FF background, no gradients, no ground line, no shadow, no glow, no motion lines. Effects (music notes, sparkles) are solid opaque shapes inside the cell and never magenta.
- Registration in every frame: lowest sole at y = 470 (except flight frames), body centre x = 256, no drift, the same scale in every frame (standing height sole-to-top: Mochi 360 px, Cloudy 400 px, +-3 %), margin >= 24 px, nothing touches the cell edge, front view (a slight three-quarter is fine), same camera in all frames of a loop.
- Seamless loops: frame 8 flows into frame 1; for 8-frame dances frames 5-8 are the exact left/right mirror of frames 1-4.
- The loops: bounce (1.2 s, knees bend, head nod, arms pumping), sway (1.6 s, weight shifts side to side, arms sweep overhead, eyes half closed), groove (1.2 s, side step right-together-left-together with a big arm wave), hype (0.8 s, jumps with both arms up, two flight frames, joyful shout), idle (1.6 s, standing, head bobbing, a finger snap on frame 5, a blink on frame 3), celebrate (one-shot: crouch, take-off, apex with a big laugh, descent, landing squash, victory pose held on frames 7-8), singing (4 frames + 4 spare: singing into an imaginary microphone, mouth shapes changing), poses (one still sheet: wave, thumbs-up, listening with eyes closed, pointing right, finger on lips, sitting hugging knees, sleeping on a small cushion with solid "z" marks, taking a bow).
- Before sending each sheet, run a check with your code tool and report per frame: sole baseline y, body-centre x, standing height, bounding box (limits: baseline +-4 px, centre x +-6 px, height +-3 %); confirm frame 5 mirrors frame 1, frame 8 leads into frame 1, and the background is exactly #FF00FF with no pixel of that colour on the character. Also give a check strip (the 8 frames side by side at 25 %) and, if you can, an animated GIF of each loop.
Files: `char-<name>-<loop>.png` (bounce, sway, groove, hype, idle, celebrate, singing, poses). Do ONE character at a time, wait for "continue" between characters.

## STAGE 4 - THE LOGO SPLASH, BUILT FOR CODE ANIMATION
Take the attached logo symbol (a rounded dark square with a ring and a play triangle between sound bars). I will animate it in code, so deliver the pieces separately, all at the same 1024 x 1024 canvas so they stack exactly:
1. `logo-base.png` - the symbol WITHOUT the sound bars (the dark rounded square, ring, glow and play triangle), transparent outside the rounded square.
2. `logo-bar-1.png` ... `logo-bar-5.png` - each sound bar alone at its resting position and size (transparent elsewhere), same gradient and glow as in the symbol.
3. `logo-bars-svg.svg` - the five bars as simple SVG rounded rectangles (only svg, g, rect, defs, linearGradient, stop, no scripts or filters), same positions, with the exact x, y, width, height of each bar written in a comment, so I can set their heights in code.
4. `logo-splash-preview.gif` - a 1.5 second preview of how it should feel: the symbol fades and scales in (0.4 s), the five bars bounce up and down out of phase to a calm beat for one second, then settle. Never flash faster than 3 times a second.
Report the exact bar positions and sizes in a table. Stop.

## DELIVERY
When everything is approved, give me one zip containing: the files above in folders (holidays, covers, dancers, logo), a `MANIFEST.md` that lists every file with its size in pixels and bytes, and the exact hex palette used for each character. Keep all art together under 12 MB.
