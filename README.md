# Dragon Realm (Fabric 1.21.1)

Mod para Minecraft Java 1.21.1 (Fabric) que añade una dimensión con dragones y jefes.
Todo el texto está en español: `lang/es_es.json` se copia al compilar a `en_us` y a las variantes de español, así se ve en español aunque el juego esté en inglés.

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
| **Titán del Vacío** | 600 | Jefe gigante (único con barra de vida): pisotón sísmico, lluvia de meteoros; al 50 %: resistencia y llama 3 dragones. Vetas y ojos que brillan. |
| Vigía del Vacío | 30 | Armadura vacía con un ojo. Si te ve (16 bloques): fatiga minera 30 s y lentitud I 10 s. Aparece en los 3 biomas. |
| Ballestero del Vacío | 32 | Ballesta (40 % encantada: carga rápida, multidisparo o perforación). Nunca suelta la ballesta. |
| Acechador Cristalino | 26 | Ballesta (25 % encantada) con flechas de veneno. Nunca suelta la ballesta. |
| Dragón Abisal | 80 | Modelo propio (alas articuladas, cola, cuernos). Vuela, muerde y lanza un abanico de llamas. Aparece en los 3 biomas. |

En las Tierras del Vacío los monstruos aparecen con cualquier luz del cielo (solo las antorchas lo impiden).

### Estructuras (Tierras del Vacío)
| Estructura | Contenido |
|---|---|
| Ruinas del Vacío | templo en ruinas, 1 cofre y generador de Vigías; dentro aparecen más Vigías y ballesteros |
| Atalaya del Vacío | torre de 3 pisos, 2 cofres y generador de Ballesteros; dentro aparecen más ballesteros |

Cofres: armadura de cuero > cota de malla > hierro > oro > diamante > vacío > netherita (cuanto más rara, menos probable;
30 % encantada), además de fragmentos, lingotes, diamantes, etc. Se regeneran con `python3 tools/gen_structures.py`.

### Minas abandonadas (mundo normal)
Solo aparecen dentro de las minas abandonadas, bajo tierra y a oscuras.

| Entidad | Habilidad | Botín |
|---|---|---|
| Minero Perdido | pico (no lo suelta); su golpe da hambre | carbón, antorchas, hierro en bruto, a veces diamante |
| Tejedora de las Minas | araña pequeña; al morder puede dejarte en una telaraña | hilo, ojos de araña, telaraña |
| Ánima del Pozo | espíritu que atraviesa paredes; su toque ciega | polvo de piedra luminosa, lágrima de ghast |
| Limo de Mineral | se divide como un slime | los pequeños sueltan carbón, cobre, hierro u oro en bruto |

Progresión: Caballero → Hechicero → Titán (Tierras del Vacío) → Ender Dragon (Dragon Realm, da **+1 corazón**, máx. 10) → se repite.

Toda Ender Dragon (también la del End) suelta **1 corazón del dragón** al jugador más cercano.

### Equipo
| | Fabricación | Notas |
|---|---|---|
| Espada, hacha, pico del vacío | fragmentos del vacío + palos | entre diamante y netherita |
| Armadura del vacío | fragmentos del vacío | defensa de diamante, dureza 2.5; **−10 % de daño de enemigos del mod por pieza** |
| Espada del Wither | 2 esencias del Wither + espada de netherita (sin forma) | 7 de daño; aplica Wither II al golpear; el Wither suelta 1-2 esencias |
| Espada del dragón | 2 corazones del dragón + palo (en columna) | 9 de daño; **+30 % contra enemigos de las Tierras del Vacío** |
| Mazos (madera, piedra, hierro, oro, diamante, netherita, vacío, Wither, dragón) | 5 del material + 2 palos (`MMM / MSM / ·S·`); netherita en la mesa de herrería; Wither/dragón: mazo de netherita + 2 esencias/corazones | rompen 3x3 (agachado: 1 bloque) |
| Lingote del Warden | el Warden suelta **exactamente 1** por muerte | |
| Armadura y espada del Warden | pieza de netherita + lingote del Warden + fragmento de eco (mesa de herrería) | defensa de netherita, dureza 4; espada de 10 de daño; el casco quita la Oscuridad |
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

`./gradlew runGameTest` (también corre dentro de `./gradlew build`) ejecuta 23 GameTests en un servidor headless:
portales, teletransporte, generación de la dimensión y sus biomas, criaturas, progresión de jefes, armadura, espadas, mazos 3x3, mirada del vigía, ballestas, aparición en minas, Warden, estructuras, rareza de los cofres, corazón del dragón, botines y recetas.
La configuración acepta la EULA de Minecraft (`eula = true` en `build.gradle`).
