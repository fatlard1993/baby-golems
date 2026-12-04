#!/usr/bin/env python3
"""Generate Baby Golems' mod menu icon: a grown iron golem front-on in the
grass under a daylight sky, its newborn at its side, a heart between them.

Both golems are the iron golem's own model, the cubes IronGolemModel builds,
seen from the front: every cube's front face is cut from the vanilla entity
texture by box UV and laid down far to near. The baby is the newborn this mod
draws on a Pandorical client: the same parts with the part transforms Shapes
gives a baby fed nothing (a head nine tenths the size on a body half as wide
and tall, short arms and legs), at half a grown one's height. Both are drawn at
two pixels to a model unit, so the baby is smaller only because it is smaller
in the game. The heart particle and the grass are vanilla's, at whole-number
scale, as on gold-golem's icon, which this one sits beside.

Pure stdlib PNG reader and writer (zlib + struct) so it runs without Pillow,
the same script generated art approach as the rest of the suite. Deterministic:
re-running produces identical bytes. Source pixels are read straight out of the
vanilla Minecraft jar and scaled nearest neighbour, never smoothed.

Usage: python3 generate_icon.py [path/to/minecraft.jar]
"""

import glob
import os
import struct
import sys
import zipfile
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "src/main/resources/assets/baby-golems-justfatlard/icon.png")

CLEAR = (0, 0, 0, 0)
_JAR = None


def minecraft_version():
    """The version this mod targets, so the icon is cut from the same jar the
    mod is built against rather than whatever happens to be cached."""
    path = os.path.join(HERE, "gradle.properties")
    if not os.path.exists(path):
        return None
    for line in open(path):
        key, sep, value = line.partition("=")
        if sep and key.strip() == "minecraft_version":
            return value.strip()
    return None


def find_jar():
    """Loom caches the remapped Minecraft jars after a build; that is where the
    vanilla art comes from. Override with an argument or $MINECRAFT_JAR."""
    global _JAR
    if _JAR:
        return _JAR
    if len(sys.argv) > 1:
        _JAR = sys.argv[1]
        return _JAR
    if os.environ.get("MINECRAFT_JAR"):
        _JAR = os.environ["MINECRAFT_JAR"]
        return _JAR
    cache = os.path.expanduser("~/.gradle/caches/fabric-loom")
    names = ("minecraft-merged.jar", "minecraft-client.jar")
    found = []
    version = minecraft_version()
    if version:
        for name in names:
            found += glob.glob(os.path.join(cache, version, name))
    if not found:
        for name in names:
            found += glob.glob(os.path.join(cache, "*", name))
    if not found:
        sys.exit("no cached Minecraft jar found: build the mod once, "
                 "or pass a jar path as the first argument")
    _JAR = max(found, key=os.path.getmtime)
    return _JAR


def vanilla(name):
    """Read assets/minecraft/textures/<name> out of the vanilla jar."""
    with zipfile.ZipFile(find_jar()) as jar:
        return decode_png(jar.read("assets/minecraft/textures/" + name))


def decode_png(data):
    """Minimal PNG reader: no interlacing, every colour type and bit depth
    vanilla actually ships. Returns rows of RGBA tuples."""
    pos = 8
    idat = b""
    width = height = depth = ctype = None
    palette = trns = None
    while pos < len(data):
        (length,) = struct.unpack(">I", data[pos:pos + 4])
        tag = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if tag == b"IHDR":
            width, height, depth, ctype, _, _, interlace = struct.unpack(">IIBBBBB", body)
            assert interlace == 0, "interlaced PNG not supported"
        elif tag == b"PLTE":
            palette = body
        elif tag == b"tRNS":
            trns = body
        elif tag == b"IDAT":
            idat += body
        elif tag == b"IEND":
            break

    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ctype]
    stride = (width * channels * depth + 7) // 8
    step = max(1, (channels * depth) // 8)
    raw = zlib.decompress(idat)
    out = bytearray(stride * height)
    prev = bytearray(stride)
    p = 0
    for y in range(height):
        filt = raw[p]
        p += 1
        line = bytearray(raw[p:p + stride])
        p += stride
        if filt == 1:
            for i in range(step, stride):
                line[i] = (line[i] + line[i - step]) & 0xFF
        elif filt == 2:
            for i in range(stride):
                line[i] = (line[i] + prev[i]) & 0xFF
        elif filt == 3:
            for i in range(stride):
                a = line[i - step] if i >= step else 0
                line[i] = (line[i] + ((a + prev[i]) >> 1)) & 0xFF
        elif filt == 4:
            for i in range(stride):
                a = line[i - step] if i >= step else 0
                b = prev[i]
                c = prev[i - step] if i >= step else 0
                pa, pb, pc = abs(b - c), abs(a - c), abs(a + b - 2 * c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[i] = (line[i] + pr) & 0xFF
        out[y * stride:(y + 1) * stride] = line
        prev = line

    pixels = []
    if depth < 8:
        per = 8 // depth
        mask = (1 << depth) - 1
        for y in range(height):
            base = y * stride
            row = []
            for x in range(width):
                i = x * channels
                value = (out[base + i // per] >> (8 - depth * (i % per + 1))) & mask
                if ctype == 3:
                    r, g, b = palette[value * 3:value * 3 + 3]
                    a = trns[value] if trns and value < len(trns) else 255
                    row.append((r, g, b, a))
                else:
                    v = value * 255 // mask
                    row.append((v, v, v, 255))
            pixels.append(row)
        return pixels

    for y in range(height):
        base = y * stride
        row = []
        for x in range(width):
            i = base + x * channels
            if ctype == 6:
                row.append(tuple(out[i:i + 4]))
            elif ctype == 2:
                row.append((out[i], out[i + 1], out[i + 2], 255))
            elif ctype == 4:
                row.append((out[i], out[i], out[i], out[i + 1]))
            elif ctype == 0:
                a = 0 if trns and out[i] == trns[1] else 255
                row.append((out[i], out[i], out[i], a))
            else:
                r, g, b = palette[out[i] * 3:out[i] * 3 + 3]
                a = trns[out[i]] if trns and out[i] < len(trns) else 255
                row.append((r, g, b, a))
        pixels.append(row)
    return pixels


def write_png(path, pixels):
    """pixels: rows of RGBA tuples."""
    height = len(pixels)
    width = len(pixels[0])
    raw = b"".join(b"\x00" + b"".join(bytes(px) for px in row) for row in pixels)

    def chunk(tag, body):
        c = tag + body
        return struct.pack(">I", len(body)) + c + struct.pack(">I", zlib.crc32(c))

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr)
           + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)
    print("wrote %s (%dx%d)" % (path, width, height))


def scale(pixels, n):
    """Nearest neighbour only: these are pixel textures, never smooth them."""
    return [[px for px in row for _ in range(n)] for row in pixels for _ in range(n)]



def paste(canvas, sprite, left, top):
    """Lay a sprite on the canvas, its transparent pixels left out."""
    for y, row in enumerate(sprite):
        for x, px in enumerate(row):
            if px[3] > 0 and 0 <= top + y < len(canvas) and 0 <= left + x < len(canvas[0]):
                canvas[top + y][left + x] = px


def crop(pixels, left, top, width, height):
    return [row[left:left + width] for row in pixels[top:top + height]]


def solid(width, height, colour):
    return [[colour] * width for _ in range(height)]


def blank():
    return [[CLEAR] * 128 for _ in range(128)]


def outline(canvas, colour):
    """A one pixel rim round everything opaque, so a shape holds its edge when
    the mod menu draws the icon at 32px."""
    h, w = len(canvas), len(canvas[0])
    out = [row[:] for row in canvas]
    for y in range(h):
        for x in range(w):
            if canvas[y][x][3]:
                continue
            if any(0 <= y + dy < h and 0 <= x + dx < w and canvas[y + dy][x + dx][3]
                   for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1))):
                out[y][x] = colour
    return out


SKY = (0x78, 0xA7, 0xFF, 0xFF)
RIM = (0x14, 0x12, 0x10, 0xFF)
UNIT = 2  # pixels to a model unit, for everything in the scene
FEET = 116  # the row the golems' soles stand on
HEARTS = ((59, 44, 3), (67, 16, 2))  # left, top, pixels to a texel

# IronGolemModel.createBodyLayer: part -> (pivot, [(origin, size, uv, mirror)]).
IRON_GOLEM = {
    "head": ((0, -7, -2), [((-4, -12, -5.5), (8, 10, 8), (0, 0), False),
                           ((-1, -5, -7.5), (2, 4, 2), (24, 0), False)]),
    "body": ((0, -7, 0), [((-9, -2, -6), (18, 12, 11), (0, 40), False),
                          ((-4.5, 10, -3), (9, 5, 6), (0, 70), False)]),
    "right_arm": ((0, -7, 0), [((-13, -2.5, -3), (4, 30, 6), (60, 21), False)]),
    "left_arm": ((0, -7, 0), [((9, -2.5, -3), (4, 30, 6), (60, 58), False)]),
    "right_leg": ((-4, 11, 0), [((-3.5, -3, -3), (6, 16, 5), (37, 0), False)]),
    "left_leg": ((5, 11, 0), [((-3.5, -3, -3), (6, 16, 5), (60, 0), True)]),
}

# Shapes.solve(IRON, GOLEM, 0): a newborn's part transforms, scale (x, y) and
# y offset, worked out the same way, and the entity's size.
NEWBORN = (0.9, 0.6, 0.55, 0.6, 0.42, 0.65, 0.45)
NEWBORN_SIZE = 0.5


def newborn_transforms():
    head, body_x, body_y, arm_x, arm_y, leg_x, leg_y = NEWBORN
    feet, leg_top, leg_bottom, body_top, body_bottom, head_top, head_bottom = 24, 8, 24, -9, 8, -19, -9
    leg_offset = feet - leg_y * leg_bottom
    leg_top_now = leg_y * leg_top + leg_offset
    body_offset = leg_top_now - body_y * body_bottom
    body_pivot = body_y * -7 + body_offset
    body_top_now = body_y * body_top + body_offset
    arm_offset = body_pivot - (-7) * arm_y
    head_offset = body_top_now - head * head_bottom
    top = head * head_top + head_offset
    # Drawn larger by as much as the baby shape stands shorter, so it fills
    # its size's full height; and that size is half a grown one's.
    draw = (feet - top) / (feet - head_top)
    size = NEWBORN_SIZE / draw
    return {
        "head": (head, head, head_offset), "body": (body_x, body_y, body_offset),
        "right_arm": (arm_x, arm_y, arm_offset), "left_arm": (arm_x, arm_y, arm_offset),
        "right_leg": (leg_x, leg_y, leg_offset), "left_leg": (leg_x, leg_y, leg_offset),
    }, size


def front_view(transforms=None, size=1.0):
    """The golem seen straight from the front at UNIT pixels to a model unit,
    its feet at the bottom edge and its middle at x = 0 of a layer centred on
    it. Each cube shows its front face, which box UV puts at (u + depth,
    v + depth), width by height; mirrored cubes flip it. A part transform
    moves and scales a part as Pandorical does (position * scale + offset),
    and the whole is then scaled by the entity's size about its feet. Returns
    the arms and the rest of it as two layers, and the layer's width."""
    skin = vanilla("entity/iron_golem/iron_golem.png")
    faces = []
    for name, ((px, py, pz), cubes) in IRON_GOLEM.items():
        sx, sy, oy = (transforms or {}).get(name, (1, 1, 0))
        for (ox, oy0, oz), (w, h, d), (u, v), mirror in cubes:
            face = crop(skin, u + d, v + d, w, h)
            if mirror:
                face = [row[::-1] for row in face]
            x0 = sx * (px + ox)
            y0 = sy * (py + oy0) + oy
            x1, y1 = x0 + sx * w, y0 + sy * h
            # Scaled about the feet (y = 24), then to pixels.
            rect = [UNIT * size * x0, UNIT * size * (y0 - 24), UNIT * size * x1, UNIT * size * (y1 - 24)]
            faces.append((-(pz + oz), rect, face, name.endswith("arm")))
    faces.sort(key=lambda f: f[0])
    half = int(max(max(abs(f[1][0]), abs(f[1][2])) for f in faces) + 0.999)
    tall = int(-min(f[1][1] for f in faces) + 0.999)
    arms = [[CLEAR] * (2 * half) for _ in range(tall)]
    trunk = [[CLEAR] * (2 * half) for _ in range(tall)]
    for _, (x0, y0, x1, y1), face, arm in faces:
        layer = arms if arm else trunk
        left, right = round(x0) + half, round(x1) + half
        top, bottom = round(y0) + tall, round(y1) + tall
        h, w = len(face), len(face[0])
        for y in range(top, bottom):
            for x in range(left, right):
                tu = min(w - 1, int((x + 0.5 - (x0 + half)) * w / (x1 - x0)))
                tv = min(h - 1, int((y + 0.5 - (y0 + tall)) * h / (y1 - y0)))
                if face[tv][tu][3]:
                    layer[y][x] = face[tv][tu]
    return arms, trunk, half


def golem(transforms=None, size=1.0):
    """A golem, its trunk rimmed over its arms. Returns it and its half width."""
    arms, trunk, half = front_view(transforms, size)
    sprite = [row[:] for row in arms]
    paste(sprite, outline(trunk, RIM), 0, 0)
    return sprite, half


def build_icon():
    canvas = solid(128, 128, SKY)
    figures = blank()
    # The grown one on the left, as big as two pixels to a unit makes it: 26
    # units wide and 43 tall, its feet in the grass.
    grown, half = golem()
    paste(figures, grown, 32 - half, FEET - len(grown))
    # Its newborn on the right, at the same two pixels to a unit.
    transforms, size = newborn_transforms()
    baby, half = golem(transforms, size)
    paste(figures, baby, 96 - half, FEET - len(baby))
    paste(canvas, outline(figures, RIM), 0, 0)
    # A heart between them, the breeding particle, and a smaller one drifting
    # up off it.
    for x, y, n in HEARTS:
        paste(canvas, outline(scale(vanilla("particle/heart.png"), n), RIM), x, y)
    # The grass they stand in, a row of grass blocks across the bottom.
    side = scale(vanilla("block/grass_block_side.png"), 2)
    ground = blank()
    for x in range(0, 128, 32):
        paste(ground, side, x, FEET)
    paste(canvas, outline(ground, RIM), 0, 0)
    return canvas


if __name__ == "__main__":
    icon = build_icon()
    assert len(icon) == 128 and len(icon[0]) == 128, "mod menu icons are 128x128"
    write_png(OUT, icon)
