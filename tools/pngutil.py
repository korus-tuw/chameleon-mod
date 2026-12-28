"""Minimal PNG reader and writer for 8 bit images (needs only zlib and numpy)."""
import struct
import zlib

import numpy as np


def read_png(data):
    """Returns an image as a float array of shape (height, width, 4) with channels from 0.0 to 1.0."""
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError("not a PNG file")
    pos = 8
    chunks = []
    while pos < len(data):
        length, kind = struct.unpack(">I4s", data[pos:pos + 8])
        chunks.append((kind, data[pos + 8:pos + 8 + length]))
        pos += 12 + length
    header = next(payload for kind, payload in chunks if kind == b"IHDR")
    width, height, depth, color, compression, filter_method, interlace = struct.unpack(">IIBBBBB", header)
    if depth not in (1, 2, 4, 8) or compression != 0 or filter_method != 0 or interlace != 0:
        raise ValueError("unsupported PNG format")
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[color]
    raw = zlib.decompress(b"".join(payload for kind, payload in chunks if kind == b"IDAT"))
    stride = (width * channels * depth + 7) // 8
    rows = []
    previous = np.zeros(stride, dtype=np.int32)
    pos = 0
    for _ in range(height):
        filter_type = raw[pos]
        row = np.frombuffer(raw[pos + 1:pos + 1 + stride], dtype=np.uint8).astype(np.int32)
        pos += 1 + stride
        up = previous
        left = np.concatenate(([0], row[:-1]))
        upper_left = np.concatenate(([0], up[:-1]))
        if filter_type == 0:
            pass
        elif filter_type == 1:
            row = (row + left) & 255
        elif filter_type == 2:
            row = (row + up) & 255
        elif filter_type == 3:
            row = (row + ((left + up) >> 1)) & 255
        elif filter_type == 4:
            pa = np.abs(left + up - upper_left - row)
            pb = np.abs(up - row)
            pc = np.abs(left - upper_left - row)
            row = (row + np.where((pa <= pb) & (pa <= pc), left, np.where(pb <= pc, up, upper_left))) & 255
        else:
            raise ValueError("unknown PNG filter")
        rows.append(row)
        previous = row
    bytes_ = np.stack(rows).astype(np.uint8)
    if depth == 8:
        image = bytes_.reshape(height, width, channels)
    else:
        bits = np.unpackbits(bytes_, axis=1)[:, :width * channels * depth].reshape(height, width, channels, depth)
        weights = 1 << np.arange(depth - 1, -1, -1, dtype=np.int32)
        image = (bits * weights).sum(axis=3)
    if color == 3:
        palette = next(payload for kind, payload in chunks if kind == b"PLTE")
        palette = np.frombuffer(palette, dtype=np.uint8).reshape(-1, 3)
        image = palette[image[:, :, 0]]
    if color == 4:
        gray, alpha = image[:, :, 0], image[:, :, 1]
        image = np.stack([gray, gray, gray, alpha], axis=-1)
    if image.shape[2] == 1:
        image = np.repeat(image, 3, axis=2)
    if image.shape[2] == 3:
        image = np.concatenate([image, np.full(image.shape[:2] + (1,), 255, dtype=image.dtype)], axis=2)
    return image.astype(np.float32) / 255.0


def write_png(path, image):
    """Writes a float or uint8 image of shape (height, width, 4), or (height, width, 3) with opaque alpha."""
    rgba = np.clip(np.round(image * 255.0), 0, 255).astype(np.uint8) if image.dtype.kind == "f" else image.astype(np.uint8)
    if rgba.shape[2] == 3:
        rgba = np.concatenate([rgba, np.full(rgba.shape[:2] + (1,), 255, dtype=np.uint8)], axis=2)
    height, width = rgba.shape[:2]
    raw = b"".join(b"\x00" + rgba[y].tobytes() for y in range(height))

    def chunk(kind, payload):
        return struct.pack(">I", len(payload)) + kind + payload + struct.pack(">I", zlib.crc32(kind + payload) & 0xFFFFFFFF)

    header = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    with open(path, "wb") as file:
        file.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
