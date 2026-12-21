"""Turn raw Flow PNGs into demo art: crop off the corner sparkle, fix aspect, save WebP."""
import os, sys
from PIL import Image

raw, out = sys.argv[1], sys.argv[2]
os.makedirs(out, exist_ok=True)
LANCZOS = Image.Resampling.LANCZOS

def save(im, name, size):
    im.resize(size, LANCZOS).save(os.path.join(out, name + ".webp"), "WEBP", quality=80, method=6)

for f in sorted(os.listdir(raw)):
    if not f.endswith(".png"):
        continue
    name = f[:-4]
    im = Image.open(os.path.join(raw, f)).convert("RGB")
    W, H = im.size
    m = round(0.21 * min(W, H))  # the sparkle sits ~0.13-0.20 x short side in from the bottom-right corner
    if name.endswith("-wide"):
        # Keep 16:9: drop the right strip, centre vertically.
        cw = W - m; ch = round(cw * 9 / 16); y0 = (H - ch) // 2
        im = im.crop((0, y0, cw, y0 + ch))
        save(im, name, (1920, 1080))
        if name != "ambient-wide":
            save(im, name + ".sm", (640, 360))
    elif name.endswith("-poster"):
        # 3:4 -> 2:3: drop the bottom strip, centre horizontally.
        ch = H - m; cw = round(ch * 2 / 3); x0 = (W - cw) // 2
        save(im.crop((x0, 0, x0 + cw, ch)), name, (400, 600))
    elif name.endswith("-square"):
        ch = H - m; x0 = (W - ch) // 2
        save(im.crop((x0, 0, x0 + ch, ch)), name, (480, 480))
    else:
        print("skip", f); continue
    print("ok", name, (W, H))
