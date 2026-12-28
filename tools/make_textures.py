"""Generates the two textures of the Chameleon mod.

Usage: python tools/make_textures.py
Writes
  src/main/resources/assets/chameleon/textures/entity/chameleon.png, the 64 x 64 skin of the model in
  ChameleonModel.java (the texture offsets of the boxes are repeated here), and
  src/main/resources/assets/chameleon/textures/item/chameleon_spawn_egg.png.
Only numpy and zlib are needed.
"""
import os

import numpy as np

from pngutil import write_png

SIZE = 64
TEXTURES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "chameleon", "textures")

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
    image = np.zeros((SIZE, SIZE, 4), dtype=np.int32)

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


def spawn_egg():
    image = np.zeros((16, 16, 4), dtype=np.int32)
    for y, row in enumerate(EGG_OUTLINE):
        for x, character in enumerate(row):
            if character == " ":
                continue
            if character == "#":
                color = (0x10, 0x14, 0x0E)
            elif character == "G":
                color = SKIN_DARK
            elif character == "y":
                color = SPOT
            elif y <= 4 and 5 <= x <= 10:
                color = SKIN_LIGHT
            elif y >= 11 or x >= 12:
                color = SKIN_MID
            else:
                color = SKIN
            image[y, x, :3] = np.array(color) + noise((), 5)
            image[y, x, 3] = 255
    return image


def main():
    os.makedirs(os.path.join(TEXTURES, "entity"), exist_ok=True)
    os.makedirs(os.path.join(TEXTURES, "item"), exist_ok=True)
    write_png(os.path.join(TEXTURES, "entity", "chameleon.png"), chameleon_skin() / 255.0)
    write_png(os.path.join(TEXTURES, "item", "chameleon_spawn_egg.png"), spawn_egg() / 255.0)
    print("written", os.path.normpath(TEXTURES))


if __name__ == "__main__":
    main()
