"""Shared helpers of the texture generators: noise, painting, and the layout of a box in an entity texture.
Needs only numpy (make_textures.py and dinosaur_skins.py use it).
"""
import numpy as np

# every texture starts from the same random numbers, so that running this again gives the same files
rng = np.random.default_rng(20261228)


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
