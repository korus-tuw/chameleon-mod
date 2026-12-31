"""Generates the icon of the mod, src/main/resources/assets/reptiles-and-dinosaurs/icon.png: a chameleon in profile drawn as
32 x 32 pixel art and enlarged four times, in the colours of the skin (make_textures.py).

Usage: python tools/make_icon.py
Only numpy is needed.
"""
import os

import numpy as np

from pngutil import write_png

N = 32
ICON = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "reptiles-and-dinosaurs", "icon.png")

SKIN = (0x5E, 0xA8, 0x4A)
SKIN_LIGHT = (0x86, 0xC4, 0x6A)
SKIN_MID = (0x50, 0x96, 0x40)
BELLY = (0xD8, 0xEA, 0xA8)
CREST = (0x2E, 0x62, 0x26)
SPOT = (0xEC, 0xCC, 0x50)
IRIS = (0xF0, 0x98, 0x2C)
IRIS_LIGHT = (0xF8, 0xC4, 0x64)
PUPIL = (0x20, 0x1E, 0x1C)
MOUTH = (0x26, 0x46, 0x20)
OUTLINE = (0x1C, 0x2A, 0x18)

# pixel centres
yy, xx = np.mgrid[0:N, 0:N].astype(float) + 0.5

image = np.zeros((N, N, 4), dtype=np.int32)


def paint(mask, color):
    image[mask, :3] = color
    image[mask, 3] = 255


def ellipse(cx, cy, rx, ry):
    return ((xx - cx) / rx) ** 2 + ((yy - cy) / ry) ** 2 <= 1


def rectangle(x0, y0, x1, y1):
    return (xx >= x0 + 0.5) & (xx < x1 + 0.5) & (yy >= y0 + 0.5) & (yy < y1 + 0.5)


def triangle(a, b, c):
    """Inside of the triangle abc, all points as (x, y)."""

    def side(p, q):
        return (q[0] - p[0]) * (yy - p[1]) - (q[1] - p[1]) * (xx - p[0])

    first, second, third = side(a, b), side(b, c), side(c, a)
    return ((first >= 0) & (second >= 0) & (third >= 0)) | ((first <= 0) & (second <= 0) & (third <= 0))


# body with a light belly, the head faces left
body = ellipse(16, 14, 8, 5.5)
paint(body, SKIN)
paint(ellipse(16, 15.5, 6.5, 3.6) & (yy > 15.5), BELLY)
for x, y in ((12, 11), (17, 10), (21, 12), (14, 13), (19, 13)):
    paint(rectangle(x, y, x, y), SPOT)

# spikes on the back
for x in (12, 15, 18, 21, 23):
    top = 14 - 5.5 * np.sqrt(1 - ((x + 0.5 - 16) / 8) ** 2)
    paint(rectangle(x, int(top) - 1, x, int(top)), CREST)

# legs with feet that grip like pliers
for x in (12, 20):
    paint(rectangle(x, 19, x + 1, 23), SKIN_MID)
    paint(rectangle(x - 2, 24, x + 3, 25), SKIN_MID)
    paint(rectangle(x, 25, x + 1, 25), (0, 0, 0))
    image[25, x:x + 2, 3] = 0

# tail: a spiral behind the body
steps = 900
for index in range(steps):
    u = index / steps * 2.3 * 2 * np.pi
    radius = 4.6 - 3.2 * u / (2.3 * 2 * np.pi)
    angle = np.radians(252) + u
    px, py = 25.5 + radius * np.cos(angle), 19.5 + radius * np.sin(angle)
    paint(((xx - px) ** 2 + (yy - py) ** 2 <= 0.75) & ~body, SKIN_MID)

# head with a casque, a big eye and a mouth line
head = ellipse(8.5, 10.5, 5, 4.2)
paint(head & ~body, SKIN)
paint(head & (yy < 9.5) & ~body, SKIN_LIGHT)
paint(triangle((7, 8), (9.5, 2.5), (12.5, 9)), CREST)
paint(ellipse(8.5, 10.3, 2.6, 2.6), IRIS)
paint(ellipse(7.3, 10.5, 1.0, 1.1), PUPIL)
paint(rectangle(9, 8, 9, 8), IRIS_LIGHT)
paint(rectangle(3, 12, 7, 12), MOUTH)

# outline around everything
solid = image[:, :, 3] > 0
around = np.zeros_like(solid)
around[1:, :] |= solid[:-1, :]
around[:-1, :] |= solid[1:, :]
around[:, 1:] |= solid[:, :-1]
around[:, :-1] |= solid[:, 1:]
paint(around & ~solid, OUTLINE)


def main():
    os.makedirs(os.path.dirname(ICON), exist_ok=True)
    big = np.repeat(np.repeat(image, 4, axis=0), 4, axis=1)
    write_png(ICON, big / 255.0)
    print("written", os.path.normpath(ICON))


if __name__ == "__main__":
    main()
