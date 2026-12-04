# Dragon Realm (Fabric 1.21.1)

Mod para Minecraft Java 1.21.1 (Fabric) que añade una dimensión con dragones y jefes.

## Versiones (verificadas en meta.fabricmc.net)

| Componente  | Versión          |
|-------------|------------------|
| Minecraft   | 1.21.1           |
| Yarn        | 1.21.1+build.3   |
| Loader      | 0.20.1           |
| Fabric API  | 0.116.19+1.21.1  |
| Loom        | 1.17.21          |
| Gradle      | 9.9.3 (wrapper)  |
| Java        | 21               |

## Contenido

### Dimensiones
| Dimensión | Portal (marco + objeto para encender) | Contenido |
|---|---|---|
| **Dragon Realm** (`mimod:dragon_realm`) | Piedra del End / ladrillos de piedra del End + **ojo de ender** | Islas tipo End, dragones del vacío, Ender Dragon |
| **Tierras del Vacío** (`mimod:void_lands`) | **Obsidiana dracónica** + **fragmento de amatista** | Terreno propio, 3 biomas, fauna, jefes |

Marco vertical como el del Nether (interior de 2×3 a 21×21). Llegas a una plataforma en (0, 0) con portal de vuelta;
al volver apareces en el portal del overworld por el que entraste. Marcos válidos: `data/mimod/tags/block/*_portal_frame.json`.

### Tierras del Vacío
Bloques propios: obsidiana dracónica (marco del portal), piedra del vacío (+ ladrillos), tierra y pasto del vacío, ceniza dracónica, tronco/tablas/hojas/brote
del vacío, flor del vacío, bloque y racimo de cristal dracónico (vetas brillantes bajo tierra).

| Bioma | Superficie | Vegetación | Fauna |
|---|---|---|---|
| Bosque del Vacío | pasto del vacío | árboles y flores del vacío | Bisonte del Vacío |
| Páramo de Ceniza | ceniza dracónica | rocas, árboles sueltos | Ave de Ceniza |
| Campos de Cristal | tierra del vacío | racimos y rocas de cristal | Liebre de Cristal |

### Enemigos
| Entidad | Vida | Habilidades |
|---|---|---|
| Dragón del Vacío | 40 | Picados y bolas de aliento de dragón. Aparece alrededor de los jugadores en ambas dimensiones. |
| Caballero Dracónico | 250 | Embestida, onda sísmica; al 50 %: furia y llama 2 dragones. |
| Hechicero del Vacío | 200 | Colmillos y vex, bolas de fuego de dragón, teletransporte, levitación. Suelta **fragmentos del vacío**. |
| **Titán del Vacío** | 600 | Jefe gigante: pisotón sísmico, lluvia de meteoros; al 50 %: resistencia y llama 3 dragones. |

Progresión: Caballero → Hechicero → Titán (Tierras del Vacío) → Ender Dragon (Dragon Realm, da **+1 corazón**, máx. 10) → se repite.

Toda Ender Dragon (también la del End) suelta **1 corazón del dragón** al jugador más cercano.

### Equipo
| | Fabricación | Notas |
|---|---|---|
| Espada, hacha, pico del vacío | fragmentos del vacío + palos | entre diamante y netherita |
| Armadura del vacío | fragmentos del vacío | defensa de diamante, dureza 2.5; **−10 % de daño de enemigos del mod por pieza** |
| Espada del Wither | 2 esencias del Wither + espada de netherita (sin forma) | 7 de daño; aplica Wither II al golpear; el Wither suelta 1-2 esencias |
| Espada del dragón | 2 corazones del dragón + palo (en columna) | 9 de daño; **+30 % contra enemigos de las Tierras del Vacío** |
| Obsidiana dracónica ×5 | 4 obsidianas en cruz + 1 corazón del dragón en el centro | marco del portal a las Tierras del Vacío |

Texturas: `python3 tools/gen_textures.py` las regenera (requiere Pillow).

## Compilar

```bash
./gradlew build
```

El jar queda en `build/libs/dragon-realm-mod-<versión>.jar` (el `-sources.jar` no hace falta).
Cópialo a la carpeta `mods/` junto con Fabric API.

Para probar en desarrollo: `./gradlew runClient`.

## Pruebas

`./gradlew runGameTest` (también corre dentro de `./gradlew build`) ejecuta 15 GameTests en un servidor headless:
portales, teletransporte, generación de la dimensión y sus biomas, criaturas, progresión de jefes, armadura, espadas, corazón del dragón, botines y recetas.
La configuración acepta la EULA de Minecraft (`eula = true` en `build.gradle`).
