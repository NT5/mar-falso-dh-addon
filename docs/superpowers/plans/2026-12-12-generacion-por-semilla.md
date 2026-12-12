# Generación por semilla — Plan de implementación

> **Para quien ejecute:** usar superpowers:subagent-driven-development (recomendado) o superpowers:executing-plans. Los pasos usan casillas `- [ ]`.
> **Regla del repo:** `CLAUDE.md` prohíbe hacer commit o push sin que el usuario lo pida. Este plan **no tiene pasos de commit**.

**Meta:** modo `SEMILLA`: el terreno inventado sale del worldgen real (vanilla + Terralith + BOP) calculado desde la semilla del servidor, con limpieza exacta al cambiar de modo o de semilla.

**Arquitectura:** la lógica pura va en `core/` con TDD (`SeedText`, `Ledger`, `Regen`, `SeedBlend`, `Bilinear`, `Surface`, `ServerKey`, más cambios a `FakeDetector`, `StopReason`, `AutoPolicy`). El pegamento con Minecraft va en clases delgadas (`SeedWorldgen`, `SeedTerrain`, `SeedStore`, `SeedScreen`) y en `Worker`/`AutoStarter`/`Commands`. `SeedWorldgen` carga los registros de worldgen de los jars (incluida la dimensión `overworld`, de donde sale el `ChunkGenerator` ya resuelto con los datos de los mods) y pregunta altura y bioma por columna.

**Tecnología:** Java 17, Forge 47 / MC 1.20.1 (mapeos Mojang), Fzzy Config 0.7.1, DH 3.4.0, JUnit 5 + PIT.

**Diseño:** `docs/superpowers/specs/2026-12-12-generacion-por-semilla-design.md` (aprobado).

## Restricciones globales
- Nombres oficiales de Mojang, nunca `m_xxxx`. Pruebas solo en `core/`, una clase de prueba por clase, `@DisplayName` en español, valores esperados hechos a mano (`CONTRIBUIR.md`).
- Cada tarea de `core/`: prueba, verla fallar por la razón correcta, código mínimo, verla pasar.
- Nunca se escribe sobre columnas que no sean `EMPTY`; el limpiador solo toca `FAKE`.
- Ninguna lectura de DH ni carga de datos en el hilo del juego.
- `MEZCLA` sigue siendo el modo por defecto y su comportamiento no cambia.
- Lo que solo se ve en el juego se reporta como "sin verificar en el juego".
- Comando de prueba: `.\gradlew test --tests marfalso.core.<Clase>Test`. Cierre: `.\gradlew build pitest`.

## Review Focus (entradas que el diseño implica y ninguna tarea nombra aparte)
1. Semilla vacía, solo espacios, negativa o más grande que un `long` → Tarea 1.
2. Archivo de registro corrupto, truncado o de versión desconocida → no debe romper ni disparar una limpieza falsa (Tarea 3).
3. Cambiar la semilla estando en `MEZCLA` no debe limpiar nada (Tarea 4).
4. Altura de la semilla bajo el fondo (y<48) o sobre 319 → se recorta (Tarea 5).
5. Nombre de servidor con `/`, `..`, `:` o mayúsculas, que acabaría como nombre de archivo (Tarea 7).

## Mapa de archivos
| Archivo | Qué |
|---|---|
| `core/SeedText.java`, `GenMode.java`, `Ledger.java`, `Regen.java`, `SeedBlend.java`, `Bilinear.java`, `Surface.java`, `ServerKey.java` | nuevos, puros |
| `core/Layer.java`, `FakeDetector.java`, `StopReason.java`, `AutoPolicy.java` | cambios pequeños |
| `SeedWorldgen.java`, `SeedTerrain.java`, `SeedStore.java`, `SeedScreen.java` | nuevos, con Minecraft |
| `ChunkFactory.java`, `DhStore.java`, `MarFalsoConfig.java`, `Worker.java`, `AutoStarter.java`, `Commands.java`, `MarFalso.java` | modificados |
| `assets/marfalso/lang/en_us.json`, `docs/ARQUITECTURA.md`, `PENDIENTES.md`, `CONTRIBUIR.md`, `README.md` | documentación y textos |

---

### Tarea 1: `SeedText` (texto → semilla)
**Archivos:** crear `core/SeedText.java`; prueba `src/test/java/marfalso/core/SeedTextTest.java`.
**Produce:** `public static OptionalLong SeedText.parse(String text)`.

- [ ] **Paso 1: prueba que falla.** Casos (esperados a mano): `"12345"`→12345; `"-7"`→-7; `"  42 "`→42 (recorta); `"hola"`→3208380 (h=104,o=111,l=108,a=97: ((104·31+111)·31+108)·31+97); `""`, `"   "` y `null`→`OptionalLong.empty()`; `"9223372036854775807"`→`Long.MAX_VALUE`; `"9223372036854775808"`→`"9223372036854775808".hashCode()` (no cabe en `long`: cae al hash, como vanilla; el esperado sale de `String.hashCode` de Java, no del código probado).
- [ ] **Paso 2:** `.\gradlew test --tests marfalso.core.SeedTextTest` → falla por clase inexistente.
- [ ] **Paso 3:** implementar `parse`: recorta; vacío o `null` → vacío; `Long.parseLong` si puede; si no, `text.hashCode()` como `long`.
- [ ] **Paso 4:** misma orden → pasa.

### Tarea 2: `GenMode`, marcador `WET_SPONGE`, `StopReason.SETTINGS_CHANGED`
**Archivos:** crear `core/GenMode.java` (`enum GenMode { MEZCLA, SEMILLA }`); modificar `core/Layer.java`, `core/FakeDetector.java`, `core/StopReason.java`; pruebas en `FakeDetectorTest` y `StopReasonTest`.
**Produce:** `Layer.Kind.WET_SPONGE`; `StopReason.SETTINGS_CHANGED` (texto "cambiaste el modo de generacion o la semilla", `restartable()` = true).

- [ ] **Paso 1: pruebas que fallan.** `FakeDetectorTest`: una columna cuya capa más baja es `WET_SPONGE` en y=48 y con otra capa `OTHER` encima → `FAKE`; igual con `SPONGE` ya existe, copiar su forma. `StopReasonTest`: `SETTINGS_CHANGED.restartable()` es true y su `text()` no está vacío (seguir el estilo de las pruebas que ya hay ahí).
- [ ] **Paso 2:** correr ambas clases → fallan.
- [ ] **Paso 3:** añadir `WET_SPONGE` a `Layer.Kind`; en `FakeDetector.classify`, tratarlo igual que `SPONGE` (`lowest.kind() == SPONGE || == WET_SPONGE`); añadir el valor al enum.
- [ ] **Paso 4:** en `DhStore.kind`, mapear `Blocks.WET_SPONGE` → `Layer.Kind.WET_SPONGE`. Correr las dos clases → pasan.

### Tarea 3: `Ledger` (registro de chunks escritos)
**Archivos:** crear `core/Ledger.java`; prueba `LedgerTest`.
**Produce:**
```java
public final class Ledger {
  public Ledger(GenMode mode, long seed);          // vacío
  public GenMode mode(); public long seed();
  public void add(long chunk);                     // seguro entre hilos, sin duplicados
  public int size();
  public long[] chunks();                          // copia
  public void clear(GenMode mode, long seed);      // vacía y cambia cabecera
  public long[] toArray();                         // [1, mode.ordinal(), seed, chunk...]
  public static Ledger fromArray(long[] data);     // null si no es válido
}
```
- [ ] **Paso 1: pruebas que fallan.** `add` dos veces el mismo chunk → `size()==1`; `toArray` de `(SEMILLA, 99)` con chunks 5 y 7 (en cualquier orden) empieza con `[1, 1, 99]` y tiene longitud 5; `fromArray(toArray())` conserva modo, semilla y chunks; `clear(MEZCLA, 0)` deja `size()==0` y cambia `mode()`; **foco 2:** `fromArray` devuelve `null` para `null`, `new long[0]`, longitud 2, versión 2 (`{2,0,0}`), y ordinal de modo 9 (`{1,9,0}`).
- [ ] **Paso 2:** correr `LedgerTest` → falla.
- [ ] **Paso 3:** implementar con `ConcurrentHashMap.newKeySet()` para los chunks y campos `volatile` de cabecera. `fromArray` valida versión (1), longitud mínima (3) y ordinal.
- [ ] **Paso 4:** correr → pasa.

### Tarea 4: `Regen` (¿hay que limpiar?)
**Archivos:** crear `core/Regen.java`; prueba `RegenTest` (parametrizada, estilo `AutoPolicyTest`).
**Consume:** `Ledger`, `GenMode`. **Produce:** `public enum Regen.Action { NONE, CLEAN }`; `public static Action Regen.decide(GenMode mode, long seed, Ledger previous)`.

- [ ] **Paso 1: tabla de pruebas que falla** (registro con al menos un chunk salvo donde se indica): sin registro (`null`) → NONE; registro vacío → NONE; mismo modo y semilla → NONE; `MEZCLA` previo y ahora `SEMILLA` → CLEAN; `SEMILLA` previo y ahora `MEZCLA` → CLEAN; ambos `SEMILLA` con semilla distinta → CLEAN; **foco 3:** ambos `MEZCLA` con semilla distinta → NONE.
- [ ] **Paso 2:** correr `RegenTest` → falla.
- [ ] **Paso 3:** implementar según la tabla.
- [ ] **Paso 4:** correr → pasa.

### Tarea 5: `SeedBlend` y `Bilinear`
**Archivos:** crear `core/SeedBlend.java`, `core/Bilinear.java`; pruebas `SeedBlendTest`, `BilinearTest`.
**Consume:** `TerrainBlend.Sample<B>`, `TerrainBlend.REACH_CHUNKS`, `FakeDetector.FLOOR`.
**Produce:** `public static <B> int SeedBlend.height(int seedHeight, int x, int z, List<TerrainBlend.Sample<B>> samples)`; `public static int Bilinear.at(int[][] grid, int step, int x, int z)` (`grid[i][j]` está en el punto `(i·step, j·step)`; redondea al entero más cercano).

- [ ] **Paso 1: pruebas que fallan.** `SeedBlend` (alcance = 24·16 = 384 bloques; mezcla lineal por `fade = min(1, distanciaMásCercana/384)`, `real` = media por distancia inversa² como en `TerrainBlend`; resultado = `real·(1−fade) + seed·fade`): sin muestras → `seedHeight`; muestra en (8,8) altura 80, columna (8,8), semilla 40 → 80 (fade 0,0026 → 79,90 → 80); muestra en (200,8) altura 80, columna (8,8), semilla 40 → 60 (distancia 192 → fade 0,5); muestra a más de 384 bloques → `seedHeight`; **foco 4:** sin muestras y `seedHeight` 10 → 48, y 400 → 319.
  `Bilinear`: rejilla `{{0,8},{4,12}}` con `step`=4: (0,0)→0, (4,0)→4, (0,4)→8, (4,4)→12, (2,2)→6, (1,0)→1.
- [ ] **Paso 2:** correr ambas → fallan.
- [ ] **Paso 3:** implementar. El recorte a `[FakeDetector.FLOOR, 319]` va dentro de `SeedBlend.height` (la constante 319 ya existe como `MAX_HEIGHT` privada en `TerrainBlend`: hacerla `public` y reutilizarla).
- [ ] **Paso 4:** correr ambas → pasan.

### Tarea 6: `Surface` (bloque de superficie por bioma)
**Archivos:** crear `core/Surface.java`; prueba `SurfaceTest`.
**Produce:** `public enum Surface { GRASS, SAND, SNOW, TERRACOTTA, GRAVEL, STONE }` y `public static Surface Surface.of(String biomePath, boolean ocean, boolean beach, boolean badlands, float temperature)`.
Orden de reglas (el primero que cumple gana): océano → `SAND` si `temperature >= 0.5`, si no `GRAVEL`; playa → `SAND`; badlands → `TERRACOTTA`; `biomePath` contiene `desert` → `SAND`; contiene `stony` → `STONE`; `temperature <= 0` → `SNOW`; resto → `GRASS`.

- [ ] **Paso 1: pruebas que fallan** (una por regla, más el orden): océano frío (0,0) → GRAVEL; océano cálido (0,8) → SAND; playa → SAND; badlands → TERRACOTTA; `"desert"` (2,0) → SAND; `"terralith:desert_spires"` → SAND; `"stony_peaks"` (1,0) → STONE; `"snowy_plains"` (0,0) → SNOW; `"plains"` (0,8) → GRASS; playa **y** frío (-0,5) → SAND (el orden importa: gana playa).
- [ ] **Paso 2–4:** correr `SurfaceTest` (falla), implementar, correr (pasa).

### Tarea 7: `ServerKey`
**Archivos:** crear `core/ServerKey.java`; prueba `ServerKeyTest`.
**Produce:** `public static String ServerKey.of(String address)` → nombre de archivo seguro: minúsculas; todo carácter fuera de `[a-z0-9.-]` pasa a `_`; si el resultado queda vacío, comienza por `.` o `address` es `null`, devuelve `sin-nombre`.

- [ ] **Paso 1: pruebas que fallan.** `"Play.Example.com:25565"` → `play.example.com_25565`; **foco 5:** `"../../x"` → no contiene `/` ni empieza por `.` (esperado exacto: `sin-nombre`, porque empieza por `.`); `"a/b\\c"` → `a_b_c`; `""` y `null` → `sin-nombre`.
- [ ] **Paso 2–4:** correr (falla), implementar, correr (pasa).

### Tarea 8: `AutoPolicy` con semilla ausente
**Archivos:** modificar `core/AutoPolicy.java` y `AutoPolicyTest.java`.
**Cambia:** `decide(boolean enabled, boolean running, boolean dhReady, boolean seedMissing, StopReason lastStop, boolean notified, boolean waitedLongEnough)`; nueva acción `NOTIFY_NO_SEED`. Posición de la regla: después de la comprobación de DH y antes de `START`: `if (enabled && seedMissing) return notified ? NONE : NOTIFY_NO_SEED`.

- [ ] **Paso 1:** en la prueba, insertar la columna `seedMissing` (false) en las 13 filas existentes y añadir: `true,false,true,true,null,false,false → NOTIFY_NO_SEED`; misma con `notified=true` → NONE; `false` (desactivado) con `seedMissing=true` y sin aviso → `NOTIFY_INACTIVE` (el aviso de inactivo manda); DH no listo con `seedMissing=true` → NONE (DH primero). Correr → no compila/falla.
- [ ] **Paso 2:** implementar. Correr `AutoPolicyTest` → pasa.

### Tarea 9: opción `generacion` y textos
**Archivos:** modificar `MarFalsoConfig.java`, `assets/marfalso/lang/en_us.json`.
**Produce:** `public ValidatedEnum<GenMode> generacion` (por defecto `MEZCLA`) con `@Comment`; claves `marfalso.marfalso.generacion` y `.desc` en el lang.

- [ ] **Paso 1:** comprobar con `javap` (o el jar de Fzzy en `~/.gradle`) la forma del constructor de `ValidatedEnum` para Java y usar esa; no adivinar.
- [ ] **Paso 2:** `.\gradlew build` → `BUILD SUCCESSFUL`. Sin verificar en el juego: que la pantalla de Fzzy muestre la opción.

### Tarea 10: `SeedStore` (semilla y registro en disco)
**Archivos:** crear `SeedStore.java`.
**Consume:** `ServerKey.of`, `SeedText`, `Ledger`. Archivos en `FMLPaths.CONFIGDIR/marfalso/` (carpeta nueva): `<clave>.seed` (un número en texto) y `<clave>.ledger` (`long[]` con `DataOutputStream`).
**Produce:**
```java
final class SeedStore {
  static String key();                              // ServerKey.of(ip del servidor actual); null en mundo local
  static OptionalLong seed(String key);
  static void setSeed(String key, long seed);
  static Ledger loadLedger(String key);             // null si no existe o está corrupto
  static void saveLedger(String key, Ledger l);     // escribe a .tmp y renombra
}
```
- [ ] **Paso 1:** implementar; `key()` usa `Minecraft.getInstance().getCurrentServer()`; un error de E/S al leer se trata como "no existe", al escribir se avisa con `Chat.say` y se sigue.
- [ ] **Paso 2:** `.\gradlew build` → pasa.

### Tarea 11: `SeedWorldgen` (cargar worldgen y calcular columnas)
**Archivos:** crear `SeedWorldgen.java`.
**Produce:**
```java
final class SeedWorldgen {
  record Point(int height, String biomePath, boolean ocean, boolean beach, boolean badlands, float temperature) {}
  static SeedWorldgen forSeed(long seed, ClientLevel world); // una instancia por semilla, sincronizado; IllegalStateException con motivo legible si falla
  Point at(int blockX, int blockZ);                          // seguro entre hilos
}
```
- [ ] **Paso 1: reconocer el terreno.** Con `javap -p` sobre el jar de Forge/MC ya descargado por Gradle, confirmar las firmas reales en 1.20.1 de: `RegistryDataLoader` (`WORLDGEN_REGISTRIES`, `DIMENSION_REGISTRIES`, `load`), `PackRepository`/`ResourcePackLoader` de Forge (cómo exponer los jars de `mods/` como paquete `SERVER_DATA`), `RandomState.create`, `NoiseBasedChunkGenerator.getBaseHeight`. Anotar los resultados en un comentario de clase de una línea. No escribir contra APIs recordadas de memoria (`docs/DEPURACION.md`).
- [ ] **Paso 2: cargar.** Armar un `MultiPackResourceManager(PackType.SERVER_DATA, …)` con el paquete vanilla más los jars de mods (Terralith, BOP, TerraBlender, Lithostitched incluidos), cargar los registros de worldgen y de dimensión, y tomar el `LevelStem` `minecraft:overworld`: de él salen `generator()` y su `BiomeSource`. Todo en el hilo que llame a `forSeed` (el `Worker`).
- [ ] **Paso 3: calcular.** `RandomState.create(settings del generador, registro de ruidos, seed)`; `at()` usa `getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, world, randomState)` (altura del fondo, el agua la pone `SeedTerrain`) y `biomeSource.getNoiseBiome(x>>2, y>>2, z>>2, randomState.sampler())` a nivel del mar para el bioma; `ocean`/`beach`/`badlands` salen de las etiquetas `BiomeTags.IS_OCEAN`, `IS_BEACH`, `IS_BADLANDS`; `temperature` de `Biome.getBaseTemperature()`.
- [ ] **Paso 4:** cualquier excepción al cargar se envuelve en `IllegalStateException("No pude armar el worldgen: <causa>")`; el `Worker` ya la convierte en `StopReason.ERROR` con el mensaje.
- [ ] **Paso 5:** `.\gradlew build` → pasa. **Sin verificar en el juego** (ver Tarea 15): que Terralith/BOP cambien de verdad el resultado.

### Tarea 12: `SeedTerrain` y marcador por modo
**Archivos:** crear `SeedTerrain.java`; modificar `ChunkFactory.java`.
**Consume:** `SeedWorldgen.at`, `SeedBlend.height`, `Bilinear.at`, `Surface.of`, `TerrainBlend.Sample`.
**Produce:** `static LevelChunk SeedTerrain.chunk(ClientLevel world, int cx, int cz, SeedWorldgen gen, List<TerrainBlend.Sample<BlockState>> samples)`; `ChunkFactory` gana un método `fill(LevelChunk, int x, int z, int height, BlockState surface, BlockState marker)` extraído del bucle actual de `terrain` (mismas capas: marcador en `FakeDetector.FLOOR`, suelo hasta `height`, agua hasta `SEA_TOP`); `terrain` lo usa con `Blocks.SPONGE`, `SeedTerrain` con `Blocks.WET_SPONGE`.

- [ ] **Paso 1:** muestreo en rejilla de 5×5 puntos a 4 bloques (0..16) para la altura (`Point.height` pasado por `SeedBlend.height`, que ya recorta); el bloque de superficie se decide por celda de 4×4 con el `Point` del centro de celda → `Surface.of` → bloque (`GRASS_BLOCK`, `SAND`, `SNOW_BLOCK`, `TERRACOTTA`, `GRAVEL`, `STONE`). Alturas columna a columna con `Bilinear.at`.
- [ ] **Paso 2:** refactor de `ChunkFactory.terrain` sin cambiar su salida: `.\gradlew build` → pasa y el modo `MEZCLA` queda igual.

### Tarea 13: diálogo de semilla y comando
**Archivos:** crear `SeedScreen.java`; modificar `MarFalso.java`, `Commands.java`, `AutoStarter.java`.
**Produce:** `MarFalso.openSeedDialog` (bandera `volatile boolean`, como `openConfig`); `SeedScreen(Screen parent, java.util.function.LongConsumer onAccept)` con un `EditBox`, "Aceptar" (usa `SeedText.parse`; si queda vacío, no cierra y muestra el campo en rojo) y "Cancelar".

- [ ] **Paso 1:** `MarFalso`: en el tick, si `openSeedDialog`, bajarla y abrir `SeedScreen`; al aceptar, `SeedStore.setSeed(SeedStore.key(), seed)`.
- [ ] **Paso 2:** `AutoStarter.tick`: si `generacion == SEMILLA`, `SeedStore.key() != null`, no hay semilla y no se ha pedido en esta sesión → levantar la bandera una vez (campo `askedSeed`, se reinicia en `onLogin`); pasar `seedMissing` (también cuando `key()` es null, es decir mundo local) a `AutoPolicy.decide`; manejar `NOTIFY_NO_SEED` con `Chat.say("Modo SEMILLA sin semilla: escribe /marfalso semilla.")`.
- [ ] **Paso 3:** `Commands`: `/marfalso semilla` abre el diálogo; `/marfalso semilla <texto>` (argumento `StringArgumentType.greedyString`) parsea con `SeedText`, fija la semilla y confirma con `Chat.say`; texto inválido avisa y no cambia nada.
- [ ] **Paso 4:** `.\gradlew build` → pasa. Sin verificar en el juego: que la pantalla abre al entrar y no la cierra el chat.

### Tarea 14: `Worker` — modo, registro y limpieza
**Archivos:** modificar `Worker.java`.
**Consume:** todo lo anterior.

- [ ] **Paso 1: ajustes vigentes.** Record privado `Settings(GenMode mode, long seed)` y `static Settings current()` (semilla 0 si `MEZCLA`; en `SEMILLA` sin semilla guardada no se arranca: `auto()` avisa y sale).
- [ ] **Paso 2: `fillOne` por modo.** En `SEMILLA`: `SeedTerrain.chunk(store.world, x, z, SeedWorldgen.forSeed(seed, store.world), sampler.around(x, z))`; en `MEZCLA`: como hoy. En ambos, si `store.write` da true: `ledger.add(ChunkPos.asLong(x, z))`.
- [ ] **Paso 3: registro.** Campo `Ledger ledger` cargado al empezar una pasada (`SeedStore.loadLedger`, o `new Ledger(mode, seed)` si no hay); `SeedStore.saveLedger` al terminar cada lote y al final de la pasada (también en error).
- [ ] **Paso 4: limpieza previa.** `auto()` ejecuta antes de `follow` un método `regen(store, settings)`: si `Regen.decide(mode, seed, ledger) == CLEAN`, avisa por chat con el número de chunks, ordena `ledger.chunks()` del más cercano al jugador al más lejano, los recorre por lotes con `batch(store, lote, this::clearOne)` (`clearOne` ya solo borra `FAKE`), muestra el avance, y al terminar `ledger.clear(mode, seed)` y guarda. Parar con `stop` deja el registro como estaba (la limpieza se reanuda en la siguiente pasada).
- [ ] **Paso 5: cambio de ajustes en caliente.** En cada vuelta de `follow`, si `Settings.current()` difiere de las del inicio → `why = StopReason.SETTINGS_CHANGED`; `AutoStarter` la reinicia solo (es reiniciable) y la nueva pasada limpia primero.
- [ ] **Paso 6:** `.\gradlew build` → pasa.

### Tarea 15: documentación y cierre
**Archivos:** `docs/ARQUITECTURA.md`, `PENDIENTES.md`, `CONTRIBUIR.md`, `README.md`.

- [ ] **Paso 1:** `ARQUITECTURA.md`: añadir las clases nuevas al mapa y una sección "Modo SEMILLA" (carga de worldgen, marcador de esponja mojada, registro y limpieza).
- [ ] **Paso 2:** `README.md`: documentar `generacion`, `/marfalso semilla` y el límite (solo multijugador, cuevas/estructuras fuera).
- [ ] **Paso 3:** `PENDIENTES.md`, casillas nuevas **sin verificar en el juego**: (a) con Terralith y BOP instalados, `SeedWorldgen` arma el generador y las alturas se parecen a las del servidor; (b) TerraBlender/Lithostitched se aplican en el cliente (si no: pasar al plan C del diseño); (c) el diálogo abre al entrar sin semilla; (d) cambiar `generacion` o la semilla limpia solo lo falso y reinicia; (e) lo escrito por versiones anteriores se limpia con `/marfalso limpiar <radio>`; (f) rendimiento con `hilos` 1, 4 y 8.
- [ ] **Paso 4:** `.\gradlew build pitest` → `BUILD SUCCESSFUL`, umbral PIT ≥ 90 %. Cada sobreviviente nuevo se justifica por escrito en `CONTRIBUIR.md` (no se excluye).
- [ ] **Paso 5:** informar al usuario con el resultado real de ese comando y la lista de lo que queda sin verificar en el juego.
