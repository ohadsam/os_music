#!/usr/bin/env python3
"""Turn the ChatGPT dancer sheets (2048x1024, 4x2 cells of 512 on flat #FF00FF) into app sprites.
Usage: python3 -I scripts/make-dancers.py <dir with <char>/<anim>/char-<char>-<anim>.png or sheets/> <out assets dir>
Per frame: key the magenta out (un-mixing edge pixels), align the body centre to x=256 and grounded soles to y=470 (cap on the shift),
scale to 256x256 cells, write one 1024x512 WebP per character+animation. The sources stay out of the repo (design/ keeps the kit only)."""
import sys, glob, os, re
import numpy as np
from PIL import Image

CELL, OUT = 512, 256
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

def main(src, dst):
    os.makedirs(dst, exist_ok=True)
    total = 0
    for f in sorted(glob.glob(os.path.join(src, "**", "char-*.png"), recursive=True)):
        mt = re.match(r"char-(\w+?)-(\w+)\.png$", os.path.basename(f))
        if not mt or "transparent" in f: continue
        im = Image.open(f)
        if im.size != (2048, 1024): continue
        who, anim = mt.groups()
        sheet = Image.new("RGBA", (OUT * 4, OUT * 2))
        for i in range(8):
            cell = im.crop(((i % 4) * CELL, (i // 4) * CELL, (i % 4) * CELL + CELL, (i // 4) * CELL + CELL))
            fr = align(key(cell), still=(anim == "poses" and i in (5, 6)))
            sheet.paste(Image.fromarray(fr.astype(np.uint8), "RGBA").resize((OUT, OUT), Image.LANCZOS), ((i % 4) * OUT, (i // 4) * OUT))
        p = os.path.join(dst, f"{who}-{anim}.webp")
        sheet.save(p, "WEBP", quality=82, alpha_quality=90, method=6)
        total += os.path.getsize(p); print(p, os.path.getsize(p))
    print("total KB", total // 1024)

if __name__ == "__main__": main(sys.argv[1], sys.argv[2])
