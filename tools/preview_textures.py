"""Writes enlarged copies of the mod textures to tools/preview, to look at them: chameleon.png with the skin of the
chameleon and its spawn egg, lizards.png with the six colours of the lizard, eggs.png with both spawn eggs.

Usage: python tools/preview_textures.py
"""
import os

import numpy as np

from pngutil import read_png, write_png

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "..", "src", "main", "resources", "assets")
TEXTURES = os.path.join(ASSETS, "reptiles-and-dinosaurs", "textures")
# the two eggs of the time before the rename live in the old namespace
LEGACY_EGGS = os.path.join(ASSETS, "chameleon", "textures", "item")
COLOURS = ("green", "sand", "blue", "orange", "gray", "red")


def on_white(image):
    alpha = image[:, :, 3:4]
    return image[:, :, :3] * alpha + (1.0 - alpha)


def load(*path):
    with open(os.path.join(TEXTURES, *path), "rb") as file:
        return on_white(read_png(file.read()))


def load_egg(name):
    with open(os.path.join(LEGACY_EGGS, name), "rb") as file:
        return on_white(read_png(file.read()))


def enlarge(image, factor):
    return image.repeat(factor, axis=0).repeat(factor, axis=1)


def side_by_side(images):
    separator = np.full((images[0].shape[0], 4, 3), 0.3)
    parts = []
    for image in images:
        if parts:
            parts.append(separator)
        parts.append(image)
    return np.concatenate(parts, axis=1)


def main():
    os.makedirs(os.path.join(HERE, "preview"), exist_ok=True)
    preview = os.path.join(HERE, "preview")
    write_png(os.path.join(preview, "chameleon.png"), side_by_side([enlarge(load("entity", "chameleon.png"), 6), enlarge(load_egg("chameleon_spawn_egg.png"), 48)]))
    write_png(os.path.join(preview, "lizards.png"), side_by_side([enlarge(load("entity", "lizard", colour + ".png"), 6) for colour in COLOURS]))
    write_png(os.path.join(preview, "eggs.png"), side_by_side([
        enlarge(load_egg("chameleon_spawn_egg.png"), 24),
        enlarge(load_egg("lizard_spawn_egg.png"), 24),
        enlarge(load("item", "triceratops_spawn_egg.png"), 24),
        enlarge(load("item", "brachiosaurus_spawn_egg.png"), 24),
        enlarge(load("item", "parasaurolophus_spawn_egg.png"), 24),
    ]))
    # the skins of the dinosaurs are 256 x 256: the used regions lie in the upper left quarter, which is enough to see
    write_png(os.path.join(preview, "dinosaurs.png"), side_by_side([
        load("entity", "dinosaur", name + ".png")[:128, :192] for name in ("triceratops", "brachiosaurus", "parasaurolophus")
    ]))
    print("written", preview)


if __name__ == "__main__":
    main()
