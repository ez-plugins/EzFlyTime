#!/usr/bin/env python3
"""Builds the listing images from raw in-game screenshots (listings/images/raw).

Usage: python3 make_images.py
Raw screenshots are untouched 3440x1417 F2 captures from Minecraft 26.4.1.
"""
import os
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
RAW = os.path.join(HERE, "raw")


def font(size):
    for path in (
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
    ):
        if os.path.exists(path):
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def label(img, text, xy, anchor_xy=None, size=44):
    """Draw a rounded label box at xy, optionally with a line to anchor_xy."""
    d = ImageDraw.Draw(img, "RGBA")
    f = font(size)
    l, t, r, b = d.textbbox((0, 0), text, font=f)
    pad = 18
    x, y = xy
    box = (x, y, x + (r - l) + pad * 2, y + (b - t) + pad * 2)
    if anchor_xy:
        d.line([(box[0] + (box[2] - box[0]) // 2, box[1] + (box[3] - box[1]) // 2), anchor_xy],
               fill=(255, 170, 0, 255), width=6)
        ax, ay = anchor_xy
        d.ellipse((ax - 12, ay - 12, ax + 12, ay + 12), fill=(255, 170, 0, 255))
    d.rounded_rectangle(box, radius=16, fill=(20, 20, 24, 225), outline=(255, 170, 0, 255), width=4)
    d.text((x + pad - l, y + pad - t), text, font=f, fill=(255, 255, 255, 255))


def build(src, dst, crop, annotations, width=1600):
    img = Image.open(os.path.join(RAW, src)).convert("RGB").crop(crop)
    for ann in annotations:
        label(img, **ann)
    ratio = width / img.width
    img = img.resize((width, round(img.height * ratio)), Image.LANCZOS)
    img.save(os.path.join(HERE, dst), optimize=True)
    print("wrote", dst, img.size)


# Crop windows are in original (3440x1417) pixel coordinates; annotation coords are relative to the crop.
build(
    "flight-trail.png", "ezflytime-flight-bossbar-trail.png",
    crop=(900, 0, 2540, 1200),
    annotations=[
        dict(text="Live boss bar countdown", xy=(60, 150), anchor_xy=(830, 70)),
        dict(text="Configurable particle trail", xy=(90, 980), anchor_xy=(850, 1085)),
    ],
)
build(
    "auto-fly-join.png", "ezflytime-auto-fly-on-join.png",
    # Right edge stops before the "chat messages can't be verified" toast (starts at x~2390).
    crop=(880, 0, 2380, 1200),
    annotations=[
        dict(text="Just joined, standing on the ground:", xy=(40, 150), anchor_xy=(843, 70)),
        dict(text="flight is already active (flight.auto-fly-on-join)", xy=(40, 240)),
    ],
)
