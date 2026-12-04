#!/usr/bin/env python3
"""
Genera las texturas del mod Dragon Realm (bloques, objetos, armadura y criaturas).

Todas las texturas se pintan de cero con ruido y paletas propias; para las criaturas se
usa la distribución UV de cada modelo (cajas uv(u, v) de tamaño w x h x d).

Uso (desde la raíz del proyecto):
    python3 tools/gen_textures.py

Requiere Pillow (pip install pillow). Cambia colores o semillas y vuelve a ejecutarlo.
"""
import math
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "mimod", "textures")


def out(path, img):
    full = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    img.save(full)


def clamp(v):
    return max(0, min(255, int(v)))


def shade(c, f):
    return tuple(clamp(x * f) for x in c[:3]) + ((c[3],) if len(c) == 4 else ())


def jitter(rng, c, amount):
    d = rng.uniform(-amount, amount)
    return tuple(clamp(x + d) for x in c[:3]) + ((c[3],) if len(c) == 4 else (255,))


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


# ------------------------------------------------------------------------------------------- bloques

def noise_tex(seed, base, amount, speckle=None, speckle_chance=0.0):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = jitter(rng, base, amount)
            if speckle and rng.random() < speckle_chance:
                c = jitter(rng, speckle, amount / 2)
            img.putpixel((x, y), c)
    return img


def bricks_tex(seed, base, mortar):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        row = y // 4
        for x in range(16):
            offset = 4 if row % 2 else 0
            if y % 4 == 3 or (x + offset) % 8 == 7:
                c = jitter(rng, mortar, 6)
            else:
                edge = 1.12 if y % 4 == 0 else (0.9 if y % 4 == 2 else 1.0)
                c = jitter(rng, shade(base, edge), 10)
            img.putpixel((x, y), c)
    return img


def grass_side_tex(seed, soil, moss):
    rng = random.Random(seed)
    img = noise_tex(seed, soil, 12, (90, 70, 85), 0.08)
    for x in range(16):
        depth = 3 + rng.randint(0, 2)
        for y in range(depth):
            img.putpixel((x, y), jitter(rng, moss, 14))
    return img


def log_side_tex(seed, bark, line):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    cols = [rng.random() < 0.3 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            c = jitter(rng, line if cols[x] else bark, 8)
            img.putpixel((x, y), c)
    return img


def log_top_tex(seed, bark, ring_a, ring_b):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                c = jitter(rng, bark, 8)
            else:
                r = math.hypot(x - 7.5, y - 7.5)
                c = jitter(rng, ring_a if int(r) % 2 == 0 else ring_b, 6)
            img.putpixel((x, y), c)
    return img


def planks_tex(seed, base):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if y % 4 == 3:
                c = jitter(rng, shade(base, 0.6), 4)
            elif (x == 7 and (y // 4) % 2 == 0) or (x == 15 and (y // 4) % 2 == 1):
                c = jitter(rng, shade(base, 0.7), 4)
            else:
                c = jitter(rng, shade(base, 1.0 + 0.08 * math.sin(x * 1.3 + y)), 6)
            img.putpixel((x, y), c)
    return img


def leaves_tex(seed, base):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if rng.random() < 0.22:
                img.putpixel((x, y), (0, 0, 0, 0))
            else:
                img.putpixel((x, y), jitter(rng, shade(base, rng.choice([0.8, 1.0, 1.15])), 10))
    return img


def crystal_tex(seed, a, b, alpha):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            t = (math.sin((x + y) * 0.7) + math.sin((x - y) * 0.5) + 2) / 4
            c = jitter(rng, mix(a, b, t), 8)
            if x in (0, 15) or y in (0, 15):
                c = shade(c, 1.25)
            img.putpixel((x, y), c[:3] + (alpha,))
    return img


def cross_sprite(art, palette):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(art):
        for x, ch in enumerate(row):
            if ch in palette:
                img.putpixel((x, y), palette[ch])
    return img


SAPLING = [
    "................",
    "................",
    "......LL........",
    ".....LLLL..L....",
    "....LLLLLLLLL...",
    "....LDLLLLDLL...",
    ".....LLLDLLL....",
    "......LLSLL.....",
    "....LL..S.......",
    "...LLLL.S.......",
    "....LL..S.LL....",
    "........SLLLL...",
    "........S.LL....",
    "........S.......",
    "........S.......",
    "................",
]

BLOOM = [
    "................",
    "................",
    "......P.P.......",
    ".....PCPCP......",
    "....PCCWCCP.....",
    ".....PCCCP......",
    "......PSP.......",
    ".......S........",
    ".......S..LL....",
    "...LL..S.LL.....",
    "....LL.SLL......",
    ".....LLS........",
    ".......S........",
    ".......S........",
    ".......S........",
    "................",
]

CLUSTER = [
    "................",
    "................",
    ".......W........",
    "......WCL.......",
    "......CCL...W...",
    "..W...CCL..WCL..",
    "..CL..CCL..CCL..",
    "..CL..CCL..CCL..",
    ".WCCL.CCL..CCL..",
    ".CCCL.CCCL.CCL..",
    ".CCCLCCCCLCCCL..",
    ".DCCLDCCCLDCCL..",
    "..DDDDDDDDDDD...",
    "................",
    "................",
    "................",
]


def gen_blocks():
    b = "block/"
    out(b + "void_stone.png", noise_tex(1, (54, 42, 72), 10, (36, 28, 50), 0.12))
    out(b + "void_stone_bricks.png", bricks_tex(2, (66, 52, 88), (30, 22, 40)))
    out(b + "void_soil.png", noise_tex(3, (66, 46, 60), 12, (90, 70, 85), 0.08))
    out(b + "void_grass_top.png", noise_tex(4, (96, 52, 150), 16, (140, 90, 200), 0.1))
    out(b + "void_grass_side.png", grass_side_tex(5, (66, 46, 60), (96, 52, 150)))
    out(b + "dragon_ash.png", noise_tex(6, (112, 104, 104), 14, (235, 120, 45), 0.04))
    out(b + "void_log.png", log_side_tex(7, (46, 32, 60), (30, 20, 40)))
    out(b + "void_log_top.png", log_top_tex(8, (46, 32, 60), (130, 80, 170), (100, 55, 140)))
    out(b + "void_planks.png", planks_tex(9, (108, 66, 140)))
    out(b + "void_leaves.png", leaves_tex(10, (120, 44, 170)))
    out(b + "draconic_obsidian.png", noise_tex(12, (22, 14, 34), 8, (150, 60, 220), 0.07))
    out(b + "dragon_crystal_block.png", crystal_tex(11, (90, 220, 240), (170, 110, 255), 215))
    out(b + "void_sapling.png", cross_sprite(SAPLING, {
        "L": (130, 60, 190, 255), "D": (90, 35, 140, 255), "S": (60, 40, 70, 255)}))
    out(b + "void_bloom.png", cross_sprite(BLOOM, {
        "P": (120, 230, 255, 255), "C": (70, 180, 240, 255), "W": (240, 255, 255, 255),
        "S": (40, 90, 90, 255), "L": (50, 120, 110, 255)}))
    out(b + "dragon_crystal_cluster.png", cross_sprite(CLUSTER, {
        "W": (235, 255, 255, 255), "C": (110, 210, 245, 255), "L": (170, 120, 255, 255), "D": (70, 60, 120, 255)}))


# ------------------------------------------------------------------------------------------- objetos

def item_from_art(art, palette):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(art):
        for x, ch in enumerate(row):
            if ch in palette:
                img.putpixel((x, y), palette[ch])
    return img


SWORD = [
    "................",
    "............OOO.",
    "...........OLAO.",
    "..........OLAO..",
    ".........OLAO...",
    "........OLAO....",
    ".......OLAO.....",
    "......OLAO......",
    "..GG.OLAO.......",
    "...GGLAO........",
    "....GGO.........",
    "....HGG.........",
    "...H..GG........",
    "..H.............",
    ".PP.............",
    ".PP.............",
]

AXE = [
    "................",
    "....OOO.........",
    "...OLLAO........",
    "..OLLLLAO.H.....",
    "..OLLLLLOH......",
    "...OLLLOH.......",
    "....OOOH........",
    "......H.........",
    ".....H..........",
    "....H...........",
    "...H............",
    "..H.............",
    ".H..............",
    "................",
    "................",
    "................",
]

PICKAXE = [
    "................",
    "...OOOOOOO......",
    "..OAAALLLLO.....",
    ".OLO....HOLO....",
    ".OO....H..OO....",
    "......H.........",
    ".....H..........",
    "....H...........",
    "...H............",
    "..H.............",
    ".H..............",
    "................",
    "................",
    "................",
    "................",
    "................",
]

HELMET = [
    "................",
    "................",
    "................",
    "....OOOOOOOO....",
    "...OLAAAALLLO...",
    "...OLLLLLLLLO...",
    "...OLOOOOOOLO...",
    "...OO......OO...",
    "...OO......OO...",
    "................",
]

CHESTPLATE = [
    "................",
    "..OOO....OOO....",
    ".OLAAOOOOLLLO...",
    ".OLLLLLLLLLLO...",
    ".OOOLLAALLOOO...",
    "...OLLLLLLO.....",
    "...OLLAALLO.....",
    "...OLLLLLLO.....",
    "...OLLLLLLO.....",
    "...OOOOOOOO.....",
]

LEGGINGS = [
    "................",
    "...OOOOOOOOO....",
    "...OLAAAALLO....",
    "...OLLLOLLLO....",
    "...OLLO.OLLO....",
    "...OLLO.OLLO....",
    "...OLAO.OLAO....",
    "...OLLO.OLLO....",
    "...OOOO.OOOO....",
]

BOOTS = [
    "................",
    "................",
    "................",
    "................",
    "...OOO...OOO....",
    "...OAO...OAO....",
    "...OLO...OLO....",
    "..OLLO..OLLO....",
    "..OLLO..OLLO....",
    "..OOOO..OOOO....",
]

SHARD = [
    "................",
    "................",
    ".........O......",
    "........OAO.....",
    ".......OAALO....",
    "......OALLLO....",
    ".....OALLLO.....",
    "....OALLLDO.....",
    "...OALLLDO......",
    "...OLLLDO.......",
    "....OLDO........",
    ".....OO.........",
    "................",
    "................",
    "................",
    "................",
]

ESSENCE = [
    "................",
    "................",
    "......OOOO......",
    ".....OLLLLO.....",
    "....OLAALLLO....",
    "...OLADLLDLLO...",
    "...OLLDLLDLLO...",
    "...OLLLLLLLLO...",
    "...OLLDDDDLLO...",
    "....OLLLLLLO....",
    ".....OLDDLO.....",
    "......OOOO......",
    "................",
    "................",
    "................",
    "................",
]

HEART = [
    "................",
    "................",
    "...OOO...OOO....",
    "..OLALO.OLLLO...",
    ".OLAALLOLLLLDO..",
    ".OLALLLLLLLLDO..",
    ".OLLLLLLLLLLDO..",
    ".OLLLLLLLLLDDO..",
    "..OLLLLLLLLDO...",
    "...OLLLLLLDO....",
    "....OLLLLDO.....",
    ".....OLLDO......",
    "......OLO.......",
    ".......O........",
    "................",
    "................",
]


def shift(art, dy):
    blank = "." * 16
    rows = ([blank] * dy + list(art))[:16]
    return rows + [blank] * (16 - len(rows))


def gen_items():
    void = {"O": (34, 14, 60, 255), "L": (150, 92, 232, 255), "A": (225, 195, 255, 255),
            "D": (90, 50, 150, 255), "H": (70, 46, 92, 255), "G": (90, 220, 240, 255), "P": (60, 200, 230, 255)}
    wither = {"O": (12, 12, 14, 255), "L": (64, 64, 70, 255), "A": (190, 190, 205, 255),
              "D": (30, 30, 34, 255), "H": (40, 30, 30, 255), "G": (25, 25, 28, 255), "P": (120, 20, 20, 255)}
    i = "item/"
    out(i + "void_sword.png", item_from_art(SWORD, void))
    out(i + "void_axe.png", item_from_art(AXE, void))
    out(i + "void_pickaxe.png", item_from_art(PICKAXE, void))
    out(i + "void_helmet.png", item_from_art(shift(HELMET, 2), void))
    out(i + "void_chestplate.png", item_from_art(shift(CHESTPLATE, 3), void))
    out(i + "void_leggings.png", item_from_art(shift(LEGGINGS, 3), void))
    out(i + "void_boots.png", item_from_art(shift(BOOTS, 2), void))
    out(i + "void_shard.png", item_from_art(SHARD, void))
    out(i + "wither_sword.png", item_from_art(SWORD, wither))
    out(i + "wither_essence.png", item_from_art(ESSENCE, wither))
    dragon = {"O": (40, 6, 10, 255), "L": (200, 30, 40, 255), "A": (255, 170, 120, 255),
              "D": (120, 14, 24, 255), "H": (70, 40, 20, 255), "G": (240, 190, 60, 255), "P": (190, 90, 255, 255)}
    out(i + "dragon_sword.png", item_from_art(SWORD, dragon))
    out(i + "dragon_heart.png", item_from_art(HEART, dragon))


# ------------------------------------------------------------------------------------------- cajas UV

def paint_box(img, u, v, w, h, d, fn):
    """Pinta las 6 caras de una caja con la distribución UV estándar de Minecraft.
    fn(face, x, y, fw, fh) -> color (o None para dejar transparente)."""
    faces = {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }
    W, H = img.size
    for face, (fx, fy, fw, fh) in faces.items():
        for y in range(fh):
            for x in range(fw):
                px, py = fx + x, fy + y
                if 0 <= px < W and 0 <= py < H:
                    c = fn(face, x, y, fw, fh)
                    if c is not None:
                        img.putpixel((px, py), c)


def surface(rng, base, amount=12, border=0.75):
    def fn(face, x, y, fw, fh):
        c = jitter(rng, base, amount)
        if face == "bottom":
            c = shade(c, 0.8)
        if x == 0 or y == 0 or x == fw - 1 or y == fh - 1:
            c = shade(c, border)
        return c
    return fn


def with_eyes(rng, base, eye, eye_row, eye_cols, amount=10, extra=None):
    inner = surface(rng, base, amount)

    def fn(face, x, y, fw, fh):
        if face == "front":
            if y == eye_row and x in eye_cols:
                return eye
            if extra:
                c = extra(x, y, fw, fh)
                if c is not None:
                    return c
        return inner(face, x, y, fw, fh)
    return fn


def scales(rng, a, b, glow=None, glow_chance=0.0):
    def fn(face, x, y, fw, fh):
        c = a if (x + (y // 2) % 2) % 2 == 0 else b
        if glow and rng.random() < glow_chance:
            return glow
        c = jitter(rng, c, 8)
        if x == 0 or y == 0 or x == fw - 1 or y == fh - 1:
            c = shade(c, 0.8)
        return c
    return fn


def gen_entities():
    e = "entity/"

    # Caballero Dracónico (modelo de esqueleto, 64x32)
    rng = random.Random(100)
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    helm = (40, 22, 62)
    visor = (200, 120, 255, 255)
    paint_box(img, 0, 0, 8, 8, 8, with_eyes(rng, helm, visor, 4, range(1, 7),
              extra=lambda x, y, fw, fh: (230, 190, 90, 255) if y == 1 else None))
    gold = (210, 170, 70, 255)
    paint_box(img, 16, 16, 8, 12, 4, lambda f, x, y, fw, fh: (
        gold if (y == 0 or y == 7) else
        (180, 90, 255, 255) if f == "front" and 3 <= x <= 4 and 2 <= y <= 5 else
        shade(jitter(rng, (34, 20, 52), 8), 0.8 if x in (0, fw - 1) else 1.0)))
    bone = lambda f, x, y, fw, fh: (150, 90, 230, 255) if y % 4 == 2 else jitter(rng, (30, 24, 40), 8)
    paint_box(img, 40, 16, 2, 12, 2, bone)
    paint_box(img, 0, 16, 2, 12, 2, bone)
    out(e + "dragon_knight.png", img)

    # Hechicero del Vacío (modelo de illager, 64x64)
    rng = random.Random(200)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    skin = (150, 130, 175)
    eye = (90, 255, 230, 255)
    paint_box(img, 0, 0, 8, 10, 8, with_eyes(rng, skin, eye, 5, (1, 2, 5, 6),
              extra=lambda x, y, fw, fh: (60, 30, 80, 255) if y <= 2 else None))
    paint_box(img, 24, 0, 2, 4, 2, surface(rng, shade(skin, 0.9), 6))
    robe = (62, 20, 92)
    trim = (225, 180, 80, 255)
    rune = (120, 240, 255, 255)

    def robe_fn(f, x, y, fw, fh):
        if x in (0, fw - 1):
            return trim
        if f == "front" and x == fw // 2 and y % 3 == 0:
            return rune
        return jitter(rng, shade(robe, 1.0 - y / (fh * 3)), 8)
    paint_box(img, 16, 20, 8, 12, 6, robe_fn)
    paint_box(img, 0, 38, 8, 20, 6, robe_fn)
    sleeve = surface(rng, (70, 26, 102), 8)
    paint_box(img, 44, 22, 4, 8, 4, sleeve)
    paint_box(img, 40, 38, 8, 4, 4, sleeve)
    paint_box(img, 0, 22, 4, 12, 4, surface(rng, (30, 14, 44), 6))
    paint_box(img, 40, 46, 4, 12, 4, lambda f, x, y, fw, fh: jitter(rng, skin, 6) if y >= fh - 3 else sleeve(f, x, y, fw, fh))
    out(e + "void_sorcerer.png", img)

    # Dragón del Vacío (modelo de phantom, 64x64)
    rng = random.Random(300)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    a, b = (48, 22, 80), (64, 30, 104)
    membrane = (170, 50, 200)
    paint_box(img, 0, 8, 5, 3, 9, scales(rng, a, b))
    paint_box(img, 3, 20, 3, 2, 6, scales(rng, a, b))
    paint_box(img, 4, 29, 1, 1, 6, scales(rng, a, b))
    wing = lambda f, x, y, fw, fh: (
        jitter(rng, membrane if f in ("top", "bottom") else a, 10) if (x + y) % 5 else (230, 120, 255, 255))
    paint_box(img, 23, 12, 6, 2, 9, wing)
    paint_box(img, 16, 24, 13, 1, 9, wing)
    paint_box(img, 0, 0, 7, 3, 5, with_eyes(rng, b, (120, 255, 120, 255), 1, (1, 5)))
    out(e + "void_wyvern.png", img)

    # Titán del Vacío (modelo de devastador, 128x128)
    rng = random.Random(400)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    hide = (36, 30, 48)
    crack = (190, 90, 255, 255)

    def cracked(f, x, y, fw, fh):
        n = math.sin(x * 0.9 + y * 0.35) + math.sin(y * 0.8 - x * 0.3)
        if abs(n) < 0.12:
            return crack
        c = jitter(rng, hide, 10)
        if x == 0 or y == 0 or x == fw - 1 or y == fh - 1:
            c = shade(c, 0.7)
        return c

    def head(f, x, y, fw, fh):
        if f == "front" and y in (5, 6) and (x in (2, 3, 4) or x in (fw - 5, fw - 4, fw - 3)):
            return (255, 90, 230, 255)
        return cracked(f, x, y, fw, fh)
    paint_box(img, 0, 0, 16, 20, 16, head)
    paint_box(img, 68, 73, 10, 10, 18, cracked)
    paint_box(img, 74, 55, 2, 14, 4, lambda f, x, y, fw, fh: jitter(rng, mix((110, 220, 245), (170, 110, 255), y / fh), 10))
    paint_box(img, 0, 36, 16, 3, 16, lambda f, x, y, fw, fh: (235, 225, 210, 255) if f == "front" and x % 2 == 0 else cracked(f, x, y, fw, fh))
    paint_box(img, 0, 55, 14, 16, 20, cracked)
    paint_box(img, 0, 91, 12, 13, 18, cracked)
    paint_box(img, 96, 0, 8, 37, 8, cracked)
    paint_box(img, 64, 0, 8, 37, 8, cracked)
    out(e + "void_titan.png", img)

    # Bisonte del Vacío (modelo de vaca, 64x32)
    rng = random.Random(500)
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    fur = (44, 36, 92)
    spot = (150, 130, 220)

    def spotted(f, x, y, fw, fh):
        if math.sin(x * 1.1) * math.sin(y * 0.9) > 0.75:
            return jitter(rng, spot, 8)
        return jitter(rng, fur, 10)
    paint_box(img, 0, 0, 8, 8, 6, with_eyes(rng, fur, (240, 240, 255, 255), 3, (1, 6),
              extra=lambda x, y, fw, fh: (120, 100, 160, 255) if y >= 6 and 2 <= x <= 5 else None))
    paint_box(img, 22, 0, 1, 3, 1, surface(rng, (200, 230, 245), 6))
    paint_box(img, 18, 4, 12, 18, 10, spotted)
    paint_box(img, 52, 0, 4, 6, 1, surface(rng, (150, 120, 170), 6))
    paint_box(img, 0, 16, 4, 12, 4, lambda f, x, y, fw, fh: jitter(rng, (25, 20, 40), 6) if y >= fh - 2 else spotted(f, x, y, fw, fh))
    out(e + "void_bison.png", img)

    # Ave de Ceniza (modelo de gallina, 64x32)
    rng = random.Random(600)
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    ash = (120, 112, 112)
    ember = (240, 120, 40, 255)
    speckled = lambda f, x, y, fw, fh: ember if rng.random() < 0.06 else jitter(rng, ash, 14)
    paint_box(img, 0, 0, 4, 6, 3, with_eyes(rng, ash, (20, 20, 20, 255), 2, (0, 3)))
    paint_box(img, 14, 0, 4, 2, 2, surface(rng, (60, 50, 50), 6))
    paint_box(img, 14, 4, 2, 2, 2, lambda f, x, y, fw, fh: ember)
    paint_box(img, 0, 9, 6, 8, 6, speckled)
    paint_box(img, 26, 0, 3, 5, 3, surface(rng, (50, 40, 40), 6))
    paint_box(img, 24, 13, 1, 4, 6, lambda f, x, y, fw, fh: jitter(rng, mix(ash, (240, 120, 40), y / fh), 10))
    out(e + "ash_fowl.png", img)

    # Liebre de Cristal (modelo de conejo, 64x32)
    rng = random.Random(700)
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    pale = (200, 235, 245)
    sparkle = lambda f, x, y, fw, fh: (120, 220, 255, 255) if rng.random() < 0.08 else jitter(rng, pale, 10)
    paint_box(img, 0, 0, 6, 5, 10, sparkle)
    paint_box(img, 32, 0, 5, 4, 5, with_eyes(rng, pale, (90, 40, 160, 255), 1, (0, 4)))
    ear = lambda f, x, y, fw, fh: jitter(rng, (110, 210, 245), 8) if f in ("front", "back") else jitter(rng, pale, 8)
    paint_box(img, 52, 0, 2, 5, 1, ear)
    paint_box(img, 58, 0, 2, 5, 1, ear)
    paint_box(img, 52, 6, 3, 3, 2, surface(rng, (240, 250, 255), 6))
    paint_box(img, 32, 9, 1, 1, 1, lambda f, x, y, fw, fh: (170, 120, 255, 255))
    for (u, v, w, h, d) in [(30, 15, 2, 4, 5), (16, 15, 2, 4, 5), (26, 24, 2, 1, 7), (8, 24, 2, 1, 7), (8, 15, 2, 7, 2), (0, 15, 2, 7, 2)]:
        paint_box(img, u, v, w, h, d, sparkle)
    out(e + "crystal_hare.png", img)


def gen_armor():
    rng = random.Random(800)
    metal = (58, 30, 96)
    glow = (110, 230, 250, 255)

    def plate(f, x, y, fw, fh):
        if x == 0 or x == fw - 1 or y == 0 or y == fh - 1:
            return glow if (x + y) % 3 == 0 else shade(jitter(rng, metal, 6), 0.7)
        return jitter(rng, metal, 10)

    def helmet(f, x, y, fw, fh):
        if f == "front" and y == 4 and 1 <= x <= 6:
            return (20, 10, 30, 255)
        return plate(f, x, y, fw, fh)

    layer1 = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    paint_box(layer1, 0, 0, 8, 8, 8, helmet)
    paint_box(layer1, 16, 16, 8, 12, 4, plate)
    paint_box(layer1, 40, 16, 4, 12, 4, plate)
    paint_box(layer1, 0, 16, 4, 12, 4, plate)
    out("models/armor/void_layer_1.png", layer1)

    layer2 = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    paint_box(layer2, 16, 16, 8, 12, 4, plate)
    paint_box(layer2, 0, 16, 4, 12, 4, plate)
    out("models/armor/void_layer_2.png", layer2)


def portal_tex(c1, c2):
    """Textura animada (32 fotogramas) para los bloques de portal."""
    frames = 32
    img = Image.new("RGBA", (16, 16 * frames))
    for f in range(frames):
        t = f / frames * 2 * math.pi
        for y in range(16):
            for x in range(16):
                dx, dy = x - 7.5, y - 7.5
                v = 0.5 + 0.5 * math.sin(math.atan2(dy, dx) * 3 + math.hypot(dx, dy) * 0.9 - t * 2)
                w = 0.5 + 0.5 * math.sin(x * 0.8 + t) * math.cos(y * 0.7 - t)
                k = 0.55 * v + 0.45 * w
                c = mix(c1, c2, k)
                img.putpixel((x, f * 16 + y), c[:3] + (int(170 + 60 * k),))
    return img


def gen_portals():
    out("block/dragon_portal.png", portal_tex((60, 10, 110), (180, 50, 255)))
    out("block/void_portal.png", portal_tex((10, 60, 80), (90, 240, 230)))


if __name__ == "__main__":
    gen_portals()
    gen_blocks()
    gen_items()
    gen_entities()
    gen_armor()
    print("Texturas generadas en", os.path.normpath(ROOT))
