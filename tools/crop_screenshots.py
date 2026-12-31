"""Cuts the dinosaur pictures of README.md out of the full screen shots of the smoke test.

Usage: python tools/crop_screenshots.py [<folder with the pictures>]
The test writes 1280 x 720 pictures to run/screenshots (or, for a check in a real installation, to the screenshots
folder of its game directory); every entry below names one of them and the left and top edge of an 880 x 450 window
around the scene. The windows are written to screenshots/<name>.png under the names README.md uses. Only numpy is
needed.
"""
import os
import sys

import numpy as np

from pngutil import read_png, write_png

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
OUT = os.path.join(ROOT, "screenshots")
WIDTH, HEIGHT = 880, 450

# name in README.md, picture of the test, left edge, top edge
PICTURES = [
    ("triceratops", "dino_01_triceratops.png", 265, 145),
    ("brachiosaurus", "dino_02_brachiosaurus.png", 208, 125),
    ("parasaurolophus", "dino_03_parasaurolophus.png", 182, 132),
    ("dinosaurs", "dino_04_all.png", 325, 136),
    ("brachiosaurus_eating", "dino_05_brachiosaurus_eating.png", 400, 45),
    ("triceratops_charge", "dino_06_triceratops_charge.png", 165, 105),
    ("parasaurolophus_call", "dino_07_parasaurolophus_call.png", 250, 90),
    ("stegosaurus", "dino_09_stegosaurus.png", 240, 115),
    ("therizinosaurus", "dino_10_therizinosaurus.png", 180, 85),
    ("pteranodon_flight", "dino_12_pteranodon_flight.png", 200, 115),
    ("pteranodon_catch", "dino_13_pteranodon_catch.png", 200, 105),
    ("pteranodon_delivery", "dino_14_pteranodon_delivery.png", 280, 175),
    ("stegosaurus_tail", "dino_15_stegosaurus_tail.png", 400, 155),
    ("therizinosaurus_shearing", "dino_16_therizinosaurus_shearing.png", 210, 145),
]


def main():
    shots = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "run", "screenshots")
    os.makedirs(OUT, exist_ok=True)
    for name, shot, left, top in PICTURES:
        with open(os.path.join(shots, shot), "rb") as file:
            image = read_png(file.read())
        window = image[top:top + HEIGHT, left:left + WIDTH]
        write_png(os.path.join(OUT, name + ".png"), window)
        print(name, "from", shot)


if __name__ == "__main__":
    main()
