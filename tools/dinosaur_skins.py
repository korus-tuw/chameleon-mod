"""The skins of the three dinosaurs: 256 x 256 each, with the texture offsets of the boxes in TriceratopsModel.java,
BrachiosaurusModel.java and ParasaurolophusModel.java repeated here.

Every box is painted like skin (a dark back, a light belly, scattered scales); eyes, stripes, spots, horns, the frill
and the crest are painted on top. Imported by make_textures.py.
"""
import numpy as np

from skinutil import Box, paint, pixel, rng, speckle

SIZE = 256

TRICERATOPS = dict(
    base=(0x8E, 0x70, 0x54), dark=(0x66, 0x4E, 0x38), light=(0xA8, 0x8C, 0x6C), belly=(0xC8, 0xB0, 0x8E),
    horn=(0xE6, 0xD8, 0xBC), horn_dark=(0xB0, 0x9C, 0x78), frill=(0x7C, 0x4C, 0x3C), rim=(0xEC, 0xE2, 0xD0),
    hoof=(0x44, 0x36, 0x2A), iris=(0x3A, 0x26, 0x16), eye=(0x10, 0x0C, 0x08), beak=(0xD8, 0xC8, 0xA8), mouth=(0x3A, 0x28, 0x20),
)
BRACHIOSAURUS = dict(
    base=(0x84, 0x9A, 0x76), dark=(0x5C, 0x74, 0x4C), light=(0xA4, 0xB8, 0x90), belly=(0xD6, 0xDA, 0xB4),
    spot=(0x4A, 0x60, 0x40), iris=(0xD8, 0xA0, 0x30), eye=(0x14, 0x12, 0x0C), mouth=(0x3C, 0x48, 0x30), hoof=(0x4A, 0x42, 0x36),
)
PARASAUROLOPHUS = dict(
    base=(0x5E, 0x9C, 0x8A), dark=(0x3E, 0x74, 0x64), light=(0x86, 0xBC, 0xA8), belly=(0xDC, 0xE8, 0xC8),
    stripe=(0x2C, 0x56, 0x4E), crest=(0xE0, 0x74, 0x3C), crest_dark=(0xA4, 0x4A, 0x22), bill=(0x8A, 0x9A, 0x6A),
    iris=(0xE8, 0x90, 0x30), eye=(0x14, 0x12, 0x0C), mouth=(0x5A, 0x2E, 0x2E), foot=(0x46, 0x66, 0x5A),
)


def mix(a, b, t):
    """The colour between a and b; t = 0 gives a, t = 1 gives b."""
    return tuple(int(round(x + (y - x) * t)) for x, y in zip(a, b))


def skin(image, box, base, dark, belly, back_rows=2, belly_rows=3, amount=6, scales=0.1):
    """Paints a box like an animal: dark back, light belly and underside, scattered scales on the flanks."""
    paint(image, box.all, base, amount)
    paint(image, box.top, dark, amount)
    paint(image, box.bottom, belly, max(amount - 2, 0))
    for side in (box.west, box.north, box.east, box.south):
        x0, y0, x1, y1 = side
        if back_rows:
            paint(image, (x0, y0, x1, min(y0 + back_rows, y1)), dark, amount)
        if belly_rows:
            paint(image, (x0, max(y1 - belly_rows, y0), x1, y1), belly, max(amount - 2, 0))
        speckle(image, side, mix(base, dark, 0.5), scales)
        speckle(image, side, mix(base, (255, 255, 255), 0.2), scales * 0.6)


def gradient(image, rect, first, second, amount=4):
    """Paints a rect with a horizontal gradient from the first colour on the left to the second on the right."""
    x0, y0, x1, y1 = rect
    width = x1 - x0
    for x in range(x0, x1):
        paint(image, (x, y0, x + 1, y1), mix(first, second, (x - x0) / max(width - 1, 1)), amount)


def stripes(image, rect, color, period, width, rows):
    """Vertical stripes on the upper rows of a face."""
    x0, y0, x1, y1 = rect
    for x in range(x0 + period // 2, x1, period):
        paint(image, (x, y0, min(x + width, x1), min(y0 + rows, y1)), color, 5)


def spots(image, rect, color, count, rmin, rmax, amount=4):
    """Round spots of random size inside a rect, like the mottling on a back."""
    x0, y0, x1, y1 = rect
    radius = rng.uniform(rmin, rmax, size=count)
    cx = rng.uniform(x0, x1, size=count)
    cy = rng.uniform(y0, y1, size=count)
    yy, xx = np.mgrid[y0:y1, x0:x1] + 0.5
    mask = np.zeros((y1 - y0, x1 - x0), dtype=bool)
    for index in range(count):
        mask |= (xx - cx[index]) ** 2 + (yy - cy[index]) ** 2 <= radius[index] ** 2
    region = image[y0:y1, x0:x1]
    region[mask, :3] = np.array(color, dtype=np.int32)


def eye(image, rect, iris, pupil, x, y, size=3):
    """An eye of size x size pixels at (x, y) inside the given face."""
    paint(image, (x, y, x + size, y + size), iris, 3)
    pixel(image, x + 1, y + 1, pupil)
    if size >= 3:
        pixel(image, x + size - 1, y, (0xF0, 0xF0, 0xE0))


def hooves(image, box, color, rows=2):
    """The lower rows of the sides of a leg in a dark colour, so that the leg ends in a hoof."""
    for side in (box.west, box.north, box.east, box.south):
        x0, y0, x1, y1 = side
        paint(image, (x0, max(y1 - rows, y0), x1, y1), color, 4)
    paint(image, box.bottom, color, 3)


def triceratops_skin():
    """Brown grey skin with darker stripes; a white rim around the dark frill, bone coloured horns and beak."""
    p = TRICERATOPS
    image = np.zeros((SIZE, SIZE, 4), dtype=np.int32)

    # body: 32 wide, 16 high, 34 long, texOffs(0, 0); stripes run down the flanks
    body = Box(0, 0, 32, 16, 34)
    skin(image, body, p["base"], p["dark"], p["belly"])
    for side in (body.west, body.east, body.south):
        stripes(image, side, p["dark"], 7, 2, 9)
    spots(image, body.top, p["dark"], 6, 2.5, 4.5)

    # hump on the back: 26 x 5 x 22, texOffs(0, 52)
    hump = Box(0, 52, 26, 5, 22)
    paint(image, hump.all, mix(p["base"], p["dark"], 0.35), 6)
    paint(image, hump.top, p["dark"], 6)

    # neck: 16 x 10 x 8, texOffs(140, 0)
    skin(image, Box(140, 0, 16, 10, 8), p["base"], p["dark"], p["belly"], back_rows=2, belly_rows=2)

    # head: 14 x 12 x 12, texOffs(100, 52); the eyes sit towards the front of the sides
    head = Box(100, 52, 14, 12, 12)
    skin(image, head, mix(p["base"], p["light"], 0.3), p["dark"], p["belly"], back_rows=2, belly_rows=2)
    x0, y0, x1, y1 = head.west
    eye(image, head.west, p["iris"], p["eye"], x1 - 5, y0 + 3)
    x0, y0, x1, y1 = head.east
    eye(image, head.east, p["iris"], p["eye"], x0 + 2, y0 + 3)
    for side in (head.west, head.east, head.north):
        x0, y0, x1, y1 = side
        paint(image, (x0, y1 - 2, x1, y1), p["mouth"], 3)

    # beak: 7 x 4 x 5, texOffs(160, 52)
    beak = Box(160, 52, 7, 4, 5)
    paint(image, beak.all, p["beak"], 4)
    paint(image, beak.bottom, p["horn_dark"], 3)
    paint(image, beak.north, mix(p["beak"], p["horn_dark"], 0.4), 4)

    # frill: 22 x 19 x 3, texOffs(0, 84); the big faces are north and south, with a light rim at the top
    frill = Box(0, 84, 22, 19, 3)
    paint(image, frill.all, p["frill"], 6)
    for face in (frill.north, frill.south):
        x0, y0, x1, y1 = face
        paint(image, (x0, y0, x1, y0 + 2), p["rim"], 4)
        for x in range(x0 + 2, x1 - 1, 5):
            paint(image, (x, y0 + 4, x + 2, y0 + 6), p["rim"], 4)
    for edge in (frill.top, frill.west, frill.east):
        paint(image, edge, p["rim"], 4)
    paint(image, frill.bottom, p["frill"], 5)

    # brow horn: 2 x 2 x 14, texOffs(56, 84), darker at the base; nose horn: 2 x 6 x 2, texOffs(92, 84)
    horn = Box(56, 84, 2, 2, 14)
    gradient(image, horn.west, p["horn_dark"], p["horn"])
    gradient(image, horn.east, p["horn"], p["horn_dark"])
    paint(image, horn.top, p["horn"], 3)
    paint(image, horn.north, p["horn"], 3)
    paint(image, horn.south, p["horn_dark"], 3)
    nose = Box(92, 84, 2, 6, 2)
    paint(image, nose.all, p["horn"], 3)
    paint(image, nose.bottom, p["horn_dark"], 3)

    # front leg 8 x 14 x 10, texOffs(104, 84); hind leg 9 x 14 x 11, texOffs(144, 84); thigh 11 x 9 x 13, texOffs(188, 84)
    front_leg = Box(104, 84, 8, 14, 10)
    skin(image, front_leg, mix(p["base"], p["light"], 0.2), p["dark"], p["belly"], back_rows=1, belly_rows=0)
    hooves(image, front_leg, p["hoof"])
    hind_leg = Box(144, 84, 9, 14, 11)
    skin(image, hind_leg, mix(p["base"], p["light"], 0.2), p["dark"], p["belly"], back_rows=1, belly_rows=0)
    hooves(image, hind_leg, p["hoof"])
    thigh = Box(188, 84, 11, 9, 13)
    skin(image, thigh, p["base"], p["dark"], p["belly"], back_rows=2, belly_rows=2)
    spots(image, thigh.west, p["dark"], 3, 1.5, 2.5)
    spots(image, thigh.east, p["dark"], 3, 1.5, 2.5)

    # tail: 10 x 8 x 12, texOffs(0, 112); 7 x 6 x 10, texOffs(48, 112); 4 x 4 x 8, texOffs(86, 112)
    for offset, w, h, d in ((0, 10, 8, 12), (48, 7, 6, 10), (86, 4, 4, 8)):
        tail = Box(offset, 112, w, h, d)
        skin(image, tail, p["base"], p["dark"], p["belly"], back_rows=1, belly_rows=max(h // 3, 1))
        stripes(image, tail.west, p["dark"], 6, 2, h - 2)
        stripes(image, tail.east, p["dark"], 6, 2, h - 2)

    return image


def brachiosaurus_skin():
    """Grey green skin with big dark spots on the back, a pale belly and column-like legs."""
    p = BRACHIOSAURUS
    image = np.zeros((SIZE, SIZE, 4), dtype=np.int32)

    # body: 34 wide, 20 high, 44 long, texOffs(0, 0)
    body = Box(0, 0, 34, 20, 44)
    skin(image, body, p["base"], p["dark"], p["belly"], back_rows=2, belly_rows=4)
    spots(image, body.top, p["spot"], 9, 3.0, 6.0)
    for side in (body.west, body.east):
        spots(image, (side[0], side[1], side[2], side[1] + 12), p["spot"], 5, 2.0, 4.0)

    # shoulders: 26 x 5 x 20, texOffs(160, 0)
    shoulders = Box(160, 0, 26, 5, 20)
    paint(image, shoulders.all, mix(p["base"], p["dark"], 0.3), 6)
    paint(image, shoulders.top, p["dark"], 6)
    spots(image, shoulders.top, p["spot"], 3, 2.0, 3.5)

    # front leg 10 x 32 x 12, texOffs(0, 66); hind leg 11 x 28 x 14, texOffs(48, 66); thigh 13 x 9 x 16, texOffs(104, 66)
    front_leg = Box(0, 66, 10, 32, 12)
    skin(image, front_leg, mix(p["base"], p["light"], 0.15), p["dark"], p["belly"], back_rows=0, belly_rows=0)
    hooves(image, front_leg, p["hoof"], 3)
    hind_leg = Box(48, 66, 11, 28, 14)
    skin(image, hind_leg, mix(p["base"], p["light"], 0.15), p["dark"], p["belly"], back_rows=0, belly_rows=0)
    hooves(image, hind_leg, p["hoof"], 3)
    thigh = Box(104, 66, 13, 9, 16)
    skin(image, thigh, p["base"], p["dark"], p["belly"], back_rows=2, belly_rows=2)
    spots(image, thigh.west, p["spot"], 3, 1.5, 2.5)
    spots(image, thigh.east, p["spot"], 3, 1.5, 2.5)

    # neck: 13 x 13 x 13, texOffs(168, 66) and (0, 112); 11 x 11 x 13, texOffs(56, 112)
    for offset, w, d in ((168, 13, 13), (0, 13, 13), (56, 11, 13)):
        neck = Box(offset, 112 if offset == 0 or offset == 56 else 66, w, w, d)
        skin(image, neck, mix(p["base"], p["light"], 0.2), p["dark"], p["belly"], back_rows=2, belly_rows=3)
        spots(image, neck.top, p["spot"], 2, 1.5, 2.5)

    # head: 10 x 9 x 14, texOffs(108, 112); upper lip: 8 x 3 x 6, texOffs(160, 142)
    head = Box(108, 112, 10, 9, 14)
    skin(image, head, mix(p["base"], p["light"], 0.3), p["dark"], p["belly"], back_rows=2, belly_rows=2)
    x0, y0, x1, y1 = head.west
    eye(image, head.west, p["iris"], p["eye"], x1 - 5, y0 + 2)
    x0, y0, x1, y1 = head.east
    eye(image, head.east, p["iris"], p["eye"], x0 + 2, y0 + 2)
    x0, y0, x1, y1 = head.north
    paint(image, (x0, y1 - 2, x1, y1), p["mouth"], 3)
    paint(image, Box(160, 142, 8, 3, 6).all, mix(p["belly"], p["base"], 0.3), 4)

    # tail: 12 x 12 x 16, texOffs(160, 112); 9 x 9 x 16, texOffs(0, 142); 6 x 6 x 14, texOffs(56, 142); 3 x 3 x 12, texOffs(104, 142)
    for offset, w, d in ((160, 12, 16), (0, 9, 16), (56, 6, 14), (104, 3, 12)):
        tail = Box(offset, 142 if offset != 160 else 112, w, w, d)
        skin(image, tail, p["base"], p["dark"], p["belly"], back_rows=1, belly_rows=max(w // 3, 1))
        if w >= 9:
            spots(image, tail.top, p["spot"], 3, 1.5, 3.0)

    return image


def parasaurolophus_skin():
    """Green teal skin with dark stripes along the back, a pale belly, an orange crest and a duck bill."""
    p = PARASAUROLOPHUS
    image = np.zeros((SIZE, SIZE, 4), dtype=np.int32)

    # torso: 18 wide, 18 high, 28 long, texOffs(0, 0)
    body = Box(0, 0, 18, 18, 28)
    skin(image, body, p["base"], p["dark"], p["belly"], back_rows=3, belly_rows=4)
    for side in (body.west, body.east, body.south):
        stripes(image, side, p["stripe"], 6, 2, 6)
    paint(image, body.top, p["stripe"], 5)

    # thigh 8 x 9 x 8, texOffs(96, 0); shin 6 x 7 x 6, texOffs(132, 0); foot 7 x 3 x 10, texOffs(160, 0); arm 3 x 8 x 3, texOffs(200, 0)
    thigh = Box(96, 0, 8, 9, 8)
    skin(image, thigh, p["base"], p["dark"], p["belly"], back_rows=2, belly_rows=2)
    shin = Box(132, 0, 6, 7, 6)
    skin(image, shin, mix(p["base"], p["light"], 0.2), p["dark"], p["belly"], back_rows=1, belly_rows=1)
    paint(image, Box(160, 0, 7, 3, 10).all, p["foot"], 4)
    paint(image, Box(200, 0, 3, 8, 3).all, mix(p["base"], p["light"], 0.25), 4)

    # neck: 10 x 10 x 9, texOffs(0, 48)
    neck = Box(0, 48, 10, 10, 9)
    skin(image, neck, mix(p["base"], p["light"], 0.2), p["dark"], p["belly"], back_rows=2, belly_rows=3)

    # head: 9 x 9 x 12, texOffs(44, 48); bill: 8 x 5 x 5, texOffs(92, 48); lower jaw: 8 x 2 x 10, texOffs(124, 48)
    head = Box(44, 48, 9, 9, 12)
    skin(image, head, mix(p["base"], p["light"], 0.3), p["dark"], p["belly"], back_rows=2, belly_rows=2)
    x0, y0, x1, y1 = head.west
    eye(image, head.west, p["iris"], p["eye"], x1 - 5, y0 + 2)
    x0, y0, x1, y1 = head.east
    eye(image, head.east, p["iris"], p["eye"], x0 + 2, y0 + 2)
    bill = Box(92, 48, 8, 5, 5)
    paint(image, bill.all, p["bill"], 4)
    paint(image, bill.north, p["light"], 4)
    paint(image, (bill.north[0], bill.north[1] + 2, bill.north[2], bill.north[1] + 3), p["mouth"], 3)
    jaw = Box(124, 48, 8, 2, 10)
    paint(image, jaw.all, mix(p["bill"], p["belly"], 0.5), 4)
    paint(image, jaw.bottom, p["mouth"], 3)

    # crest: 3 x 19 x 6, texOffs(168, 48); orange with dark bands, the tip is darker. The box hangs from y = 0 down to -19,
    # so the top of its faces is the tip of the crest.
    crest = Box(168, 48, 3, 19, 6)
    paint(image, crest.all, p["crest"], 5)
    for face in (crest.west, crest.east):
        x0, y0, x1, y1 = face
        for y in range(y0 + 3, y1 - 1, 5):
            paint(image, (x0, y, x1, y + 2), p["crest_dark"], 4)
        paint(image, (x0, y0, x1, y0 + 2), p["crest_dark"], 4)
    for face in (crest.north, crest.south):
        x0, y0, x1, y1 = face
        for y in range(y0 + 3, y1 - 1, 5):
            paint(image, (x0, y, x1, y + 2), p["crest_dark"], 4)
    paint(image, crest.top, p["crest_dark"], 4)

    # tail: 10 x 8 x 12, texOffs(0, 72); 7 x 6 x 12, texOffs(48, 72); 4 x 4 x 11, texOffs(92, 72); 2 x 2 x 10, texOffs(128, 72)
    for offset, w, h, d in ((0, 10, 8, 12), (48, 7, 6, 12), (92, 4, 4, 11), (128, 2, 2, 10)):
        tail = Box(offset, 72, w, h, d)
        skin(image, tail, p["base"], p["dark"], p["belly"], back_rows=1, belly_rows=max(h // 3, 1))
        stripes(image, tail.west, p["stripe"], 6, 2, max(h - 3, 1))
        stripes(image, tail.east, p["stripe"], 6, 2, max(h - 3, 1))

    return image
