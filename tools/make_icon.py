"""Generates the icon of the mod, src/main/resources/assets/reptiles-and-dinosaurs/icon.png: a brachiosaurus in profile
drawn as 32 x 32 pixel art and enlarged four times, on a round sandy background.

Usage: python tools/make_icon.py
Only numpy is needed.
"""
import os

import numpy as np

from pngutil import write_png

N = 32
ICON = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "reptiles-and-dinosaurs", "icon.png")

SKIN = (0x7A, 0xB0, 0x5E)
SKIN_LIGHT = (0x9E, 0xC8, 0x7C)
SKIN_DARK = (0x52, 0x84, 0x42)
BELLY = (0xDC, 0xE2, 0xB0)
SPOT = (0x44, 0x70, 0x36)
SAND = (0xEE, 0xE2, 0xB4)
SAND_DARK = (0xDC, 0xC8, 0x8E)
OUTLINE = (0x24, 0x32, 0x1E)
PUPIL = (0x14, 0x12, 0x0C)

# pixel centres
yy, xx = np.mgrid[0:N, 0:N].astype(float) + 0.5

image = np.zeros((N, N, 4), dtype=np.int32)


def paint(mask, color):
    image[mask, :3] = color
    image[mask, 3] = 255


def ellipse(cx, cy, rx, ry):
    return ((xx - cx) / rx) ** 2 + ((yy - cy) / ry) ** 2 <= 1


def rectangle(x0, y0, x1, y1):
    """Pixels from (x0, y0) to (x1, y1), corners included."""
    return (xx >= x0 + 0.5) & (xx < x1 + 1.5) & (yy >= y0 + 0.5) & (yy < y1 + 1.5)


def triangle(a, b, c):
    """Inside of the triangle abc, all points as (x, y)."""

    def side(p, q):
        return (q[0] - p[0]) * (yy - p[1]) - (q[1] - p[1]) * (xx - p[0])

    first, second, third = side(a, b), side(b, c), side(c, a)
    return ((first >= 0) & (second >= 0) & (third >= 0)) | ((first <= 0) & (second <= 0) & (third <= 0))


def quad(a, b, c, d):
    """Inside of the quadrilateral abcd."""
    return triangle(a, b, c) | triangle(a, c, d)


# a round badge of sand with a darker rim
paint(ellipse(16, 16, 15.5, 15.5), SAND)
paint(ellipse(16, 16, 15.5, 15.5) & ~ellipse(16, 16, 14.2, 14.2), SAND_DARK)

# the dinosaur faces left: body, four legs, a long neck with a small head, a long tail
body = ellipse(18, 21, 7.5, 4.2)
neck = quad((11.5, 22.5), (15.5, 20.5), (10.5, 4.5), (7.5, 5.5))
head = ellipse(8.5, 5.5, 3.0, 1.9)
tail = triangle((23, 18.5), (24, 22.5), (30.5, 23.5))
legs = rectangle(12, 23, 13, 27) | rectangle(16, 23, 17, 27) | rectangle(20, 23, 21, 27) | rectangle(23, 23, 24, 27)
dinosaur = body | neck | head | tail | legs
paint(dinosaur, SKIN)
# the belly is light, the back darker with a few spots
paint(dinosaur & (yy > 22) & (xx > 12), BELLY)
paint(body & (yy < 19), SKIN_DARK)
paint(neck & (xx > 11.5) & (yy < 18), SKIN_DARK)
for x, y in ((15, 20), (19, 19), (22, 20), (10, 13), (9, 9)):
    paint(rectangle(x, y, x + 1, y) & dinosaur, SPOT)
# feet and the eye
paint(rectangle(12, 26, 13, 27) | rectangle(16, 26, 17, 27) | rectangle(20, 26, 21, 27) | rectangle(23, 26, 24, 27), SKIN_DARK)
paint(rectangle(7, 5, 7, 5), PUPIL)
paint(rectangle(8, 4, 8, 4), SKIN_LIGHT)
paint(rectangle(6, 7, 8, 7), SKIN_DARK)

# outline around the dinosaur
around = np.zeros_like(dinosaur)
around[1:, :] |= dinosaur[:-1, :]
around[:-1, :] |= dinosaur[1:, :]
around[:, 1:] |= dinosaur[:, :-1]
around[:, :-1] |= dinosaur[:, 1:]
paint(around & ~dinosaur, OUTLINE)


def main():
    os.makedirs(os.path.dirname(ICON), exist_ok=True)
    big = np.repeat(np.repeat(image, 4, axis=0), 4, axis=1)
    write_png(ICON, big / 255.0)
    print("written", os.path.normpath(ICON))


if __name__ == "__main__":
    main()
