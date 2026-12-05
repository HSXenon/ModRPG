# Dragon Realm (mod `mimod`, Fabric 1.21.1, yarn)

## Con el usuario
- Responde en español y breve: no expliques todo, solo la información clave al final.
- Todo texto del juego en español: solo se edita `assets/mimod/lang/es_es.json`.
- Antes de cambiar archivos, di qué vas a modificar. Edita lo mínimo, no repitas código.
- Al terminar, explica que se compila con `./gradlew build` y que el jar queda en
  `build/libs/dragon-realm-mod-0.1.0.jar` (se copia también a `dist/` y se sube con `git add -f`).
- **Con cada cosa nueva, actualiza las misiones** (`quest/Quests.java`: matar, conseguir, viajar o explorar) y el README.

## Pruebas
- `./gradlew build` corre los GameTests (`src/gametest/java/com/mimod/test/ModGameTests.java`).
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
