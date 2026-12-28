"""Writes enlarged copies of the mod textures to tools/preview, to look at them.

Usage: python tools/preview_textures.py
"""
import os

import numpy as np

from pngutil import read_png, write_png

HERE = os.path.dirname(os.path.abspath(__file__))
TEXTURES = os.path.join(HERE, "..", "src", "main", "resources", "assets", "chameleon", "textures")


def on_white(image):
    alpha = image[:, :, 3:4]
    return image[:, :, :3] * alpha + (1.0 - alpha)


def enlarge(image, factor):
    return image.repeat(factor, axis=0).repeat(factor, axis=1)


def main():
    os.makedirs(os.path.join(HERE, "preview"), exist_ok=True)
    with open(os.path.join(TEXTURES, "entity", "chameleon.png"), "rb") as file:
        skin = on_white(read_png(file.read()))
    with open(os.path.join(TEXTURES, "item", "chameleon_spawn_egg.png"), "rb") as file:
        egg = on_white(read_png(file.read()))
    separator = np.full((768, 4, 3), 0.3)
    write_png(os.path.join(HERE, "preview", "textures.png"), np.concatenate([enlarge(skin, 12), separator, enlarge(egg, 48)], axis=1))
    print("skin", skin.shape, "egg", egg.shape)


if __name__ == "__main__":
    main()
