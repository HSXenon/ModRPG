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

### Dimensión `mimod:dragon_realm`
Terreno tipo End (islas de piedra del End), sin ciclo día/noche.

### Portal
1. Construye un **marco vertical** de **piedra del End** o **ladrillos de piedra del End**
   (como un portal del Nether: interior mínimo 2×3, máximo 21×21; las esquinas no hacen falta).
2. Haz clic derecho en el interior del marco con un **ojo de ender** (se gasta uno).
3. Entra al portal: llegas a una plataforma de obsidiana cerca de (0, 0) del Dragon Realm,
   con un portal de vuelta ya encendido.
4. Al volver, apareces en el portal del overworld por el que entraste.

Los bloques válidos del marco están en `data/mimod/tags/block/dragon_portal_frame.json`.

### Enemigos
| Entidad | Vida | Habilidades |
|---|---|---|
| **Dragón del Vacío** (`mimod:void_wyvern`) | 40 | Vuela en círculos, ataca en picado y escupe bolas de aliento de dragón. Aparece alrededor de los jugadores dentro del realm. |
| **Caballero Dracónico** (`mimod:dragon_knight`) | 250 | Embestida, onda sísmica (daño + empuje + lentitud). Por debajo del 50 %: furia (fuerza y velocidad) y llama a 2 dragones. |
| **Hechicero del Vacío** (`mimod:void_sorcerer`) | 200 | Colmillos y vex (como el evocador), bolas de fuego de dragón, teletransporte, levitación en área. |

### Progresión de jefes (dentro del realm)
1. 1 minuto después de que llegue alguien aparece el **Caballero Dracónico**.
2. Al derrotarlo, a los 5 minutos aparece el **Hechicero del Vacío**.
3. Al derrotarlo, a los 5 minutos llega la **Ender Dragon** a la plataforma central (con barra de jefe).
4. Al matar a la Ender Dragon, los jugadores en 128 bloques ganan **+1 corazón** (máx. 10). El ciclo vuelve a empezar.

Hay huevos de spawn de las tres criaturas en la pestaña de huevos del modo creativo, para probar.

> Las criaturas usan por ahora los modelos y texturas de vanilla (esqueleto wither, evocador, phantom),
> más grandes y con nombre propio.

## Compilar

```bash
./gradlew build
```

El jar queda en `build/libs/dragon-realm-mod-<versión>.jar` (el `-sources.jar` no hace falta).
Cópialo a la carpeta `mods/` junto con Fabric API.

Para probar en desarrollo: `./gradlew runClient`.
