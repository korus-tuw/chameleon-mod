"""Generates the textures of the Reptiles and Dinosaurs mod.

Usage: python tools/make_textures.py
Writes, into src/main/resources/assets/reptiles-and-dinosaurs/textures,
  entity/chameleon.png, the 64 x 128 skin of the model in ChameleonModel.java (the texture offsets of the boxes are
  repeated here),
  entity/lizard/<colour>.png, the 64 x 64 skin of the model in LizardModel.java, once per colour in LIZARD_VARIANTS,
  entity/dinosaur/<name>.png, the skins of the three dinosaurs, and item/<name>_spawn_egg.png for each of them.
The two spawn eggs of the chameleon and the lizard keep their old namespace "chameleon" (their item ids may never
change, see ReptilesAndDinosaursMod.java), so they are written into assets/chameleon/textures/item.
Only numpy and zlib are needed.
"""
import os

import numpy as np

from pngutil import write_png

SIZE = 64
ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets")
TEXTURES = os.path.join(ASSETS, "reptiles-and-dinosaurs", "textures")
LEGACY_ITEM_TEXTURES = os.path.join(ASSETS, "chameleon", "textures", "item")

# every texture starts from the same random numbers, so that running this again gives the same files
rng = np.random.default_rng(20261228)

SKIN = (0x5E, 0xA8, 0x4A)
SKIN_LIGHT = (0x86, 0xC4, 0x6A)
SKIN_MID = (0x50, 0x96, 0x40)
SKIN_DARK = (0x40, 0x7C, 0x34)
BELLY = (0xD8, 0xEA, 0xA8)
CREST = (0x2E, 0x62, 0x26)
SPOT = (0xEC, 0xCC, 0x50)
IRIS = (0xF0, 0x98, 0x2C)
IRIS_LIGHT = (0xF8, 0xC4, 0x64)
PUPIL = (0x20, 0x1E, 0x1C)
MOUTH = (0x26, 0x46, 0x20)
FOOT = (0x4A, 0x88, 0x3C)
TONGUE = (0xE8, 0x7C, 0x8E)
TONGUE_DARK = (0xC4, 0x4E, 0x64)

# the six colours of the lizards: base, light and dark shades, the belly, the markings (bands, spots, tail tip) and the iris
LIZARD_VARIANTS = {
    "green": dict(base=(0x4E, 0xB0, 0x4A), light=(0x8A, 0xD2, 0x6C), dark=(0x2C, 0x78, 0x30), belly=(0xDC, 0xF0, 0xAC), mark=(0xF0, 0xD8, 0x58), iris=(0xE8, 0x88, 0x22)),
    "sand": dict(base=(0xDA, 0xC2, 0x88), light=(0xF0, 0xE2, 0xB2), dark=(0xA6, 0x86, 0x4E), belly=(0xF8, 0xF0, 0xD8), mark=(0x6A, 0x46, 0x22), iris=(0xD0, 0x8A, 0x1E)),
    "blue": dict(base=(0x4A, 0x8C, 0xD2), light=(0x8C, 0xBE, 0xEC), dark=(0x28, 0x50, 0x98), belly=(0xDC, 0xEC, 0xF8), mark=(0x18, 0x28, 0x66), iris=(0xF4, 0xC4, 0x44)),
    "orange": dict(base=(0xEA, 0x8A, 0x30), light=(0xFA, 0xC2, 0x72), dark=(0xB0, 0x50, 0x18), belly=(0xFA, 0xEA, 0xCC), mark=(0x78, 0x2A, 0x10), iris=(0x2E, 0x1E, 0x10)),
    "gray": dict(base=(0x8C, 0x88, 0x80), light=(0xBC, 0xB8, 0xB0), dark=(0x5A, 0x56, 0x50), belly=(0xE6, 0xE2, 0xDA), mark=(0x38, 0x34, 0x2E), iris=(0xD2, 0xA2, 0x32)),
    "red": dict(base=(0xD2, 0x42, 0x32), light=(0xF2, 0x82, 0x62), dark=(0x90, 0x20, 0x18), belly=(0xF6, 0xDA, 0xB2), mark=(0x50, 0x10, 0x0C), iris=(0xFA, 0xE2, 0x62)),
}


def noise(shape, amount):
    """Brightness variation per pixel; the same for the three channels, so that the hue stays."""
    return rng.integers(-amount, amount + 1, size=shape + (1,))


def paint(image, rect, color, amount=7):
    x0, y0, x1, y1 = rect
    height, width = y1 - y0, x1 - x0
    image[y0:y1, x0:x1, :3] = np.array(color, dtype=np.int32) + noise((height, width), amount)
    image[y0:y1, x0:x1, 3] = 255


def pixel(image, x, y, color):
    image[y, x, :3] = color
    image[y, x, 3] = 255


def speckle(image, rect, color, chance):
    """Scattered darker pixels that make the skin look like scales."""
    x0, y0, x1, y1 = rect
    region = image[y0:y1, x0:x1]
    mask = rng.random((y1 - y0, x1 - x0)) < chance
    region[mask, :3] = color


class Box:
    """The usual layout of a box in entity textures: a top row with the bottom and top faces, below them the four sides.

    For the west face the back of the box is on the left, for the east face on the right; the front is always at the
    top of the bottom and top faces.
    """

    def __init__(self, u, v, width, height, depth):
        self.bottom = (u + depth, v, u + depth + width, v + depth)
        self.top = (u + depth + width, v, u + depth + 2 * width, v + depth)
        self.west = (u, v + depth, u + depth, v + depth + height)
        self.north = (u + depth, v + depth, u + depth + width, v + depth + height)
        self.east = (u + depth + width, v + depth, u + 2 * depth + width, v + depth + height)
        self.south = (u + 2 * depth + width, v + depth, u + 2 * depth + 2 * width, v + depth + height)
        self.all = (u, v, u + 2 * depth + 2 * width, v + depth + height)


def shifted(rect, dx=0, dy=0):
    x0, y0, x1, y1 = rect
    return x0 + dx, y0 + dy, x1 + dx, y1 + dy


def chameleon_skin():
    image = np.zeros((128, SIZE, 4), dtype=np.int32)

    # body: 6 wide, 5 high, 8 long, texOffs(0, 0)
    body = Box(0, 0, 6, 5, 8)
    paint(image, body.all, SKIN)
    paint(image, body.top, SKIN_DARK)
    paint(image, body.bottom, BELLY, 5)
    for side in (body.west, body.east):
        x0, y0, x1, y1 = side
        back_to_front = range(x0, x1) if side is body.west else range(x1 - 1, x0 - 1, -1)
        for index, x in enumerate(back_to_front):
            if index in (2, 5):
                image[y0:y1, x:x + 1, :3] = np.array(SKIN_DARK) + noise((y1 - y0, 1), 5)
    for side in (body.west, body.east):
        x0, y0, x1, y1 = side
        speckle(image, side, SKIN_MID, 0.12)
        spots = [(1, 3), (4, 1), (6, 2)] if side is body.west else [(6, 3), (3, 1), (1, 2)]
        for dx, dy in spots:
            pixel(image, x0 + dx, y0 + dy, SPOT)
    x0, y0, x1, y1 = body.north
    paint(image, (x0 + 1, y0 + 2, x1 - 1, y1), BELLY, 5)
    pixel(image, 23, 10, SPOT)
    speckle(image, body.north, SKIN_MID, 0.1)
    speckle(image, body.south, SKIN_MID, 0.12)

    # head: 4 x 4 x 4, texOffs(0, 16)
    head = Box(0, 16, 4, 4, 4)
    paint(image, head.all, SKIN)
    paint(image, head.bottom, BELLY, 5)
    paint(image, head.top, SKIN_DARK)
    x0, y0, x1, y1 = head.west
    for x in range(x0, x1):
        pixel(image, x, y0 + 2, MOUTH)
    pixel(image, x0, y0 + 1, MOUTH)
    x0, y0, x1, y1 = head.east
    for x in range(x0, x1):
        pixel(image, x, y0 + 2, MOUTH)
    pixel(image, x1 - 1, y0 + 1, MOUTH)
    for x in range(4, 8):
        pixel(image, x, 20, SKIN_LIGHT)
    speckle(image, head.west, SKIN_MID, 0.1)
    speckle(image, head.east, SKIN_MID, 0.1)
    speckle(image, head.south, SKIN_MID, 0.1)

    # casque on the back of the head: 2 x 2 x 2, texOffs(0, 26)
    casque = Box(0, 26, 2, 2, 2)
    paint(image, casque.all, CREST)
    paint(image, casque.bottom, SKIN)
    paint(image, casque.top, SKIN_DARK)

    # snout: 2 x 2 x 2, texOffs(10, 26)
    snout = Box(10, 26, 2, 2, 2)
    paint(image, snout.all, SKIN)
    paint(image, snout.bottom, BELLY, 5)
    for side in (snout.west, snout.east):
        x0, y0, x1, y1 = side
        for x in range(x0, x1):
            pixel(image, x, y1 - 1, MOUTH)

    # eye: 3 x 3 x 3, texOffs(20, 26); the pupil sits on the west face, the left eye is mirrored in the model
    eye = Box(20, 26, 3, 3, 3)
    paint(image, eye.all, SKIN)
    x0, y0, x1, y1 = eye.west
    for x in range(x0, x1):
        for y in range(y0, y1):
            pixel(image, x, y, IRIS)
    pixel(image, x0, y0, IRIS_LIGHT)
    pixel(image, x0 + 1, y0 + 1, PUPIL)
    x0, y0, x1, y1 = eye.north
    for y in range(y0, y1):
        pixel(image, x0, y, IRIS)

    # leg: 2 x 3 x 2, texOffs(30, 0); foot: 2 x 1 x 3, texOffs(40, 0)
    leg = Box(30, 0, 2, 3, 2)
    paint(image, leg.all, SKIN)
    paint(image, leg.bottom, SKIN_DARK)
    speckle(image, leg.north, SKIN_MID, 0.1)
    speckle(image, leg.south, SKIN_MID, 0.1)
    foot = Box(40, 0, 2, 1, 3)
    paint(image, foot.all, FOOT)

    # crest on the back: a flat box, only its two sides are visible, texOffs(0, 32)
    paint(image, (0, 38, 6, 39), CREST, 4)
    paint(image, (6, 38, 12, 39), CREST, 4)

    # tail: five segments, texOffs(0, 44), (10, 44), (20, 44), (30, 44), (40, 44)
    for offset, depth, color in ((0, 2, SKIN), (10, 2, SKIN_MID), (20, 1, SKIN), (30, 1, SKIN_MID), (40, 1, SKIN)):
        segment = Box(offset, 44, depth, depth, 2)
        paint(image, segment.all, color)
        paint(image, segment.bottom, BELLY, 4)

    # tongue: 1 x 1 x 24, texOffs(0, 64); the thicker tip: 2 x 2 x 2, texOffs(52, 64)
    tongue = Box(0, 64, 1, 1, 24)
    paint(image, tongue.all, TONGUE, 4)
    paint(image, tongue.top, TONGUE_DARK, 4)
    paint(image, Box(52, 64, 2, 2, 2).all, TONGUE_DARK, 4)

    return image


def lizard_skin(p):
    """The skin of a lizard in one colour; p has the keys base, light, dark, belly, mark and iris."""
    image = np.zeros((SIZE, SIZE, 4), dtype=np.int32)

    # body: 4 wide, 3 high, 8 long, texOffs(0, 0); bands run across the back and down the flanks
    body = Box(0, 0, 4, 3, 8)
    paint(image, body.all, p["base"])
    paint(image, body.top, p["dark"], 5)
    paint(image, body.bottom, p["belly"], 4)
    x0, y0, x1, y1 = body.top
    for x in (x0 + 2, x0 + 5):
        paint(image, (x, y0, x + 1, y1), p["mark"], 5)
    for side in (body.west, body.east):
        x0, y0, x1, y1 = side
        speckle(image, side, p["light"], 0.15)
        for x in (x0 + 2, x0 + 5):
            paint(image, (x, y0, x + 1, y1 - 1), p["mark"], 5)
        paint(image, (x0, y1 - 1, x1, y1), p["light"], 5)
    for side in (body.north, body.south):
        x0, y0, x1, y1 = side
        paint(image, (x0, y0 + 1, x1, y1), p["belly"], 4)
        speckle(image, side, p["dark"], 0.1)

    # head: 3 x 3 x 4, texOffs(0, 12); snout: 2 x 2 x 2, texOffs(14, 12)
    head = Box(0, 12, 3, 3, 4)
    paint(image, head.all, p["base"])
    paint(image, head.top, p["light"], 5)
    paint(image, head.bottom, p["belly"], 4)
    x0, y0, x1, y1 = head.top
    paint(image, (x0 + 1, y0, x0 + 2, y1), p["dark"], 5)
    speckle(image, head.west, p["dark"], 0.15)
    speckle(image, head.east, p["dark"], 0.15)
    snout = Box(14, 12, 2, 2, 2)
    paint(image, snout.all, p["base"])
    paint(image, snout.top, p["light"], 5)
    paint(image, snout.bottom, p["belly"], 4)
    for side in (snout.west, snout.east, snout.south):
        x0, y0, x1, y1 = side
        paint(image, (x0, y1 - 1, x1, y1), MOUTH, 3)

    # eye: 1 x 1 x 1, texOffs(24, 12); the pupil sits on the east face, the right eye is mirrored in the model
    eye = Box(24, 12, 1, 1, 1)
    paint(image, eye.all, p["base"])
    pixel(image, 26, 13, PUPIL)
    pixel(image, 25, 13, p["iris"])

    # leg: 2 x 3 x 2, texOffs(0, 20); foot: 3 x 1 x 3, texOffs(10, 20)
    leg = Box(0, 20, 2, 3, 2)
    paint(image, leg.all, p["base"])
    paint(image, leg.bottom, p["dark"], 5)
    speckle(image, leg.all, p["dark"], 0.1)
    foot = Box(10, 20, 3, 1, 3)
    paint(image, foot.all, p["dark"], 5)

    # tail: four segments, texOffs(24, 20), (36, 20), (48, 20), (48, 24); the tip has the marking colour
    for offset, width in ((24, 2), (36, 2), (48, 1)):
        segment = Box(offset, 20, width, width, 3)
        paint(image, segment.all, p["base"])
        paint(image, segment.bottom, p["belly"], 4)
        speckle(image, segment.all, p["dark"], 0.12)
    x0, y0, x1, y1 = Box(24, 20, 2, 2, 3).top
    paint(image, (x0, y0, x1, y0 + 1), p["mark"], 5)
    paint(image, Box(48, 24, 1, 1, 3).all, p["mark"], 5)

    return image


EGG_OUTLINE = [
    "################",
    "######....######",
    "#####......#####",
    "####...G....####",
    "###...GG.....###",
    "###.....y....###",
    "##......y.....##",
    "##..y........G##",
    "##..yy.......G##",
    "##..y.....GG..##",
    "##........GG..##",
    "##.....G......##",
    "###...GG.....###",
    "####........####",
    "#####......#####",
    "################",
]


def spawn_egg(light, base, mid, dark_spot, light_spot):
    """A spawn egg in the style of the eggs of the game: a dark outline, a light top, a darker bottom and spots."""
    image = np.zeros((16, 16, 4), dtype=np.int32)
    for y, row in enumerate(EGG_OUTLINE):
        for x, character in enumerate(row):
            if character == " ":
                continue
            if character == "#":
                color = (0x10, 0x14, 0x0E)
            elif character == "G":
                color = dark_spot
            elif character == "y":
                color = light_spot
            elif y <= 4 and 5 <= x <= 10:
                color = light
            elif y >= 11 or x >= 12:
                color = mid
            else:
                color = base
            image[y, x, :3] = np.array(color) + noise((), 5)
            image[y, x, 3] = 255
    return image


def main():
    os.makedirs(os.path.join(TEXTURES, "entity", "lizard"), exist_ok=True)
    os.makedirs(os.path.join(LEGACY_ITEM_TEXTURES), exist_ok=True)
    write_png(os.path.join(TEXTURES, "entity", "chameleon.png"), chameleon_skin() / 255.0)
    for name, palette in LIZARD_VARIANTS.items():
        write_png(os.path.join(TEXTURES, "entity", "lizard", name + ".png"), lizard_skin(palette) / 255.0)
    # the two eggs of the time before the rename: same place as ever, see the docstring
    write_png(os.path.join(LEGACY_ITEM_TEXTURES, "chameleon_spawn_egg.png"),
              spawn_egg(SKIN_LIGHT, SKIN, SKIN_MID, SKIN_DARK, SPOT) / 255.0)
    write_png(os.path.join(LEGACY_ITEM_TEXTURES, "lizard_spawn_egg.png"),
              spawn_egg((0xF4, 0xE4, 0xB0), (0xE6, 0xC8, 0x84), (0xD0, 0xA8, 0x60), (0x7A, 0x4A, 0x22), (0x30, 0x6A, 0x8A)) / 255.0)
    print("written", os.path.normpath(ASSETS))


if __name__ == "__main__":
    main()
