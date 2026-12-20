#!/usr/bin/env python3
"""Build the listing images from the raw in-game screenshots.

The raw screenshots live in ``listings/images/raw`` (git-ignored) and are
untouched 3440x1417 F2 captures from Minecraft 26.4.1. Every image that ends up
in the Modrinth / Hangar / SpigotMC listings is declared once in the tables at
the bottom of this file, so changing a crop or a caption never means touching
drawing code.

Three kinds of images are produced:

* ``Shot``     - a cropped screenshot with optional callout labels.
* ``Card``     - a cropped screenshot framed by a title bar and a footer line,
                 used for the GUI screenshots.
* ``Montage``  - several screenshots tiled into a grid with a caption per tile.

Usage::

    python3 make_images.py              # build everything
    python3 make_images.py trails cards # build only the named outputs
    python3 make_images.py --list       # show the available output names
"""
from __future__ import annotations

import argparse
import sys
from dataclasses import dataclass
from pathlib import Path
from typing import Sequence

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
RAW_DIR = HERE / "raw"

Box = tuple[int, int, int, int]
Point = tuple[int, int]
Color = tuple[int, int, int, int]

# --------------------------------------------------------------------------- #
# Style
# --------------------------------------------------------------------------- #
ACCENT: Color = (255, 170, 0, 255)
WHITE: Color = (255, 255, 255, 255)
MUTED: Color = (190, 190, 200, 255)
PANEL: Color = (20, 20, 24, 225)
BAR: Color = (16, 16, 20, 255)

DEFAULT_WIDTH = 1600
FONT_CANDIDATES = (
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
    "C:/Windows/Fonts/arialbd.ttf",
)


def load_font(size: int) -> ImageFont.ImageFont:
    """Return the first available bold TrueType font at ``size`` pixels."""
    for candidate in FONT_CANDIDATES:
        if Path(candidate).exists():
            return ImageFont.truetype(candidate, size)
    return ImageFont.load_default()


# --------------------------------------------------------------------------- #
# Specs
# --------------------------------------------------------------------------- #
@dataclass(frozen=True)
class Label:
    """A callout box; ``xy`` and ``anchor`` are relative to the crop."""

    text: str
    xy: Point
    anchor: Point | None = None
    size: int = 44


@dataclass(frozen=True)
class Shot:
    src: str
    dst: str
    crop: Box
    labels: Sequence[Label] = ()
    width: int = DEFAULT_WIDTH


@dataclass(frozen=True)
class Card:
    src: str
    dst: str
    crop: Box
    title: str
    subtitle: str
    footer: str
    width: int = DEFAULT_WIDTH


@dataclass(frozen=True)
class Tile:
    src: str
    crop: Box
    title: str
    subtitle: str


@dataclass(frozen=True)
class Montage:
    dst: str
    tiles: Sequence[Tile]
    columns: int = 2
    tile_width: int = 800
    gap: int = 8
    title: str = ""
    caption_height: int = 84
    header_height: int = 96


# --------------------------------------------------------------------------- #
# Drawing helpers
# --------------------------------------------------------------------------- #
def open_raw(name: str, crop: Box) -> Image.Image:
    return Image.open(RAW_DIR / name).convert("RGB").crop(crop)


def resize_to_width(img: Image.Image, width: int) -> Image.Image:
    return img.resize((width, round(img.height * width / img.width)), Image.LANCZOS)


def draw_label(img: Image.Image, label: Label) -> None:
    """Draw a rounded callout box, with a line and dot to its anchor if any."""
    draw = ImageDraw.Draw(img, "RGBA")
    font = load_font(label.size)
    left, top, right, bottom = draw.textbbox((0, 0), label.text, font=font)
    pad = 18
    x, y = label.xy
    box = (x, y, x + (right - left) + pad * 2, y + (bottom - top) + pad * 2)
    if label.anchor:
        centre = ((box[0] + box[2]) // 2, (box[1] + box[3]) // 2)
        draw.line([centre, label.anchor], fill=ACCENT, width=6)
        ax, ay = label.anchor
        draw.ellipse((ax - 12, ay - 12, ax + 12, ay + 12), fill=ACCENT)
    draw.rounded_rectangle(box, radius=16, fill=PANEL, outline=ACCENT, width=4)
    draw.text((x + pad - left, y + pad - top), label.text, font=font, fill=WHITE)


def draw_title_bar(draw: ImageDraw.ImageDraw, width: int, height: int,
                   title: str, subtitle: str) -> None:
    """Dark header strip with an accent underline."""
    draw.rectangle((0, 0, width, height), fill=BAR)
    draw.rectangle((0, height - 5, width, height), fill=ACCENT)
    scale = height / 96
    draw.text((32, round(10 * scale)), title, font=load_font(round(40 * scale)), fill=WHITE)
    draw.text((32, round(56 * scale)), subtitle, font=load_font(round(26 * scale)), fill=ACCENT)


# --------------------------------------------------------------------------- #
# Builders
# --------------------------------------------------------------------------- #
def build_shot(spec: Shot) -> Image.Image:
    img = open_raw(spec.src, spec.crop)
    for label in spec.labels:
        draw_label(img, label)
    return resize_to_width(img, spec.width)


def build_card(spec: Card) -> Image.Image:
    shot = resize_to_width(open_raw(spec.src, spec.crop), spec.width)
    header, footer = 120, 76
    canvas = Image.new("RGB", (spec.width, header + shot.height + footer), BAR[:3])
    canvas.paste(shot, (0, header))
    draw = ImageDraw.Draw(canvas)
    draw_title_bar(draw, spec.width, header, spec.title, spec.subtitle)
    draw.text((32, header + shot.height + 20), spec.footer, font=load_font(30), fill=MUTED)
    return canvas


def build_montage(spec: Montage) -> Image.Image:
    tiles = []
    for tile in spec.tiles:
        shot = resize_to_width(open_raw(tile.src, tile.crop), spec.tile_width)
        cell = Image.new("RGB", (spec.tile_width, shot.height + spec.caption_height), BAR[:3])
        cell.paste(shot, (0, 0))
        draw = ImageDraw.Draw(cell)
        draw.text((20, shot.height + 8), tile.title, font=load_font(32), fill=WHITE)
        draw.text((20, shot.height + 48), tile.subtitle, font=load_font(22), fill=ACCENT)
        tiles.append(cell)

    rows = -(-len(tiles) // spec.columns)
    cell_h = tiles[0].height
    width = spec.columns * spec.tile_width + (spec.columns + 1) * spec.gap
    height = spec.header_height + rows * cell_h + (rows + 1) * spec.gap
    canvas = Image.new("RGB", (width, height), BAR[:3])
    draw_title_bar(ImageDraw.Draw(canvas), width, spec.header_height, spec.title,
                   "Copy a preset from docs/config/presets and run /ezflytime reload")
    for index, cell in enumerate(tiles):
        col, row = index % spec.columns, index // spec.columns
        canvas.paste(cell, (spec.gap + col * (spec.tile_width + spec.gap),
                            spec.header_height + spec.gap + row * (cell_h + spec.gap)))
    return canvas


def save(img: Image.Image, name: str) -> None:
    img.save(HERE / name, optimize=True)
    print(f"wrote {name} {img.size[0]}x{img.size[1]}")


# --------------------------------------------------------------------------- #
# What to build. Crop windows are in raw (3440x1417) pixels; label coordinates
# are relative to their crop.
# --------------------------------------------------------------------------- #
OUTPUTS: dict[str, list] = {
    "shots": [
        Shot(
            "flight-trail.png", "ezflytime-flight-bossbar-trail.png",
            crop=(900, 0, 2540, 1200),
            labels=[
                Label("Live boss bar countdown", (60, 150), (830, 70)),
                Label("Configurable particle trail", (90, 980), (850, 1085)),
            ],
        ),
        Shot(
            "auto-fly-join.png", "ezflytime-auto-fly-on-join.png",
            # Right edge stops before the "chat messages can't be verified" toast (x ~ 2390).
            crop=(880, 0, 2380, 1200),
            labels=[
                Label("Just joined, standing on the ground:", (40, 150), (843, 70)),
                Label("flight is already active (flight.auto-fly-on-join)", (40, 240)),
            ],
        ),
    ],
    "cards": [
        Card(
            "gui-voucher-hover.png", "ezflytime-voucher-shop.png",
            crop=(1150, 250, 2600, 1180),
            title="Voucher shop  /flyvoucher gui",
            subtitle="Players buy flight time with your Vault economy. Fully configurable.",
            footer="Shift-click buys 5x  |  Vault + any economy plugin  |  voucher-gui.yml",
        ),
        Card(
            "gui-particle-shop-hover.png", "ezflytime-particle-shop.png",
            crop=(1150, 300, 2300, 1120),
            title="Particle shop  /flyparticles shop",
            subtitle="Sell trails as permanent unlocks. Locked trails show their price.",
            footer="Unlocks are saved per player  |  YAML or MySQL storage  |  particle-shop-gui.yml",
        ),
    ],
    "trails": [
        Montage(
            "ezflytime-trail-presets.png",
            title="Four ready-made trail presets",
            tiles=[
                Tile("trail-rainbow.png", (0, 200, 2400, 1417), "Rainbow", "rainbow.yml - multicolour dust stream"),
                Tile("trail-inferno-b.png", (0, 200, 2400, 1417), "Inferno", "inferno.yml - flames, smoke and lava"),
                Tile("trail-void.png", (1000, 200, 3400, 1417), "Void", "void.yml - soul fire and portal glyphs"),
                Tile("trail-angel.png", (0, 200, 2400, 1417), "Angel", "angel.yml - end rods, clouds and hearts"),
            ],
        ),
    ],
}


def build(spec) -> None:
    if isinstance(spec, Shot):
        save(build_shot(spec), spec.dst)
    elif isinstance(spec, Card):
        save(build_card(spec), spec.dst)
    elif isinstance(spec, Montage):
        save(build_montage(spec), spec.dst)
    else:  # pragma: no cover - guards future spec types
        raise TypeError(f"unknown spec: {spec!r}")


def main(argv: Sequence[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    parser.add_argument("groups", nargs="*", help="output groups to build (default: all)")
    parser.add_argument("--list", action="store_true", help="list output groups and exit")
    args = parser.parse_args(argv)

    if args.list:
        for name, specs in OUTPUTS.items():
            print(f"{name}: {len(specs)} image(s)")
        return 0

    unknown = [g for g in args.groups if g not in OUTPUTS]
    if unknown:
        parser.error(f"unknown group(s): {', '.join(unknown)} (choose from {', '.join(OUTPUTS)})")

    for group in args.groups or OUTPUTS:
        for spec in OUTPUTS[group]:
            build(spec)
    return 0


if __name__ == "__main__":
    sys.exit(main())
