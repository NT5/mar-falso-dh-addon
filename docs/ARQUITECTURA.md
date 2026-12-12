# Arquitectura

## En una frase
Lee de la base de Distant Horizons (DH) qué chunks están vacíos, inventa chunks que continúan el terreno real vecino
y se los entrega a DH para que los dibuje.

## Mapa del código

```
src/main/java/marfalso/
  MarFalso.java        arranque del mod: registra config, comandos y el "tick" que abre la pantalla
  MarFalsoConfig.java  opciones (Fzzy Config): radio, pausa, lote, verbose
  Commands.java        /marfalso ... (solo traduce comandos a llamadas a Worker)
  Worker.java          hilo en segundo plano: recorre chunks, decide, escribe. Modo auto y pasadas manuales
  DhStore.java         lee y escribe en DH (API de Distant Horizons)
  Sampler.java         busca terreno real alrededor de un chunk vacio (8 direcciones)
  ChunkFactory.java    construye el LevelChunk que se le entrega a DH
  Chat.java            mensajes al jugador y a la consola
  core/                logica pura, SIN Minecraft: se prueba con JUnit
    Ring.java            chunks entre dos radios, ordenados del mas cercano al mas lejano
    ViewCone.java        cono de vision de 120 grados (para el modo auto)
    FakeDetector.java    distingue una columna vacia, inventada (FAKE) o real (REAL)
    TerrainBlend.java    altura y bloque de una columna a partir de muestras vecinas
    Limits.java          rangos de las opciones y radio seguro
    Layer.java, Column.java   tipos de datos
src/test/java/marfalso/core/   una clase de prueba por clase de core/
```

## Flujo del modo automático (`/marfalso auto`)

```
Worker.follow (hilo propio, en bucle)
 ├─ lee jugador, posicion y mirada      (Minecraft)
 ├─ Ring.offsets(SAFE_RADIUS, radio)    chunks candidatos, de cerca a lejos
 ├─ ViewCone.visible                    solo los que mira el jugador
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
- **Nunca se escribe terreno real.** Dentro de `Limits.SAFE_RADIUS` (14 chunks) el servidor manda el terreno, y
  fuera de él solo se escribe si la columna está `EMPTY`.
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
Están en [`PENDIENTES.md`](../PENDIENTES.md): que DH conserve la esponja marcadora, que el terreno real reemplace al
falso al visitar la zona, y el acantilado blanco junto al agua.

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
