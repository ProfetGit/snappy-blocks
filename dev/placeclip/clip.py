#!/usr/bin/env python3
"""Labelled clips of the placing animations and the item landings, from scenes `placeclip` and `slimeclip`.

    clip.py <frames dir> <out dir>

Writes place-styles.mp4 (each style at real speed, then slowed) and item-landing.mp4 (hop beside slime)."""
import subprocess
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

FRAMES, OUT = Path(sys.argv[1]), Path(sys.argv[2])
FONT = ImageFont.truetype("/usr/share/fonts/TTF/DejaVuSans-Bold.ttf", 56)
SMALL = ImageFont.truetype("/usr/share/fonts/TTF/DejaVuSans-Bold.ttf", 32)
STYLES = [("pop", "POP (today)"), ("twirl", "TWIRL"), ("drop", "DROP")]


def frames(name):
    return sorted((FRAMES / name).glob("f*.png"))


def label(draw, x, y, text, font, anchor="mt"):
    draw.text((x, y), text, font=font, fill="white", anchor=anchor, stroke_width=4, stroke_fill="black")


def places():
    for rate, speed in (("20", "real speed"), ("5", "4x slower")):
        for style, title in STYLES:
            files = frames(f"place-{style}-{rate}")
            # slowed: the first three blocks are enough
            if rate == "5":
                files = files[: len(files) * 3 // 5]
            for f in files:
                image = Image.open(f).convert("RGB")
                d = ImageDraw.Draw(image)
                label(d, 960, 30, title, FONT)
                label(d, 960, 100, speed, SMALL)
                yield image


def landings():
    for rate, speed in (("20", "real speed"), ("5", "4x slower")):
        a, b = frames(f"land-hop-{rate}"), frames(f"land-slime-{rate}")
        for i in range(max(len(a), len(b))):
            out = Image.new("RGB", (1920, 1080), (14, 14, 16))
            for row, (files, title) in enumerate(((a, "HOP (today)"), (b, "SLIME"))):
                panel = Image.open(files[min(i, len(files) - 1)]).convert("RGB").crop((240, 180, 1680, 990))
                out.paste(panel.resize((960, 540), Image.LANCZOS), (480, row * 540))
                label(ImageDraw.Draw(out), 240, row * 540 + 240, title, FONT)
            d = ImageDraw.Draw(out)
            d.line((0, 540, 1920, 540), fill="white", width=3)
            label(d, 1680, 24, speed, SMALL)
            yield out


def write(name, images):
    ff = subprocess.Popen(["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", "1920x1080",
                           "-r", "60", "-i", "-", "-c:v", "libx264", "-preset", "medium", "-crf", "18", "-pix_fmt", "yuv420p",
                           "-movflags", "+faststart", str(OUT / name)], stdin=subprocess.PIPE)
    for image in images:
        ff.stdin.write(image.tobytes())
    ff.stdin.close()
    if ff.wait():
        sys.exit(1)


OUT.mkdir(parents=True, exist_ok=True)
write("place-styles.mp4", places())
write("item-landing.mp4", landings())
