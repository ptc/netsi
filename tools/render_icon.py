#!/usr/bin/env python3
"""Renders the netsi app icon to screenshot/icon.png.

Uses the same geometry as app/src/main/res/drawable/ic_launcher_foreground.xml
(108dp viewport) on a dark rounded-square background (#1F1F1F, same as
@color/ic_launcher_background). Pure standard library, no dependencies.
Run from the repository root:  python3 tools/render_icon.py
"""

import struct
import zlib

SIZE = 512            # output size in px
SS = 4                # supersampling factor (anti-aliasing)
W = SIZE * SS
SCALE = W / 108.0     # 108dp viewport -> pixel buffer
BG = (0x1F, 0x1F, 0x1F)
FG = (0xFF, 0xFF, 0xFF)
CORNER = 0.22 * W     # rounded corner radius

# Arrow polygons in 108-viewport coordinates (identical to ic_launcher_foreground.xml)
DOWN = [(51, 30), (57, 30), (57, 42), (64, 42), (54, 54), (44, 42), (51, 42)]
UP = [(51, 84), (57, 84), (57, 72), (64, 72), (54, 60), (44, 72), (51, 72)]


def fill_poly(buf, pts, color):
    """Scanline polygon fill (even-odd) into an RGB bytearray."""
    pts = [(x * SCALE, y * SCALE) for x, y in pts]
    n = len(pts)
    col = bytes(color)
    for y in range(W):
        yc = y + 0.5
        xs = []
        for i in range(n):
            x1, y1 = pts[i]
            x2, y2 = pts[(i + 1) % n]
            if y1 == y2:
                continue
            if min(y1, y2) <= yc < max(y1, y2):
                xs.append(x1 + (yc - y1) * (x2 - x1) / (y2 - y1))
        xs.sort()
        for i in range(0, len(xs) - 1, 2):
            x0 = max(0, int(round(xs[i])))
            x1 = min(W, int(round(xs[i + 1])))
            if x1 > x0:
                o = (y * W + x0) * 3
                buf[o:o + (x1 - x0) * 3] = col * (x1 - x0)


def write_png(path, width, height, rgb):
    raw = bytearray()
    stride = width * 3
    for y in range(height):
        raw.append(0)  # filter type 0
        raw += rgb[y * stride:(y + 1) * stride]

    def chunk(tag, data):
        return (struct.pack(">I", len(data)) + tag + data
                + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF))

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0)  # 8-bit RGB
    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr)
           + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b""))
    with open(path, "wb") as f:
        f.write(png)


def main():
    buf = bytearray(W * W * 3)
    r = CORNER
    bg = bytes(BG)

    # Background: rounded square (scanline)
    for y in range(W):
        yc = y + 0.5
        if yc < r:
            inset = r - max(0.0, r * r - (r - yc) ** 2) ** 0.5
        elif yc > W - r:
            inset = r - max(0.0, r * r - (yc - (W - r)) ** 2) ** 0.5
        else:
            inset = 0.0
        x0 = int(round(inset))
        x1 = int(round(W - inset))
        if x1 > x0:
            o = (y * W + x0) * 3
            buf[o:o + (x1 - x0) * 3] = bg * (x1 - x0)

    fill_poly(buf, DOWN, FG)
    fill_poly(buf, UP, FG)

    # Downsample (box filter) to the output size
    out = bytearray(SIZE * SIZE * 3)
    n = SS * SS
    for y in range(SIZE):
        for x in range(SIZE):
            sr = sg = sb = 0
            for dy in range(SS):
                base = ((y * SS + dy) * W + x * SS) * 3
                for dx in range(SS):
                    o = base + dx * 3
                    sr += buf[o]
                    sg += buf[o + 1]
                    sb += buf[o + 2]
            o = (y * SIZE + x) * 3
            out[o] = sr // n
            out[o + 1] = sg // n
            out[o + 2] = sb // n

    write_png("screenshot/icon.png", SIZE, SIZE, out)
    print("wrote screenshot/icon.png (%dx%d)" % (SIZE, SIZE))


main()
