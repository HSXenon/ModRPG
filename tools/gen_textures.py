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

INGOT = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "......OOOOOO....",
    ".....OAAALLDO...",
    "....OALLLLLDO...",
    "...OALLLLLDDO...",
    "...ODDDDDDDO....",
    "...OOOOOOOO.....",
    "................",
    "................",
    "................",
    "................",
    "................",
]


def hammer_sprite(pal):
    """Mazo en diagonal: mango de abajo-izquierda al centro y cabeza perpendicular arriba a la derecha."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    handle = pal.get("H", (110, 80, 45, 255))
    for y in range(16):
        for x in range(16):
            # distancia a la recta x + y = 16 (diagonal del mango), entre (1, 15) y (9, 7)
            if abs(x + y - 15) <= 1 and 1 <= x <= 9:
                c = shade(handle, 0.7 if x + y == 16 else 1.0)
                img.putpixel((x, y), shade(c, 0.85) if x % 3 == 0 else c)
    cx, cy = 9.6, 5.6
    head = {}
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            u, v = (dx + dy) / math.sqrt(2), (dx - dy) / math.sqrt(2)
            if abs(u) <= 5.4 and abs(v) <= 3.3:
                head[(x, y)] = (u, v)
    for (x, y), (u, v) in head.items():
        edge = any((x + ox, y + oy) not in head for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if edge:
            c = pal["O"]
        elif abs(u) < 0.8 and "P" in pal:
            c = pal["P"]
        elif v > 1.0:
            c = pal["A"]
        elif v < -1.0:
            c = pal["D"]
        else:
            c = pal["L"]
        img.putpixel((x, y), c)
    return img


HAMMER_PALETTES = {
    "wooden": {"O": (60, 40, 20, 255), "L": (150, 110, 60, 255), "A": (190, 150, 90, 255), "D": (105, 75, 40, 255)},
    "stone": {"O": (45, 45, 45, 255), "L": (125, 125, 125, 255), "A": (165, 165, 165, 255), "D": (90, 90, 90, 255)},
    "iron": {"O": (70, 70, 70, 255), "L": (210, 210, 210, 255), "A": (250, 250, 250, 255), "D": (160, 160, 160, 255)},
    "golden": {"O": (120, 70, 10, 255), "L": (250, 210, 60, 255), "A": (255, 250, 160, 255), "D": (210, 150, 20, 255)},
    "diamond": {"O": (15, 60, 60, 255), "L": (75, 215, 200, 255), "A": (180, 255, 245, 255), "D": (40, 160, 150, 255)},
    "netherite": {"O": (25, 20, 25, 255), "L": (75, 65, 75, 255), "A": (115, 100, 110, 255), "D": (50, 42, 50, 255),
                  "H": (60, 45, 40, 255)},
}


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
    warden = {"O": (4, 22, 28, 255), "L": (16, 72, 80, 255), "A": (60, 230, 220, 255), "D": (8, 44, 52, 255),
              "H": (20, 30, 36, 255), "G": (40, 200, 190, 255), "P": (60, 230, 220, 255)}
    out(i + "warden_ingot.png", item_from_art(INGOT, warden))
    out(i + "warden_sword.png", item_from_art(SWORD, warden))
    out(i + "warden_helmet.png", item_from_art(shift(HELMET, 2), warden))
    out(i + "warden_chestplate.png", item_from_art(shift(CHESTPLATE, 3), warden))
    out(i + "warden_leggings.png", item_from_art(shift(LEGGINGS, 3), warden))
    out(i + "warden_boots.png", item_from_art(shift(BOOTS, 2), warden))
    for name, pal in HAMMER_PALETTES.items():
        out(i + name + "_hammer.png", hammer_sprite(pal))
    out(i + "void_hammer.png", hammer_sprite(void))
    out(i + "wither_hammer.png", hammer_sprite(wither))
    out(i + "dragon_hammer.png", hammer_sprite(dict(dragon, P=dragon["G"])))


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


def illager_tex(seed, skin, eye, hood, robe, trim, rune, sleeve, legs):
    """Textura de illager (64x64): capucha, túnica con borde y runas, mangas y piernas."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    paint_box(img, 0, 0, 8, 10, 8, with_eyes(rng, skin, eye, 5, (1, 2, 5, 6),
              extra=lambda x, y, fw, fh: hood if y <= 2 else None))
    paint_box(img, 24, 0, 2, 4, 2, surface(rng, shade(skin, 0.9), 6))

    def robe_fn(f, x, y, fw, fh):
        if x in (0, fw - 1):
            return trim
        if f == "front" and x == fw // 2 and y % 3 == 0:
            return rune
        return jitter(rng, shade(robe, 1.0 - y / (fh * 3)), 8)
    paint_box(img, 16, 20, 8, 12, 6, robe_fn)
    paint_box(img, 0, 38, 8, 20, 6, robe_fn)
    sleeve_fn = surface(rng, sleeve, 8)
    paint_box(img, 44, 22, 4, 8, 4, sleeve_fn)
    paint_box(img, 40, 38, 8, 4, 4, sleeve_fn)
    paint_box(img, 0, 22, 4, 12, 4, surface(rng, legs, 6))
    paint_box(img, 40, 46, 4, 12, 4, lambda f, x, y, fw, fh: jitter(rng, skin, 6) if y >= fh - 3 else sleeve_fn(f, x, y, fw, fh))
    return img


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
    out(e + "void_sorcerer.png", illager_tex(200, skin=(150, 130, 175), eye=(90, 255, 230, 255), hood=(60, 30, 80, 255),
                                             robe=(62, 20, 92), trim=(225, 180, 80, 255), rune=(120, 240, 255, 255),
                                             sleeve=(70, 26, 102), legs=(30, 14, 44)))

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

    gen_titan()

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


def glow_layer(img, colors):
    """Copia solo los píxeles de los colores dados (capa emisiva para GlowFeature)."""
    glow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    keys = {c[:3] for c in colors}
    for y in range(img.size[1]):
        for x in range(img.size[0]):
            px = img.getpixel((x, y))
            if px[3] and px[:3] in keys:
                glow.putpixel((x, y), px)
    return glow


def plated(rng, base, tile_w, tile_h, seam=0.55, light=1.25, amount=6, vein=None, vein_chance=0.0, vein_seed=0.0):
    """Placas tipo ladrillo con bisel (borde superior claro, inferior oscuro); las juntas pueden brillar (vein)."""
    def fn(f, x, y, fw, fh):
        row = y // tile_h
        ox = (tile_w // 2) * (row % 2)
        lx, ly = (x + ox) % tile_w, y % tile_h
        if lx == 0 or ly == 0:
            if vein and (math.sin((x + ox) * 0.7 + row * 2.1 + vein_seed) + math.sin(y * 0.45 + vein_seed)) > 2 - vein_chance * 4:
                return vein
            return shade(jitter(rng, base, amount), seam)
        c = jitter(rng, base, amount)
        if ly == 1 or lx == 1:
            c = shade(c, light)
        elif ly == tile_h - 1 or lx == tile_w - 1:
            c = shade(c, 0.8)
        if f == "bottom":
            c = shade(c, 0.75)
        return c
    return fn


# ---------------------------------------------------------------- Titán del Vacío (devastador, 128x128)
TITAN_GLOW = [(255, 70, 220, 255), (120, 240, 255, 255), (255, 200, 250, 255)]


def gen_titan():
    rng = random.Random(400)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    stone = (40, 32, 56)
    vein = TITAN_GLOW[0]
    eye, pupil = TITAN_GLOW[2], TITAN_GLOW[0]
    armor = plated(rng, stone, 6, 5, vein=vein, vein_chance=0.25, vein_seed=1.0)
    belly = plated(rng, shade(stone, 0.75), 4, 3, amount=4)
    bone = (225, 215, 235)

    def head(f, x, y, fw, fh):
        if f == "front":
            if y in (6, 7) and (2 <= x <= 4 or fw - 5 <= x <= fw - 3):   # ojos
                return pupil if x in (3, fw - 4) and y == 7 else eye
            if y == 5 and (1 <= x <= 5 or fw - 6 <= x <= fw - 2):       # ceja
                return shade(jitter(rng, stone, 4), 1.5)
            if 7 <= x <= 8 and 2 <= y <= 12:                             # grieta central brillante
                return vein if y % 3 else shade(stone, 0.5)
        if f == "top" and 6 <= x <= 9:                                    # cresta de cristal
            return jitter(rng, mix((110, 220, 245), (170, 110, 255), y / fh), 10)
        return armor(f, x, y, fw, fh)
    paint_box(img, 0, 0, 16, 20, 16, head)
    paint_box(img, 0, 0, 4, 8, 4, lambda f, x, y, fw, fh: shade(jitter(rng, stone, 6), 1.2 if y < 2 else 0.9))  # hocico
    paint_box(img, 0, 36, 16, 3, 16, lambda f, x, y, fw, fh: (
        jitter(rng, bone, 8) if f == "front" and (x % 3 != 1 or y == 0) else
        (30, 10, 30, 255) if f == "top" else shade(jitter(rng, stone, 6), 0.8)))
    paint_box(img, 68, 73, 10, 10, 18, armor)                                # cuello

    def horn(f, x, y, fw, fh):
        t = y / fh
        c = mix((60, 40, 110), (120, 240, 255), t)
        if y >= fh - 2:
            return TITAN_GLOW[1]
        return shade(jitter(rng, c, 6), 1.2 if x == 0 else 1.0)
    paint_box(img, 74, 55, 2, 14, 4, horn)

    def body(f, x, y, fw, fh):
        if f == "top" and fw // 2 - 1 <= x <= fw // 2 and y % 4 < 2:        # púas de cristal en el lomo
            return TITAN_GLOW[1]
        return armor(f, x, y, fw, fh)
    paint_box(img, 0, 55, 14, 16, 20, body)
    paint_box(img, 0, 91, 12, 13, 18, belly)

    def leg(f, x, y, fw, fh):
        if y >= fh - 4:                                                         # pezuña
            if y == fh - 1 and f == "front" and x % 3 == 1:
                return jitter(rng, bone, 6)
            return shade(jitter(rng, stone, 5), 0.55)
        if y % 9 == 0:                                                          # anillos
            return shade(jitter(rng, stone, 4), 1.45)
        return armor(f, x, y, fw, fh)
    paint_box(img, 96, 0, 8, 37, 8, leg)
    paint_box(img, 64, 0, 8, 37, 8, leg)
    out("entity/void_titan.png", img)
    out("entity/void_titan_glow.png", glow_layer(img, TITAN_GLOW))


# ---------------------------------------------------------------- armadura del vacío
def gen_armor(name="void", seed=800, metal=(66, 36, 110), trim=(196, 172, 236), gem=(110, 235, 255, 255), slit=(14, 6, 24, 255)):
    rng = random.Random(seed)

    def metal_at(f, x, y, fw, fh, base=metal):
        c = jitter(rng, shade(base, 1.15 - 0.35 * y / max(fh, 1)), 5)       # degradado de arriba abajo
        if x == 0 or y == 0:
            c = shade(c, 1.3)                                                  # bisel claro
        elif x == fw - 1 or y == fh - 1:
            c = shade(c, 0.65)                                                 # bisel oscuro
        return shade(c, 0.8) if f == "bottom" else c

    def helmet(f, x, y, fw, fh):
        if f == "front":
            if y == 1:
                return jitter(rng, trim, 6)
            if y == 3 and x not in (3, 4):
                return gem if x in (2, 5) else slit                           # visor en T con brillo
            if x in (3, 4) and 3 <= y <= 6:
                return shade(jitter(rng, trim, 6), 0.85)                      # nasal
        if f == "top" and x in (3, 4):
            return jitter(rng, trim, 6)                                        # cresta
        if f in ("left", "right") and y == fh - 2:
            return jitter(rng, trim, 6)
        return metal_at(f, x, y, fw, fh)

    def chest(f, x, y, fw, fh):
        if y == 0:
            return jitter(rng, trim, 6)                                        # cuello
        if f == "front":
            if 3 <= x <= 4 and 3 <= y <= 4:
                return gem                                                     # gema
            if (x, y) in ((2, 3), (5, 3), (2, 4), (5, 4), (3, 2), (4, 2), (3, 5), (4, 5)):
                return jitter(rng, trim, 6)                                    # engaste
            if y in (7, 9, 11):
                return shade(metal_at(f, x, y, fw, fh), 0.6)                   # placas del abdomen
        if f == "back" and x in (3, 4) and y < 10:
            return shade(metal_at(f, x, y, fw, fh), 0.75)                      # columna
        return metal_at(f, x, y, fw, fh)

    def arm(f, x, y, fw, fh):
        if y == 4 or y == fh - 4:
            return jitter(rng, trim, 6)                                        # borde de hombrera y guantelete
        if y < 4:
            return metal_at(f, x, y, fw, 4, shade(metal, 1.2))                # hombrera
        if y > fh - 4:
            return metal_at(f, x, y - (fh - 3), fw, 3, shade(metal, 0.85))    # guantelete
        return metal_at(f, x, y, fw, fh)

    def boots(f, x, y, fw, fh):
        if y < 7:
            return None
        if y == 7:
            return jitter(rng, trim, 6)
        if y == fh - 1:
            return shade(jitter(rng, metal, 4), 0.45)                          # suela
        return metal_at(f, x, y - 7, fw, fh - 7, shade(metal, 0.95))

    def belt(f, x, y, fw, fh):
        if y < 8:
            return None
        if y == 8:
            return gem if f == "front" and x in (3, 4) else jitter(rng, trim, 6)
        return metal_at(f, x, y - 8, fw, fh - 8)

    def legs(f, x, y, fw, fh):
        if y > 9:
            return None
        if y in (4, 5):
            return gem if f == "front" and y == 4 and x in (1, 2) else shade(jitter(rng, trim, 6), 0.9 if y == 5 else 1.0)
        return metal_at(f, x, y, fw, 10)

    layer1 = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    paint_box(layer1, 0, 0, 8, 8, 8, helmet)
    paint_box(layer1, 16, 16, 8, 12, 4, chest)
    paint_box(layer1, 40, 16, 4, 12, 4, arm)
    paint_box(layer1, 0, 16, 4, 12, 4, boots)
    out(f"models/armor/{name}_layer_1.png", layer1)

    layer2 = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    paint_box(layer2, 16, 16, 8, 12, 4, belt)
    paint_box(layer2, 0, 16, 4, 12, 4, legs)
    out(f"models/armor/{name}_layer_2.png", layer2)


# ---------------------------------------------------------------- Vigía del Vacío (zombi, 64x64)
WATCHER_GLOW = [(110, 230, 250, 255), (255, 80, 200, 255)]


def gen_watcher():
    """Armadura vacía con el aspecto original de la armadura del vacío y un ojo en el centro de la cara."""
    rng = random.Random(850)
    metal = (58, 30, 96)
    dots = WATCHER_GLOW[0]

    def plate(f, x, y, fw, fh):
        if x == 0 or x == fw - 1 or y == 0 or y == fh - 1:
            return dots if (x + y) % 3 == 0 else shade(jitter(rng, metal, 6), 0.7)
        return jitter(rng, metal, 10)

    eye = ["..WWWW..",
           ".WIIIIW.",
           ".WIPPIW.",
           "..WWWW.."]

    def head(f, x, y, fw, fh):
        if f == "front" and 2 <= y <= 5:
            ch = eye[y - 2][x]
            if ch != ".":
                return {"W": (235, 230, 245, 255), "I": WATCHER_GLOW[1], "P": (10, 4, 14, 255)}[ch]
        return plate(f, x, y, fw, fh)

    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    paint_box(img, 0, 0, 8, 8, 8, head)
    for u, v, w, h, d in [(16, 16, 8, 12, 4), (40, 16, 4, 12, 4), (0, 16, 4, 12, 4), (32, 48, 4, 12, 4), (16, 48, 4, 12, 4)]:
        paint_box(img, u, v, w, h, d, plate)
    out("entity/void_watcher.png", img)
    out("entity/void_watcher_glow.png", glow_layer(img, WATCHER_GLOW))


# ---------------------------------------------------------------- Dragón Abisal (modelo propio, 128x64)
# Cajas (u, v, w, h, d): deben coincidir con AbyssalDragonModel.java.
DRAGON_GLOW = [(255, 90, 230, 255), (150, 245, 255, 255)]


def gen_abyssal_dragon():
    rng = random.Random(900)
    img = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    scale_a, scale_b = (30, 18, 58), (44, 26, 82)
    belly = (120, 96, 150)
    bone = (215, 200, 230)
    eye = DRAGON_GLOW[0]
    scaly = scales(rng, scale_a, scale_b)

    def body(f, x, y, fw, fh):
        if f == "bottom":
            return shade(jitter(rng, belly, 6), 0.85 if y % 3 == 0 else 1.0)   # vientre con placas
        if f == "top" and fw // 2 - 1 <= x <= fw // 2:
            return shade(jitter(rng, scale_b, 6), 1.5)                           # línea del lomo
        return scaly(f, x, y, fw, fh)

    def head(f, x, y, fw, fh):
        if f == "front" and y == 1 and x in (0, 1, fw - 2, fw - 1):
            return eye
        if f == "front" and y == 0:
            return shade(jitter(rng, scale_b, 5), 1.4)                          # ceja
        return scaly(f, x, y, fw, fh)

    def snout(f, x, y, fw, fh):
        if f == "front":
            if y == 0 and x in (1, 3):
                return (8, 2, 12, 255)                                           # orificios
            if y == fh - 1:
                return jitter(rng, bone, 6) if x % 2 == 0 else (60, 10, 40, 255)  # dientes
        return scaly(f, x, y, fw, fh)

    def jaw(f, x, y, fw, fh):
        if f == "front" and y == 0:
            return jitter(rng, bone, 6) if x % 2 == 1 else (60, 10, 40, 255)
        if f == "top":
            return (90, 20, 60, 255)                                             # boca
        return scaly(f, x, y, fw, fh)

    hornish = lambda f, x, y, fw, fh: jitter(rng, mix(bone, (120, 90, 170), y / max(fh, 1)), 6)
    clawed = lambda f, x, y, fw, fh: jitter(rng, bone, 6) if y == fh - 1 else scaly(f, x, y, fw, fh)

    def spade(f, x, y, fw, fh):
        if x in (0, fw - 1) or y == fh - 1:
            return DRAGON_GLOW[0]
        return jitter(rng, (90, 30, 120), 8)

    def wing_bone(f, x, y, fw, fh):
        return shade(jitter(rng, scale_b, 6), 1.3 if x % 5 == 0 else 1.0)

    def membrane(f, x, y, fw, fh):
        # x = 0 es la punta del ala; nervaduras cada 5 píxeles; borde de salida irregular.
        rib = (x % 5 == 2)
        if y == fh - 1 and not rib and x % 5 in (0, 4):
            return None
        if rib:
            return shade(jitter(rng, scale_b, 5), 1.2)
        c = mix((150, 40, 170), (40, 16, 70), x / fw * 0.8 + y / fh * 0.2)
        return jitter(rng, c, 6)

    boxes = [  # (u, v, w, h, d, painter)
        (0, 0, 10, 8, 16, body), (52, 0, 5, 5, 8, scaly), (78, 0, 7, 6, 7, head),
        (106, 0, 5, 3, 5, snout), (106, 8, 5, 2, 5, jaw), (52, 13, 1, 1, 6, hornish),
        (66, 13, 3, 7, 3, clawed), (0, 24, 6, 5, 10, body), (32, 24, 4, 4, 10, body),
        (60, 24, 2, 3, 10, body), (84, 24, 6, 1, 4, spade), (104, 24, 1, 2, 2, hornish),
        (0, 40, 16, 2, 2, wing_bone), (0, 44, 16, 0, 12, membrane),
        (56, 40, 14, 1, 1, wing_bone), (56, 44, 14, 0, 10, membrane),
    ]
    for u, v, w, h, d, painter in boxes:
        paint_box(img, u, v, w, h, d, painter)
    out("entity/abyssal_dragon.png", img)
    out("entity/abyssal_dragon_glow.png", glow_layer(img, DRAGON_GLOW))


# ---------------------------------------------------------------- ballesteros de las Tierras del Vacío
def gen_crossbowmen():
    out("entity/void_crossbowman.png", illager_tex(950, skin=(120, 110, 140), eye=(200, 120, 255, 255), hood=(30, 16, 50, 255),
                                                   robe=(40, 24, 70), trim=(150, 92, 232, 255), rune=(200, 120, 255, 255),
                                                   sleeve=(48, 28, 80), legs=(22, 14, 34)))
    out("entity/crystal_stalker.png", illager_tex(960, skin=(200, 225, 235), eye=(30, 140, 160, 255), hood=(90, 200, 230, 255),
                                                  robe=(60, 120, 140), trim=(190, 245, 255, 255), rune=(40, 230, 120, 255),
                                                  sleeve=(70, 140, 160), legs=(30, 60, 70)))


# ---------------------------------------------------------------- enemigos de las minas abandonadas
def gen_mine_mobs():
    # Minero Perdido (zombi, 64x64): casco amarillo con lámpara, cara sucia, peto vaquero, botas
    rng = random.Random(1000)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    skin, helmet, denim, shirt, boot = (120, 140, 110), (230, 190, 40), (60, 80, 120), (150, 70, 50), (70, 45, 25)

    def head(f, x, y, fw, fh):
        if y <= 2:
            if f == "front" and y == 1 and x in (3, 4):
                return (255, 250, 200, 255)                                       # lámpara
            return shade(jitter(rng, helmet, 8), 0.8 if y == 2 else 1.0)
        if f == "front" and y == 4 and x in (1, 2, 5, 6):
            return (20, 20, 20, 255) if x in (2, 5) else (230, 230, 230, 255)
        if f == "front" and y >= 6:
            return jitter(rng, (90, 80, 70), 10)                                  # barba sucia
        return jitter(rng, skin, 10) if rng.random() > 0.1 else (60, 55, 50, 255)

    def body(f, x, y, fw, fh):
        if y < 4 and (f != "front" or x in (0, 1, fw - 2, fw - 1)):
            return jitter(rng, shirt, 8)
        return jitter(rng, denim, 8) if not (f == "front" and y == 4 and x in (2, 5)) else (200, 180, 90, 255)

    arm = lambda f, x, y, fw, fh: jitter(rng, skin, 8) if y >= 8 else jitter(rng, shirt, 8)
    leg = lambda f, x, y, fw, fh: jitter(rng, boot, 6) if y >= 9 else jitter(rng, denim, 8)
    paint_box(img, 0, 0, 8, 8, 8, head)
    paint_box(img, 16, 16, 8, 12, 4, body)
    for u, v in ((40, 16), (32, 48)):
        paint_box(img, u, v, 4, 12, 4, arm)
    for u, v in ((0, 16), (16, 48)):
        paint_box(img, u, v, 4, 12, 4, leg)
    out("entity/lost_miner.png", img)

    # Tejedora de las Minas (araña, 64x32): gris ceniza con franjas blancas
    rng = random.Random(1100)
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    ash, stripe = (70, 70, 74), (225, 225, 230)
    striped = lambda f, x, y, fw, fh: jitter(rng, stripe, 6) if (y + x // 3) % 4 == 0 and f != "bottom" else jitter(rng, ash, 10)
    paint_box(img, 32, 4, 8, 8, 8, with_eyes(rng, ash, (255, 60, 60, 255), 3, (1, 2, 5, 6)))
    paint_box(img, 0, 0, 6, 6, 6, surface(rng, shade(ash, 0.9), 8))
    paint_box(img, 0, 12, 10, 8, 12, striped)
    paint_box(img, 18, 0, 16, 2, 2, lambda f, x, y, fw, fh: jitter(rng, stripe if x % 5 == 0 else ash, 8))
    out("entity/mine_weaver.png", img)

    # Ánima del Pozo (vex, 32x32): espectro translúcido gris azulado con ojos vacíos
    rng = random.Random(1200)
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    ghost = (170, 200, 215)
    trans = lambda c, a: c[:3] + (a,)

    def head(f, x, y, fw, fh):
        if f == "front" and y == 2 and x in (1, 3):
            return (10, 10, 20, 255)
        if f == "front" and y == 4 and 1 <= x <= 3:
            return (30, 40, 50, 230)
        return trans(jitter(rng, ghost, 10), 200)
    paint_box(img, 0, 0, 5, 5, 5, head)
    body = lambda f, x, y, fw, fh: trans(jitter(rng, shade(ghost, 1.0 - y / 14), 10), 170 - y * 12)
    paint_box(img, 0, 10, 3, 4, 2, body)
    paint_box(img, 0, 16, 3, 5, 2, body)
    paint_box(img, 23, 0, 2, 4, 2, body)
    paint_box(img, 23, 6, 2, 4, 2, body)
    paint_box(img, 16, 14, 0, 5, 8, lambda f, x, y, fw, fh: trans(jitter(rng, (120, 160, 180), 12), 110))
    for y in range(5):           # alas: plano de grosor 0, pintar sus caras laterales a mano
        for x in range(16):
            img.putpixel((16 + x, 22 + y), trans(jitter(rng, (120, 160, 180), 12), 110 if (x + y) % 4 else 160))
    out("entity/shaft_wraith.png", img)

    # Limo de Mineral (slime, 64x32): núcleo de piedra con vetas, capa exterior translúcida
    rng = random.Random(1300)
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    ores = [(30, 30, 30), (225, 140, 100), (216, 175, 147), (250, 220, 60)]
    core = lambda f, x, y, fw, fh: jitter(rng, ores[rng.randrange(4)], 8) if rng.random() < 0.22 else jitter(rng, (120, 120, 120), 12)
    paint_box(img, 0, 16, 6, 6, 6, core)
    paint_box(img, 0, 0, 8, 8, 8, lambda f, x, y, fw, fh: jitter(rng, (150, 150, 150), 10)[:3] + (110,))
    paint_box(img, 32, 0, 2, 2, 2, lambda f, x, y, fw, fh: (20, 20, 20, 255))
    paint_box(img, 32, 4, 2, 2, 2, lambda f, x, y, fw, fh: (20, 20, 20, 255))
    paint_box(img, 32, 8, 1, 1, 1, lambda f, x, y, fw, fh: (60, 40, 30, 255))
    out("entity/ore_slime.png", img)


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
    gen_armor("warden", 870, metal=(14, 52, 60), trim=(60, 200, 190), gem=(90, 255, 240, 255), slit=(2, 10, 14, 255))
    gen_watcher()
    gen_crossbowmen()
    gen_mine_mobs()
    gen_abyssal_dragon()
    print("Texturas generadas en", os.path.normpath(ROOT))
