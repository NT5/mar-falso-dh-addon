# Arquitectura

## En una frase
Lee de la base de Distant Horizons (DH) qué chunks están vacíos, inventa chunks que continúan el terreno real vecino
y se los entrega a DH para que los dibuje.

## Mapa del código

```
src/main/java/marfalso/
  MarFalso.java        arranque del mod: registra config, comandos y el "tick" que abre la pantalla
  MarFalsoConfig.java  opciones (Fzzy Config): radio, pausa, lote, hilos, automatico, terrenoAlto, pausaEnCueva, verbose, generacion, rejilla
  Commands.java        /marfalso ... (solo traduce comandos a llamadas a Worker)
  Worker.java          hilo en segundo plano: recorre chunks, decide, escribe. Modo auto y pasadas manuales
  AutoStarter.java     supervisor: cada 2 s decide (con core/AutoPolicy) si arrancar solo el modo auto o avisar
  DhStore.java         lee y escribe en DH (API de Distant Horizons)
  Sampler.java         busca terreno real alrededor de un chunk vacio (8 direcciones)
  ChunkFactory.java    construye el LevelChunk que se le entrega a DH
  SeedWorldgen.java    arma el worldgen desde los jars y da altura y bioma (modo SEMILLA)
  ColumnDensity.java   densidad que guarda la parte 2D por columna (modo SEMILLA)
  SeedTerrain.java     LevelChunk a partir de la semilla
  SeedStore.java       semilla y registro de chunks por servidor (config/marfalso/)
  SeedScreen.java      dialogo que pide la semilla
  Chat.java            mensajes al jugador y a la consola
  core/                logica pura, SIN Minecraft: se prueba con JUnit
    Ring.java            chunks entre dos radios, ordenados del mas cercano al mas lejano
    Sections             un lote toma secciones de DH enteras (4x4 chunks)
    ViewCone.java        cono de vision de 120 grados (para el modo auto)
    FakeDetector.java    distingue una columna vacia, inventada (FAKE) o real (REAL)
    TerrainBlend.java    altura y bloque de una columna a partir de muestras vecinas
    Limits.java          rangos de las opciones y radio seguro
    BatchRunner.java     reparte un lote entre N hilos y espera (con Partition)
    Partition.java       reparto por turnos de una lista en N partes
    StopReason.java      por que paro el modo auto y si puede reiniciarse solo
    AutoPolicy.java      decide: nada, arrancar, avisar inactivo o avisar sin DH
    SeedText, GenMode, SeedBlend, Bilinear, Surface, ServerKey, SeedGrid, HeightCache   modo SEMILLA
    Timings              tiempo por fase, para verbose
    Expiry               plazo para renovar datos guardados
    CavePause            el modo auto espera si no llega luz del cielo
    ColumnSurface        suelo de una columna de ruido, de arriba abajo
    Ledger, Regen        registro de lo escrito y cuando hay que borrarlo
    Layer.java, Column.java   tipos de datos
src/test/java/marfalso/core/   una clase de prueba por clase de core/
```

## Flujo del modo automático (`/marfalso auto`)

```
Worker.follow (hilo propio, en bucle)
 ├─ lee jugador, posicion y mirada      (Minecraft)
 ├─ CavePause.pause                     sin luz del cielo (pausaEnCueva) espera 500 ms
 ├─ Ring.offsets(interior, radio)     chunks candidatos, de cerca a lejos
 ├─ Sections.pick + ViewCone.visible     secciones enteras de lo que mira el jugador
 └─ por cada chunk, fillOne:
      DhStore.read            -> capas de la columna central   (DH)
      FakeDetector.classify   -> EMPTY | FAKE | REAL
      si EMPTY:
        Sampler.around        -> muestras del terreno real vecino
        ChunkFactory.terrain  -> TerrainBlend.column por cada una de las 16x16 columnas
        DhStore.write         -> overwriteChunkDataAsync (DH) + pausa
```
`limpiar` es el mismo recorrido, pero sobre chunks clasificados `FAKE`, que reemplaza por un chunk vacío.

## Ideas que sostienen el diseño
- **Nunca se escribe terreno real.** El radio interior es la distancia de visión efectiva, como mucho
  `Limits.SAFE_RADIUS` (14 chunks): un radio fijo mayor que la visión dejaba un anillo vacío. Más allá solo se
  escribe si el chunk no está cargado y la columna está `EMPTY`.
- **Lo inventado se reconoce a sí mismo.** Cada columna falsa lleva una esponja en y=48 (`FakeDetector.FLOOR`) sin
  nada debajo. Así `limpiar` la distingue de un océano real, que baja hasta la roca. El mar de versiones viejas
  (solo agua y arena desde y=48) también se reconoce.
- **El terreno se mezcla por distancia inversa** a las muestras reales (hasta 24 chunks) y se hunde hacia el fondo
  marino conforme se aleja.
- **El hilo del juego nunca espera a DH.** Las lecturas de DH bloquean, así que viven en el hilo del `Worker`;
  los mensajes al jugador vuelven al hilo del juego con `Minecraft.execute`.
- **El comando no abre la pantalla de ajustes directamente**: levanta una bandera y un evento de tick la abre,
  porque el chat cierra cualquier pantalla abierta en el mismo tick.

## Decisiones de construcción
- **Gradle + ForgeGradle 6**, mapeos oficiales de Mojang. `jar` termina con `reobfJar`: el juego usa nombres
  ofuscados (`m_91087_`), así que el jar que se instala no es el que sale de compilar.
- **Dependencias `compileOnly`** (DH, Fzzy Config, Kotlin for Forge) desde Modrinth: se compila contra ellas, pero
  en el juego las pone la instancia. `mods.toml` declara a Fzzy como obligatoria.
- **Pruebas solo sobre `core/`**. `Worker`, `DhStore`, `Sampler` y `ChunkFactory` dependen de Minecraft y DH; se
  mantienen delgados y se verifican en el juego.
- **PIT** (mutación) apunta solo a `marfalso.core.*`.

## Riesgos conocidos (sin comprobar en el juego)
Están en [`PENDIENTES.md`](../PENDIENTES.md): que DH conserve la esponja marcadora y el
acantilado blanco junto al agua.

## Metadatos del mod (`mods.toml`)
- **Solo cliente:** `displayTest="IGNORE_SERVER_VERSION"` (el servidor puede no tenerlo), todas las dependencias con
  `side="CLIENT"` y `clientSideOnly="true"` (lo usan Catalogue y similares para mostrar la insignia). Forge no impide
  poner el jar en un servidor dedicado; el mod no se ha probado ahí y no debe instalarse.
- **Dependencias obligatorias:** Forge `[47,48)`, Minecraft `[1.20.1,1.21)`, Distant Horizons `[3.4,)` (se usa su API)
  y Fzzy Config `[0.7,)`. Kotlin for Forge lo trae Fzzy.
- **Versiones y rangos** viven en `gradle.properties` y se inyectan al construir: una sola fuente de verdad.
  La sintaxis de rango es la de Maven (`[a,b)` incluye `a`, excluye `b`).
- **Icono:** `src/main/resources/marfalso.png` (128x128, mar con horizonte en damero y la esponja marcadora).
  `scripts/icono.ps1` lo regenera.

## Tiempos (`verbose`)
Cada lote con chunks generados escribe en el chat su duración y los ms por chunk de altura, bioma, lectura de DH,
relleno de bloques y escritura. Los ms se suman entre hilos; `escribir` no incluye la `pausa` ni el trabajo que DH
hace después en sus propios hilos.

## Hilos y modo automático al entrar
- **Hilos (`hilos`, 1 a 8).** El hilo `marfalso` sigue eligiendo cada lote (para seguir la mirada). `BatchRunner`
  reparte las secciones del lote (no los chunks sueltos) entre N ranuras, cada una a la que menos lleve, y espera a que todas terminen. Asi cada seccion la carga un solo hilo (`Sections`; DH carga 4x4 chunks por lectura fuera de cache). Cada ranura tiene su propio
  `Sampler` y su propia caché de DH (`DhStore.fork()`): solo comparten las superficies reales ya
  leídas (`ConcurrentHashMap`), que duran toda la pasada (en automático, 60 s): los lotes vecinos buscan casi
  los mismos puntos. No deciden qué se escribe, así que un dato viejo solo afecta a la unión con el terreno falso. `pausa` se aplica por hilo.
  Una excepción en cualquier ranura frena a las demás y detiene la pasada con `StopReason.ERROR`.
- **Por qué se detiene el modo automático** (`StopReason`, y el mensaje de parada lo dice):
  | Razón | Cuándo | ¿Reinicia solo? |
  |---|---|---|
  | `USER` | `/marfalso parar` | no |
  | `CAP` | 60000 escrituras en una pasada | sí (la nueva pasada empieza de cero y se salta lo ya generado) |
  | `WORLD_CHANGED` | otro mundo, servidor o dimensión | sí, al volver al Overworld con DH |
  | `NO_PLAYER` | el jugador deja de existir | sí |
  | `ERROR` | excepción | no (repetiría el fallo) |
- **Arranque automático (`automatico`).** `AutoStarter` cuenta ticks desde `LoggingIn`; cada 40 llama a
  `AutoPolicy.decide(...)` y actúa: arrancar, o avisar **una vez por sesión** que está inactivo (con el motivo).
  Espera hasta 30 s a que DH esté listo antes de avisar que no lo está.

## Modo SEMILLA (experimental, `generacion = SEMILLA`)
- **Worldgen.** `SeedWorldgen` carga los registros desde el paquete vanilla más los jars de todos los mods, toma el
  Overworld (`dimension/overworld.json` si algún mod lo trae, como Terralith; si no, el preset `normal`) y arma un
  `RandomState` con la semilla. Si TerraBlender está instalado se le llama a mano (`LevelUtils.initializeBiomes`),
  porque en el juego solo lo hace al arrancar un servidor. Los modificadores de Lithostitched **no** se aplican.
- **Altura.** La rejilla solo pide multiplos de 4: ahi basta una columna de ruido (`ColumnSurface` sobre
  `ColumnDensity`), no las cuatro que calcula `getBaseHeight`. Al cargar la semilla se comparan 64 columnas con el
  juego y el resultado sale en el chat. Las barreras de piedra de los acuiferos no se cuentan.
- **Chunk.** Altura en una rejilla de 4, 8 o 16 bloques (`rejilla`; `SeedBlend` la funde con el terreno real vecino,
  `Bilinear` rellena); un bioma y bloque de superficie por celda (`Surface`). `HeightCache` evita recalcular los
  puntos que comparten chunks vecinos. El marcador es esponja mojada en y=48.
- **Registro y limpieza.** Cada chunk escrito se anota por servidor (`Ledger`). Si cambia el modo o la semilla
  (`Regen`), la siguiente pasada borra primero lo anotado que siga siendo falso. En un mundo local no se guarda.
- Al rellenar, lo inventado por el otro modo (según el marcador) se reemplaza aunque no esté anotado. Con el mismo
  marcador y otra semilla solo se puede limpiar lo que está en el registro.
- Un cambio de ajustes detiene el modo automático (`SETTINGS_CHANGED`); vuelve solo si `automatico` está encendido.
