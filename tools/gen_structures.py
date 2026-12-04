#!/usr/bin/env python3
"""
Genera las estructuras de las Tierras del Vacío (plantillas .nbt + JSON de worldgen).

  - Ruinas del Vacío: templo en ruinas, 1 cofre y un generador de Vigías.
  - Atalaya del Vacío: torre de 3 pisos con escaleras de mano, 2 cofres y un generador de Ballesteros.

Dentro de ambas los monstruos aparecen más (spawn_overrides). Los cofres usan
data/mimod/loot_table/chests/*.json (armadura: cuanto más rara, menos probable).

Uso (desde la raíz del proyecto): python3 tools/gen_structures.py
"""
import gzip
import json
import os
import random
import struct

DATA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "mimod")
DATA_VERSION = 3955  # Minecraft 1.21.1


# ------------------------------------------------------------------------------------------- NBT mínimo
class Tag:
    def __init__(self, tid, value):
        self.tid, self.value = tid, value


def Byte(v): return Tag(1, v)
def Short(v): return Tag(2, v)
def Int(v): return Tag(3, v)
def String(v): return Tag(8, v)
def List(tid, items): return Tag(9, (tid, items))
def Compound(d): return Tag(10, d)


def _payload(tag):
    t, v = tag.tid, tag.value
    if t == 1: return struct.pack(">b", v)
    if t == 2: return struct.pack(">h", v)
    if t == 3: return struct.pack(">i", v)
    if t == 8:
        b = v.encode("utf-8")
        return struct.pack(">H", len(b)) + b
    if t == 9:
        tid, items = v
        return struct.pack(">bi", tid if items else 0, len(items)) + b"".join(_payload(i) for i in items)
    if t == 10:
        out = b""
        for name, child in v.items():
            n = name.encode("utf-8")
            out += struct.pack(">bH", child.tid, len(n)) + n + _payload(child)
        return out + b"\x00"
    raise ValueError(t)


def write_nbt(path, root):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with gzip.open(path, "wb") as f:
        f.write(struct.pack(">bH", 10, 0) + _payload(root))


def nbt(value):
    """Convierte dict/str/int de Python a etiquetas (int → Int, salvo que ya sea Tag)."""
    if isinstance(value, Tag): return value
    if isinstance(value, dict): return Compound({k: nbt(v) for k, v in value.items()})
    if isinstance(value, str): return String(value)
    if isinstance(value, int): return Int(value)
    raise TypeError(value)


# ------------------------------------------------------------------------------------------- plantilla
class Template:
    def __init__(self, size):
        self.size = size
        self.blocks = {}

    def set(self, pos, name, props=None, be=None):
        if all(0 <= pos[i] < self.size[i] for i in range(3)):
            self.blocks[pos] = (name, tuple(sorted((props or {}).items())), be)

    def fill(self, a, b, name, props=None):
        for x in range(min(a[0], b[0]), max(a[0], b[0]) + 1):
            for y in range(min(a[1], b[1]), max(a[1], b[1]) + 1):
                for z in range(min(a[2], b[2]), max(a[2], b[2]) + 1):
                    self.set((x, y, z), name, props)

    def save(self, name):
        palette, blocks = [], []
        index = {}
        for pos, (block, props, be) in sorted(self.blocks.items()):
            key = (block, props)
            if key not in index:
                index[key] = len(palette)
                entry = {"Name": String(block)}
                if props:
                    entry["Properties"] = Compound({k: String(v) for k, v in props})
                palette.append(Compound(entry))
            b = {"pos": List(3, [Int(c) for c in pos]), "state": Int(index[key])}
            if be:
                b["nbt"] = nbt(be)
            blocks.append(Compound(b))
        root = Compound({
            "DataVersion": Int(DATA_VERSION),
            "size": List(3, [Int(c) for c in self.size]),
            "palette": List(10, palette),
            "blocks": List(10, blocks),
            "entities": List(10, []),
        })
        write_nbt(os.path.join(DATA, "structure", name + ".nbt"), root)


def chest(loot, facing="north"):
    return ("minecraft:chest", {"facing": facing, "type": "single", "waterlogged": "false"},
            {"id": "minecraft:chest", "LootTable": loot})


def spawner(entity):
    return ("minecraft:spawner", None, {
        "id": "minecraft:mob_spawner", "SpawnData": {"entity": {"id": entity}},
        "Delay": Short(20), "MinSpawnDelay": Short(200), "MaxSpawnDelay": Short(500), "SpawnCount": Short(3),
        "MaxNearbyEntities": Short(6), "RequiredPlayerRange": Short(16), "SpawnRange": Short(4)})


BRICKS, STONE, PLANKS, LOG = "mimod:void_stone_bricks", "mimod:void_stone", "mimod:void_planks", "mimod:void_log"
FRAME = "mimod:draconic_obsidian"


# ------------------------------------------------------------------------------------------- ruinas
def void_ruins():
    rng = random.Random(1)
    t = Template((13, 7, 13))
    for x in range(13):
        for z in range(13):
            if rng.random() < 0.92:
                t.set((x, 0, z), BRICKS if rng.random() < 0.7 else STONE)
    # muros rotos: más altos en las esquinas
    for i in range(13):
        for x, z in ((i, 0), (i, 12), (0, i), (12, i)):
            corner = min(i, 12 - i)
            height = max(0, 4 - corner // 2 - rng.randint(0, 2))
            for y in range(1, height + 1):
                if rng.random() < 0.85:
                    t.set((x, y, z), BRICKS if rng.random() < 0.8 else STONE)
    # pilares interiores
    for x, z in ((3, 3), (9, 3), (3, 9), (9, 9)):
        for y in range(1, rng.randint(3, 6) + 1):
            t.set((x, y, z), LOG, {"axis": "y"})
    # altar con el cofre y el generador de vigías
    t.fill((5, 1, 5), (7, 1, 7), BRICKS)
    for corner in ((5, 2, 5), (7, 2, 5), (5, 2, 7), (7, 2, 7)):
        t.set(corner, FRAME)
    name, props, be = chest("mimod:chests/void_ruins", "south")
    t.set((6, 2, 6), name, props, be)
    name, props, be = spawner("mimod:void_watcher")
    t.set((6, 1, 10), name, props, be)
    t.save("void_ruins")


# ------------------------------------------------------------------------------------------- atalaya
def void_watchtower():
    rng = random.Random(2)
    t = Template((9, 19, 9))
    t.fill((0, 0, 0), (8, 0, 8), BRICKS)
    for y in range(1, 16):
        for i in range(1, 8):
            for x, z in ((i, 1), (i, 7), (1, i), (7, i)):
                window = y % 5 in (2, 3) and i == 4 and (x, z) != (4, 1)
                door = (x, z) == (4, 1) and y in (1, 2)
                if not window and not door:
                    t.set((x, y, z), LOG if i in (1, 7) else (BRICKS if rng.random() < 0.85 else STONE),
                          {"axis": "y"} if i in (1, 7) else None)
        t.fill((2, y, 2), (6, y, 6), "minecraft:air")
    for y in (5, 10, 15):
        t.fill((2, y, 2), (6, y, 6), PLANKS)
        t.set((2, y, 6), "minecraft:air")                      # hueco de la escalera
    for y in range(1, 16):
        t.set((2, y, 6), "minecraft:ladder", {"facing": "north", "waterlogged": "false"})
    # almenas
    for i in range(1, 8):
        for x, z in ((i, 1), (i, 7), (1, i), (7, i)):
            if (x + z) % 2 == 0:
                t.set((x, 16, z), BRICKS)
    name, props, be = chest("mimod:chests/void_watchtower", "south")
    t.set((5, 6, 3), name, props, be)
    t.set((4, 16, 4), name, props, be)
    name, props, be = spawner("mimod:void_crossbowman")
    t.set((4, 11, 4), name, props, be)
    t.save("void_watchtower")


# ------------------------------------------------------------------------------------------- worldgen
def write_json(rel, obj):
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def register(name, adaptation, spacing, separation, salt, spawns):
    write_json(f"worldgen/template_pool/{name}/start.json", {
        "fallback": "minecraft:empty",
        "elements": [{"weight": 1, "element": {"element_type": "minecraft:single_pool_element", "location": f"mimod:{name}",
                                               "projection": "rigid", "processors": "minecraft:empty"}}]})
    write_json(f"worldgen/structure/{name}.json", {
        "type": "minecraft:jigsaw",
        "biomes": f"#mimod:has_structure/{name}",
        "step": "surface_structures",
        "terrain_adaptation": adaptation,
        "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": [
            {"type": f"mimod:{t}", "weight": w, "minCount": a, "maxCount": b} for t, w, a, b in spawns]}},
        "start_pool": f"mimod:{name}/start",
        "size": 1,
        "start_height": {"absolute": 0},
        "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": 80,
        "use_expansion_hack": False})
    write_json(f"worldgen/structure_set/{name}.json", {
        "structures": [{"structure": f"mimod:{name}", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation, "salt": salt}})
    write_json(f"tags/worldgen/biome/has_structure/{name}.json", {
        "replace": False, "values": ["mimod:void_forest", "mimod:ashen_wastes", "mimod:crystal_fields"]})


if __name__ == "__main__":
    void_ruins()
    void_watchtower()
    register("void_ruins", "beard_thin", 16, 6, 74621503,
             [("void_watcher", 50, 2, 3), ("void_crossbowman", 30, 1, 3), ("crystal_stalker", 20, 1, 2)])
    register("void_watchtower", "beard_box", 28, 10, 91827364,
             [("void_crossbowman", 60, 2, 4), ("crystal_stalker", 40, 1, 3)])
    print("Estructuras generadas en", os.path.normpath(DATA))
