# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

# Dragon Realm (mod `mimod`, Fabric 1.21.1, yarn)

## Con el usuario
- Responde en español y breve: no expliques todo, solo la información clave al final.
- Todo texto del juego en español: solo se edita `assets/mimod/lang/es_es.json`.
- Antes de cambiar archivos, di qué vas a modificar. Edita lo mínimo, no repitas código.
- Al terminar, explica que se compila con `./gradlew build` y que el jar queda en
  `build/libs/dragon-realm-mod-0.1.0.jar` (se copia también a `dist/` y se sube con `git add -f`).
- **Con cada cosa nueva, actualiza las misiones** (`quest/Quests.java`: matar, conseguir, viajar o explorar) y el README.

## Comandos
- `./gradlew build`: compila y corre todos los GameTests (falla el build si falla alguno).
- `./gradlew runGameTest`: solo los GameTests, en un servidor headless (más rápido para iterar).
- `./gradlew runClient`: abre el cliente de Minecraft con el mod para probar a mano (normalmente **no lo uses**, ver "Pruebas" abajo).
- `python3 tools/gen_textures.py`: regenera texturas (requiere Pillow).
- `tools/gen_rigs.py`: regenera los modelos (`assets/mimod/rigs/*.json`) y sus texturas.
- `python3 tools/gen_structures.py`: regenera el botín de las estructuras.
- Tras usar los scripts de `tools/`, limpia con `git checkout -q tools/__pycache__`.

## Pruebas
- `./gradlew build` corre los GameTests (`src/gametest/java/com/mimod/test/ModGameTests.java`, ~2300 líneas).
  Cada función nueva lleva su GameTest.
  `assetsAndTranslationsAreComplete` revisa modelos, texturas, traducciones, recetas y botines.
- **No tomes capturas del juego ni abras el cliente** (decisión del usuario), aunque cambien pantallas,
  modelos o texturas. Verifica solo con los GameTests y `./gradlew build`.
  (`tools/shots.sh` existe, pero no se usa salvo que el usuario lo pida.)

## Recursos
- Texturas: `python3 tools/gen_textures.py`; modelos de criaturas: `tools/gen_rigs.py`. Después,
  `git checkout -q tools/__pycache__`.
- Para comprobar nombres de la API de Minecraft usa `javap` sobre el jar `minecraft-merged` en
  `~/.gradle/caches/fabric-loom/minecraftMaven/`.

## Arquitectura

**Dos entrypoints Fabric** (`src/main/resources/fabric.mod.json`):
`com.mimod.DragonRealmMod` (`main`, común) y `com.mimod.client.DragonRealmClient` (`client`, solo render/UI).
`DragonRealmMod.onInitialize()` llama en orden al `init()` de cada sistema (bloques, objetos, entidades, dimensiones,
misiones, mochilas, almacenamiento, mesas de trabajo, talentos, reputación, títulos, mejora de armas, aldeanos,
eventos del mundo, mazmorras, etc.) — al añadir un sistema nuevo con estado propio, regístralo ahí.

**Paquetes bajo `src/main/java/com/mimod/`** (cada uno con su propio `init()`/registro):
- `entity/` (35 clases): entidades propias (dragones, jefes, monturas, mascotas, mini monstruos…).
- `item/` (19, + `item/totem/`): objetos, pociones, rareza de fabricación (`CraftRarity`) y habilidades de espada (`SwordAbilities`).
- `world/`: generación (biomas, progresión de monstruos por días `MobProgression`, mazmorras, eventos aleatorios, menas de un solo bloque por chunk).
- `realm/`: `RealmDirector`/`RealmState`, lógica de las dimensiones propias.
- `portal/`: `ModPortals`/`PortalLink`, detección y encendido de marcos de portal (igual que el del Nether).
- `rpg/`: niveles del jugador, talentos y clases, reputación de aldea, títulos, mejora de armas (+1 a +10), bestiario/diario.
- `quest/`: `Quests` (catálogo), `QuestManager`/`QuestProgress` (progreso por jugador), `QuestBookItem`.
- `village/`, `waystone/`, `gem/`, `artifact/`, `machine/`, `storage/`, `backpack/`, `adventure/`, `nether/`, `ore/`: un sistema de contenido por carpeta (aldeanos nuevos, piedras de viaje, gemas encajables, artefactos de vida, hornos factoría, terminal de almacenamiento, mochilas, estructuras/aventuras, monstruos del Nether, manzanas de mena).
- `client/`: pantallas (`*Screen.java`), HUD, mapa del mundo, y el renderizador de modelos propio (`RigModel`/`RigRenderer`/`RigDefinition`, lee los JSON de `assets/mimod/rigs/`).
- `mixin/`: enganches a clases vanilla (ver `mimod.mixins.json`) para cosas que la API de Fabric no expone directamente (p. ej. aviso del vigía, botas silenciosas, comportamiento de aldeanos/creepers/calabazas talladas).

**Recursos** (`src/main/resources/`): `data/mimod/` (dimensiones, worldgen, recetas, loot tables, logros,
encantamientos, tags) y `assets/mimod/` (texturas, modelos/blockstates, `rigs/` para criaturas, `lang/es_es.json`
como única fuente de texto — `processResources` en `build.gradle` lo copia a `en_us` y las variantes de español).

**Tests** (`src/gametest/java/com/mimod/test/ModGameTests.java`, módulo separado vía `fabricApi.configureTests`):
cada `@GameTest` monta su propio escenario (bloques, entidades) con `TestContext` en un servidor headless;
agrupados por comentarios de sección (`// ---- portales`, etc.). `assetsAndTranslationsAreComplete` recorre los
registros de Minecraft y compara contra los ficheros de `assets/` para detectar objetos/bloques/criaturas sin
modelo, textura o traducción — es la red de seguridad cuando se añade contenido nuevo sin generar sus assets.
