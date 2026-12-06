#!/usr/bin/env python3
"""Turn the ChatGPT dancer sheets (2048x1024, 4x2 cells of 512 on flat #FF00FF) into app sprites.
Usage: python3 -I scripts/make-dancers.py <dir with <char>/<anim>/char-<char>-<anim>.png or sheets/> <out assets dir>
Per frame: key the magenta out (un-mixing edge pixels), align the body centre to x=256 and grounded soles to y=470 (cap on the shift),
scale to 256x256 cells, write one 1024x512 WebP per character+animation. The sources stay out of the repo (design/ keeps the kit only)."""
import sys, glob, os, re
import numpy as np
from scipy import ndimage as ndi  # pip install scipy (only this tool needs it)
from PIL import Image

CELL, OUT = 512, 256
SPECK = 250  # px at 512; the smallest real shape (a spark) is far larger
BG = np.array([255, 0, 255], float)

def key(cell):
    a = np.asarray(cell.convert("RGB"), float)
    d = np.sqrt(((a - BG) ** 2).sum(2))
    alpha = np.clip((d - 45) / 90, 0, 1)
    out = np.zeros(a.shape[:2] + (4,), float)
    safe = np.maximum(alpha, 1e-3)[..., None]
    rgb = np.where(alpha[..., None] < 1, (a - (1 - alpha[..., None]) * BG) / safe, a)
    out[..., :3] = np.clip(rgb, 0, 255); out[..., 3] = alpha * 255
    # pixels that are almost fully keyed carry no colour worth keeping
    out[alpha < 0.02] = 0
    # the sheets carry stray specks (dust left by the generator): drop every island under SPECK pixels, with its soft edge, so the measured box is the character
    lab, n = ndi.label(alpha > 0.5, structure=np.ones((3, 3)))
    if n:
        sizes = ndi.sum(alpha > 0.5, lab, range(1, n + 1))
        boxes = ndi.find_objects(lab)
        # also drop thin frame lines the generator sometimes leaves around a cell: a big box with almost nothing inside
        junk = [i + 1 for i, z in enumerate(sizes) if z < SPECK or z / max(1, (boxes[i][0].stop - boxes[i][0].start) * (boxes[i][1].stop - boxes[i][1].start)) < 0.04]
        small = np.isin(lab, junk)
        out[ndi.binary_dilation(small, iterations=3)] = 0
    return out

def shift(img, dx, dy):
    h, w = img.shape[:2]
    res = np.zeros_like(img)
    xs, xd = (max(0, -dx), max(0, dx)); ys, yd = (max(0, -dy), max(0, dy))
    wv, hv = w - abs(dx), h - abs(dy)
    if wv > 0 and hv > 0: res[yd:yd + hv, xd:xd + wv] = img[ys:ys + hv, xs:xs + wv]
    return res

def align(img, still):
    m = img[..., 3] > 128
    ys, xs = np.where(m)
    if len(ys) == 0: return img
    top, bot = ys.min(), ys.max()
    band = (ys >= top + 0.3 * (bot - top)) & (ys <= top + 0.7 * (bot - top))
    cx = int(np.median(xs[band])) if band.any() else int(np.median(xs))
    dx = int(np.clip(256 - cx, -40, 40)) if not still else int(256 - (xs.min() + xs.max()) // 2)
    dy = int(np.clip(470 - bot, -10, 10)) if bot >= 458 else 0
    return shift(img, dx, dy)

# Sheets whose frames come at different scales and float above the line (found by the checks): scale every frame to the median body height and stand it on y=470.
NORMALISE = set()
# Sheets drawn too small (character ~255 px of 512 instead of ~360): one scale for the whole sheet (keeps crouch and jump heights), the lowest sole on y=470.
NORMALISE_SHEET = {"mochi-hype": 360, "mochi-sway": 360, "cloudy-idle": 400, "cloudy-celebrate": 400, "cloudy-singing": 400, "cloudy-poses": 400}

def normalise(img):
    m = img[..., 3] > 128
    ys, xs = np.where(m)
    if len(ys) == 0: return img, 0
    return img, ys.max() - ys.min()

def rescale(frames):
    hs = [normalise(f)[1] for f in frames]; med = float(np.median(hs)); out = []
    for f, h in zip(frames, hs):
        k = med / h if h else 1.0
        if abs(k - 1) > 0.03:
            im = Image.fromarray(f.astype(np.uint8), "RGBA"); n = int(round(512 * k))
            big = np.asarray(im.resize((n, n), Image.LANCZOS), float)
            canvas = np.zeros_like(f); o = (512 - n) // 2
            if n >= 512: canvas = big[-o:-o + 512, -o:-o + 512] if o else big
            else: canvas[o:o + n, o:o + n] = big
            f = canvas
        ys, xs = np.where(f[..., 3] > 128)
        out.append(shift(f, 0, int(470 - ys.max())) if len(ys) else f)
    return out

def rescale_sheet(frames, target):
    hs = [normalise(f)[1] for f in frames]; k = target / float(np.median(hs)); out = []
    for f in frames:
        n = int(round(512 * k)); big = np.asarray(Image.fromarray(f.astype(np.uint8), "RGBA").resize((n, n), Image.LANCZOS), float)
        canvas = np.zeros_like(f); o = (n - 512) // 2
        if o >= 0: canvas[:, :] = big[o:o + 512, o:o + 512]   # drawn too small: scale up and crop the empty margin
        else: canvas[-o:-o + n, -o:-o + n] = big            # drawn too big: scale down and centre
        out.append(canvas)
    low = max(np.where(c[..., 3] > 128)[0].max() for c in out)
    return [shift(c, 0, 470 - low) for c in out]

def main(src, dst):
    os.makedirs(dst, exist_ok=True)
    total = 0
    for f in sorted(glob.glob(os.path.join(src, "**", "char-*.png"), recursive=True)):
        mt = re.match(r"char-(\w+?)-(\w+)\.png$", os.path.basename(f))
        if not mt or "transparent" in f: continue
        im = Image.open(f)
        # round-5 sheets came out of the generator at 1774x887 (same 4x2 layout): bring them to the 2048x1024 grid first (the sprites end up at 256 px cells, so nothing is lost)
        if im.size in ((1774, 887), (1536, 768)): im = im.convert("RGB").resize((2048, 1024), Image.LANCZOS)
        if im.size != (2048, 1024): continue
        who, anim = mt.groups()
        sheet = Image.new("RGBA", (OUT * 4, OUT * 2))
        cells = [key(im.crop(((i % 4) * CELL, (i // 4) * CELL, (i % 4) * CELL + CELL, (i // 4) * CELL + CELL))) for i in range(8)]
        if f"{who}-{anim}" in NORMALISE: cells = rescale(cells)
        if f"{who}-{anim}" in NORMALISE_SHEET: cells = rescale_sheet(cells, NORMALISE_SHEET[f"{who}-{anim}"])
        for i in range(8):
            fr = align(cells[i], still=(anim == "poses" and i in (5, 6)))
            sheet.paste(Image.fromarray(fr.astype(np.uint8), "RGBA").resize((OUT, OUT), Image.LANCZOS), ((i % 4) * OUT, (i // 4) * OUT))
        p = os.path.join(dst, f"{who}-{anim}.webp")
        sheet.save(p, "WEBP", quality=82, alpha_quality=90, method=6)
        total += os.path.getsize(p); print(p, os.path.getsize(p))
    print("total KB", total // 1024)

if __name__ == "__main__": main(sys.argv[1], sys.argv[2])
