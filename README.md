# Natural Disasters Mod

Mod para **Minecraft Java 1.21.1** con **Fabric**. 10 desastres que modifican el mundo, con intensidad de 1 a 10.

> **Estado:** el código pasó la comprobación de sintaxis, pero **todavía no se ha compilado contra Minecraft ni probado en el juego**. Si la compilación da errores, copia el mensaje completo para corregirlo. Prueba primero en una **copia** de tu mundo.

**¿Por qué 1.21.1?** La versión más nueva es la 26.4.1, pero cambió mucho el renderizado y no se pudo compilar para verificarlo. 1.21.1 es una base estable y muy usada en mods.

## Dependencias
| Componente | Versión |
|---|---|
| Java (JDK) | 21 |
| Minecraft | 1.21.1 |
| Fabric Loader | 0.16.14 o superior |
| Fabric API | 0.116.15+1.21.1 |
| Fabric Loom | 1.10-SNAPSHOT (lo descarga Gradle) |
| Gradle | 8.14.3 (incluido el wrapper) |

## Cómo compilar
**En un PC:** instala el JDK 21, descomprime, abre una terminal en la carpeta y ejecuta:

    ./gradlew build          (Linux / Mac)
    gradlew.bat build        (Windows)

El mod queda en `build/libs/naturaldisasters-1.0.0.jar` (no uses el que termina en `-sources`). La primera vez necesita internet y tarda varios minutos.

**Sin PC (con GitHub):** crea un repositorio, sube **todo** el contenido (incluida la carpeta oculta `.github`), abre la pestaña *Actions*, ejecuta "Compilar mod" y descarga el artefacto `naturaldisasters-jar`.

## Cómo instalar
1. Instala Fabric Loader para 1.21.1 desde https://fabricmc.net/use/installer/
2. Copia en `.minecraft/mods/` el jar de Fabric API y el de este mod.
3. Abre el perfil de Fabric.

**Servidor:** instala el servidor Fabric 1.21.1 y pon los dos jar en `mods/`. Cada jugador necesita también ambos mods.

## Comandos (requieren OP nivel 2)
| Comando | Acción |
|---|---|
| `/disaster spawn <tipo>` | Invoca con intensidad 3 |
| `/disaster spawn <tipo> <1-10>` | Invoca con intensidad |
| `/disaster spawn <tipo> <1-10> <x y z>` | Invoca en una posición |
| `/disaster stop` | Detiene el más cercano |
| `/disaster stop <tipo>` | Detiene todos los de ese tipo |
| `/disaster stop all` | Detiene todos |
| `/disaster list` | Muestra los activos |
| `/disaster menu` | Abre el menú (también con la tecla **N**) |
| `/disaster random on` / `off` | Desastres aleatorios |
| `/disaster reload` | Recarga la configuración |

| Tipo | Alias | Qué hace |
|---|---|---|
| tornado | | Embudo que se mueve, aspira entidades, arranca y lanza bloques |
| sandstorm | arena | Niebla, viento, lentitud, fatiga (6+), asfixia (7+), capas de arena |
| tsunami | | Ola desde el agua más cercana (hasta 128 bloques), arrastra e inunda |
| earthquake | terremoto | Sacude la cámara, grietas (3+) y derrumbes |
| wildfire | incendio | Fuego que avanza con el viento |
| flood | inundacion | El agua sube por capas y luego se retira |
| hail | granizo | Daño a cielo abierto, rompe cultivos, cristal (4+), hojas (6+) |
| blizzard | ventisca | Niebla blanca, congelación, nieve |
| meteor | meteoritos | Impactos con cráteres |
| thunderstorm | tormenta | Rayos (dañan desde intensidad 4) |

Sin coordenadas, el desastre aparece 24 bloques delante de ti (tsunami e inundación, en tu posición). El tsunami sin agua cercana llega desde detrás de quien lo invoca.

## Valores de cada intensidad
**Generales** (2 puntos de daño = 1 corazón; 20 ticks = 1 s)

| Valor | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 |
|---|---|---|---|---|---|---|---|---|---|---|
| Duración (s) | 20 | 30 | 40 | 50 | 60 | 70 | 80 | 90 | 100 | 110 |
| Daño base (puntos) | 0.5 | 1 | 1.5 | 2 | 2.5 | 3 | 3.5 | 4 | 4.5 | 5 |
| Velocidad (bloques/s) | 1.5 | 2 | 2.5 | 3 | 3.5 | 4 | 4.5 | 5 | 5.5 | 6 |
| Intervalo de efectos (ticks) | 40 | 36 | 32 | 28 | 24 | 20 | 16 | 12 | 8 | 4 |
| Intentos de bloques/tick | 3 | 6 | 9 | 12 | 15 | 18 | 21 | 24 | 27 | 30 |
| Bloques volando | 8 | 16 | 24 | 32 | 40 | 48 | 56 | 64 | 72 | 80 |
| Dureza máx. que rompe | 0.3 | 0.6 | 0.8 | 1 | 1.5 | 2 | 2.5 | 3 | 4 | 5 |

Cada desastre multiplica el daño base: tornado ×2 por bloque volador y ×1 por giro; tsunami ×1,5; terremoto, arena, ventisca e inundación ×0,5; meteorito hasta ×4; granizo ×1. Arena y ventisca dañan según lo indicado arriba. Los bloques que caen usan el daño de caída de Minecraft.

**Tamaños** (en bloques)

| Valor | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 |
|---|---|---|---|---|---|---|---|---|---|---|
| Tornado: radio embudo | 2.25 | 3 | 3.75 | 4.5 | 5.25 | 6 | 6.75 | 7.5 | 8.25 | 9 |
| Tornado: radio atracción | 9 | 12 | 15 | 18 | 21 | 24 | 27 | 30 | 33 | 36 |
| Tornado: altura | 23 | 28 | 33 | 38 | 43 | 48 | 53 | 58 | 63 | 68 |
| Arena/ventisca: radio | 28 | 36 | 44 | 52 | 60 | 68 | 76 | 84 | 92 | 100 |
| Capas máx. de arena/nieve | 1 | 1 | 2 | 2 | 2 | 3 | 3 | 3 | 4 | 4 |
| Tsunami: ancho | 24 | 32 | 40 | 48 | 56 | 64 | 72 | 80 | 88 | 96 |
| Tsunami: alto | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 |
| Tsunami: recorrido | 48 | 56 | 64 | 72 | 80 | 88 | 96 | 104 | 112 | 120 |
| Tsunami: velocidad (b/s) | 3.9 | 4.8 | 5.7 | 6.6 | 7.5 | 8.4 | 9.3 | 10.2 | 11.1 | 12 |
| Terremoto: radio | 18 | 24 | 30 | 36 | 42 | 48 | 54 | 60 | 66 | 72 |
| Terremoto: duración (s) | 14 | 18 | 22 | 26 | 30 | 34 | 38 | 42 | 46 | 50 |
| Terremoto: grietas | 0 | 0 | 2 | 3 | 3 | 4 | 4 | 5 | 5 | 6 |
| Terremoto: profundidad | 0 | 0 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 |
| Incendio: radio | 13 | 18 | 23 | 28 | 33 | 38 | 43 | 48 | 53 | 58 |
| Inundación: radio | 14 | 18 | 22 | 26 | 30 | 34 | 38 | 42 | 46 | 50 |
| Inundación: subida | 1 | 2 | 2 | 3 | 3 | 4 | 4 | 5 | 5 | 6 |
| Granizo: radio | 21 | 26 | 31 | 36 | 41 | 46 | 51 | 56 | 61 | 66 |
| Meteoritos: radio | 20 | 24 | 28 | 32 | 36 | 40 | 44 | 48 | 52 | 56 |
| Meteoritos: radio cráter | 1 | 1 | 2 | 2 | 2 | 3 | 3 | 3 | 4 | 4 |
| Tormenta: radio | 30 | 36 | 42 | 48 | 54 | 60 | 66 | 72 | 78 | 84 |

## Configuración: `config/naturaldisasters.json`
Se crea al iniciar. Recarga con `/disaster reload`.

| Opción | Por defecto | Significado |
|---|---|---|
| randomDisasters | false | Activa desastres aleatorios |
| randomCheckSeconds | 120 | Cada cuánto se sortea |
| randomChance | 0.15 | Probabilidad por sorteo |
| randomMinIntensity / randomMaxIntensity | 1 / 5 | Rango aleatorio |
| randomTypes | todos | Tipos permitidos |
| destroyBlocks | true | Si es false, no cambia bloques (los rayos pasan a ser visuales) |
| protectSpawn | true | Protege el spawn del mundo principal |
| spawnProtectionRadius | 64 | Radio (cuadrado) protegido |
| protectEntitiesInSpawn | false | Tampoco afecta entidades allí |
| protectContainers | true | No toca cofres, hornos, etc. |
| damageMultiplier | 1.0 | Multiplica el daño propio del mod |
| maxActiveDisasters | 3 | Máximo simultáneo |
| maxBlockChangesPerTick | 600 | Límite contra el lag |
| maxFlyingBlocks | 80 | Límite de bloques volando por tornado |
| particleDensity | 1.0 | 0 a 2 (ajuste de cada cliente) |
| cameraShake / screenEffects | true | Ajustes de cada cliente |

Con pocos FPS: `particleDensity: 0.4`. Con lag de servidor: `maxBlockChangesPerTick: 250` y `maxFlyingBlocks: 30`.

## Seguridad del mundo (y límites)
- No rompe bedrock, portales, obsidiana ni (por defecto) contenedores, y no carga chunks nuevos.
- El agua de tsunami e inundación es temporal; se guarda con el mundo para retirarla aunque el servidor se cierre. Mientras existe, se desactiva la regla `waterSourceConversion` y luego se restaura. El agua puede arrastrar antorchas y plantas, y algún resto puede quedar en terrenos complejos.
- **El resto de la destrucción es permanente.** Haz copias de seguridad.
- El fuego se propaga además según las reglas normales de Minecraft; `stop` apaga los focos creados por el mod, no los propagados.
- Los rayos, el fuego propagado, el agua que fluye y los bloques que caen son física normal del juego y pueden alcanzar el borde de la zona protegida.
- El clima que el mod cambia queda despejado al terminar.

## Texturas y realismo
Incluidas en `assets/naturaldisasters/textures/` (generadas por código): partículas `sand, dust, debris, foam, hail, ember, snow` y el bloque `sand_layer`. El agua, las nubes, la lluvia y los rayos son los de Minecraft. Para un aspecto mucho más realista instala **Sodium + Iris** y un paquete de shaders (la niebla del mod puede verse distinta con ellos). Puedes sustituir los PNG por otros de mayor resolución con el mismo nombre.

## Estructura
    build.gradle, settings.gradle, gradle.properties
    .github/workflows/build.yml
    src/main/java/com/naturaldisasters/
      NaturalDisasters.java      arranque
      config/ModConfig.java      configuración
      core/                      clase base, registro, gestor, intensidades, protección, agua temporal
      disaster/                  un archivo por desastre
      command/                   comando /disaster
      net/                       sincronización multijugador
      registry/                  partículas y bloque de arena
      client/                    partículas, menú, niebla
      mixin/                     sacudida de cámara y niebla
    src/main/resources/          fabric.mod.json, idiomas, modelos, texturas

## Cómo agregar un desastre
1. Crea `disaster/Geiser.java`:

```java
public class Geiser extends Disaster {
    public Geiser(DisasterType type, ServerLevel level, Vec3 pos, Vec3 dir, Intensity i) {
        super(type, level, pos, dir, i);
    }

    @Override public float radius() { return 3 + intensity.level(); }

    @Override
    protected void tickDisaster() {
        for (Entity e : entities(radius())) {
            push(e, new Vec3(0, 0.05 * intensity.level(), 0));
        }
    }
}
```

2. Regístralo en `core/DisasterType.java`: `register("geiser", Geiser::new);`
3. Añade `naturaldisasters.type.geiser` en los archivos de `lang/`.
4. (Opcional) Añade sus efectos visuales en el `switch` de `client/ClientDisasters.java`.

Comando y menú lo detectan solos. Para cambiar bloques usa siempre `BlockWork` (respeta la protección y el límite de lag).
