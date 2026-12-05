# Dragon Realm (mod `mimod`, Fabric 1.21.1, yarn)

## Con el usuario
- Responde en español. Todo texto del juego en español: solo se edita `assets/mimod/lang/es_es.json`.
- Antes de cambiar archivos, di qué vas a modificar. Edita lo mínimo, no repitas código.
- Al terminar, explica que se compila con `./gradlew build` y que el jar queda en
  `build/libs/dragon-realm-mod-0.1.0.jar` (se copia también a `dist/` y se sube con `git add -f`).

## Pruebas
- `./gradlew build` corre los GameTests (`src/gametest/java/com/mimod/test/ModGameTests.java`).
  Cada función nueva lleva su GameTest.
- **Capturas del juego solo cuando cambia algo que se ve**: pantallas/GUI, modelos de criaturas, texturas
  de bloques u objetos. Para recetas, encantamientos, números, botines o lógica bastan los GameTests:
  no abras el cliente.
- Capturas: `tools/shots.sh pasos.sh [setup.mcfunction]` (ver cabecera del script). El mundo de prueba
  `shots` es plano, en creativo y con trucos, así que `cmd "/..."` funciona en el chat. Las imágenes
  quedan en `build/shots/`.

## Recursos
- Texturas: `python3 tools/gen_textures.py`; modelos de criaturas: `tools/gen_rigs.py`. Después,
  `git checkout -q tools/__pycache__`.
- Para comprobar nombres de la API de Minecraft usa `javap` sobre el jar `minecraft-merged` en
  `~/.gradle/caches/fabric-loom/minecraftMaven/`.
