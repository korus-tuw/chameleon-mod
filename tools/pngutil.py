"""Minimal PNG reader and writer for 8 bit images (needs only zlib and numpy)."""
import struct
import zlib

import numpy as np


def _rebuild(raw_line, above, channels, filter_type):
    """Rebuilds one line of the filters "average" (3) and "Paeth" (4) sample by sample, as plain lists."""
    line = [0] * len(raw_line)
    for i in range(len(raw_line)):
        left = line[i - channels] if i >= channels else 0
        up = above[i]
        corner = above[i - channels] if i >= channels else 0
        if filter_type == 3:
            predictor = (left + up) >> 1
        else:
            # Paeth: the nearest of the left, the upper and the upper left sample to their common estimate
            estimate = left + up - corner
            distances = (abs(estimate - left), abs(estimate - up), abs(estimate - corner))
            predictor = (left, up, corner)[distances.index(min(distances))]
        line[i] = (raw_line[i] + predictor) & 255
    return line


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
        # every filter needs the samples that were already rebuilt: the pixel to the left in this row and the row above
        if filter_type == 0:
            rebuilt = row
        elif filter_type == 1:
            # the sum of everything to the left of the sample, one line of pixels per channel
            rebuilt = np.cumsum(row.reshape(-1, channels), axis=0).reshape(-1) & 255
        elif filter_type == 2:
            rebuilt = (row + previous) & 255
        else:
            rebuilt = np.array(_rebuild(raw_line=row.tolist(), above=previous.tolist(), channels=channels, filter_type=filter_type), dtype=np.int32)
        rows.append(rebuilt)
        previous = rebuilt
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
