#!/usr/bin/env python3
"""Old against new Twirl, from two runs of scene `twirlclip` (--var look=false / look=true).

    clip.py <old frames dir> <new frames dir> <out.mp4>

Runs are lined up on the frame each burst flings its chips (<name>.chips.txt)."""
import subprocess
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

OLD, NEW, OUT = Path(sys.argv[1]), Path(sys.argv[2]), Path(sys.argv[3])
FONT = ImageFont.truetype("/usr/share/fonts/TTF/DejaVuSans-Bold.ttf", 44)
SMALL = ImageFont.truetype("/usr/share/fonts/TTF/DejaVuSans-Bold.ttf", 32)
# crop round each block in the 1920x1080 frame, 8:9 like half a screen
BLOCKS = [("pumpkin", (135, 345, 695, 975)), ("bookshelf", (720, 135, 1200, 675)), ("redstone ore", (1200, 135, 1680, 675))]


def chips(run, name):
    return [int(v) for v in (run / f"{name}.chips.txt").read_text().split()]


def frame(run, name, i):
    files = run / name
    last = sum(1 for _ in files.glob("f*.png")) - 1
    return Image.open(files / f"f{max(0, min(last, i)):04d}.png").convert("RGB")


def label(draw, x, y, text, font, anchor="mt"):
    draw.text((x, y), text, font=font, fill="white", anchor=anchor, stroke_width=4, stroke_fill="black")


def real_speed():
    a, b = chips(OLD, "twirl-20"), chips(NEW, "twirl-20")
    total = sum(1 for _ in (OLD / "twirl-20").glob("f*.png"))
    for i in range(total):
        # each break lined up on its own chip frame
        k = min(range(len(a)), key=lambda n: abs(i - a[n]))
        out = Image.new("RGB", (1920, 1080), (14, 14, 16))
        for row, (run, j, text) in enumerate(((OLD, i, "BEFORE"), (NEW, i - a[k] + b[k], "AFTER"))):
            panel = frame(run, "twirl-20", j).crop((0, 130, 1920, 930)).resize((1296, 540), Image.LANCZOS)
            out.paste(panel, (312, row * 540))
            label(ImageDraw.Draw(out), 156, row * 540 + 245, text, FONT)
        d = ImageDraw.Draw(out)
        d.line((0, 540, 1920, 540), fill="white", width=3)
        label(d, 1764, 24, "real speed", SMALL)
        yield out


def slow():
    a, b = chips(OLD, "twirl-5"), chips(NEW, "twirl-5")
    for k, (block, box) in enumerate(BLOCKS):
        for offset in range(-105, 85):
            out = Image.new("RGB", (1920, 1080))
            for col, (run, c, text) in enumerate(((OLD, a[k], "BEFORE"), (NEW, b[k], "AFTER"))):
                out.paste(frame(run, "twirl-5", c + offset).crop(box).resize((960, 1080), Image.LANCZOS), (col * 960, 0))
                label(ImageDraw.Draw(out), col * 960 + 480, 28, text, FONT)
            d = ImageDraw.Draw(out)
            d.line((960, 0, 960, 1080), fill="white", width=4)
            label(d, 960, 1030, f"{block}, 4x slower", SMALL, "mm")
            yield out


OUT.parent.mkdir(parents=True, exist_ok=True)
ff = subprocess.Popen(["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", "1920x1080",
                       "-r", "60", "-i", "-", "-c:v", "libx264", "-preset", "medium", "-crf", "16", "-pix_fmt", "yuv420p",
                       "-movflags", "+faststart", str(OUT)], stdin=subprocess.PIPE)
for part in (real_speed, slow):
    for image in part():
        ff.stdin.write(image.tobytes())
ff.stdin.close()
sys.exit(ff.wait())
