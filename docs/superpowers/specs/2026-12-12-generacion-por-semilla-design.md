# Generación por semilla (modo `SEMILLA`) — diseño

Estado: **pendiente de aprobación**. Fecha: 2026-12-12. Tamaño: proyecto.

## Intención
Hoy, donde DH no tiene datos, el mod continúa el terreno real vecino y lo hunde hacia el mar (`TerrainBlend`). Lejos
del terreno visitado eso termina en mar plano: un parche visual. Se quiere un segundo modo que use la **semilla del
mundo** para que el horizonte tenga relieve y biomas parecidos a los que habrá al llegar, **incluido el worldgen de
Terralith y Biomes O' Plenty** que usa el servidor.

Es una función experimental. El primer modo (`MEZCLA`, el actual) se queda y sigue siendo el predeterminado.

## Qué se pidió (palabras del usuario)
- Solo para servidores multijugador; la semilla se la pregunta al jugador antes de generar.
- Basta con que se vea creíble (no tiene que coincidir bloque a bloque).
- Compatible con Terralith y Biomes O' Plenty (instancia: BiomesOPlenty 18.0.0.592, TerraBlender 3.0.1.10,
  Terralith 2.5.4, Lithostitched 1.4.4; todos jars en `mods/`).
- Enfoque B (generador real con datos de los mods), completo y sin spike previo.
- La semilla se pregunta en un **cuadro de diálogo al entrar al mundo** si no se encuentra.
- Si cambia el modo de generación, hay que **limpiar todo lo generado en el otro modo**.

## Metas
1. Opción `generacion` = `MEZCLA` | `SEMILLA`.
2. En `SEMILLA`, cada columna vacía sale con altura y bioma calculados desde la semilla con las reglas de ruido
   cargadas de los jars (vanilla + Terralith + BOP/TerraBlender).
3. Cerca del terreno real se funde con él, sin costura.
4. Diálogo de semilla al entrar; la semilla se recuerda por servidor.
5. Cambiar de modo o de semilla borra solo lo que el mod generó antes, nunca terreno real.

## No metas
- Cuevas, minas, estructuras, árboles, vegetación, minerales.
- Singleplayer (DH ya genera ahí).
- Coincidencia exacta bloque a bloque con el servidor.
- Dimensiones distintas del Overworld.
- Servidor dedicado (el mod sigue siendo solo cliente).

## Anti-metas (sería un fracaso aunque "funcione")
- Escribir sobre terreno real o sobre columnas que no se reconocen como falsas.
- Dejar mezcladas columnas de dos modos o de dos semillas sin avisar.
- Bloquear el hilo del juego (la carga de datos y el cálculo van en el hilo del `Worker`).
- Arrancar con una semilla adivinada: sin semilla no se genera nada.

## Restricciones
- Forge 47 / MC 1.20.1, nombres oficiales de Mojang. DH 3.4+, Fzzy Config 0.7+.
- `core/` sin Minecraft, con TDD y PIT (CLAUDE.md). Lo que toca Minecraft/DH queda delgado y se verifica en el juego.
- El cliente 1.20.1 **no** recibe `noise_settings`, `density_function` ni `noise` del servidor: hay que cargarlos
  de los jars locales. Si el servidor usa una versión distinta de Terralith/BOP, el resultado diverge (aceptado).

## Enfoques considerados
| | Qué es | Contra |
|---|---|---|
| A | Solo vanilla desde la semilla, registros integrados | No cumple lo de Terralith/BOP |
| **B (elegido)** | Cargar datos de worldgen de los jars, armar `RandomState` y `NoiseBasedChunkGenerator`, pedir altura y bioma por columna | TerraBlender y Lithostitched modifican el worldgen con mixins; en el cliente puede no aplicarse igual (sin verificar) |
| C | Como B, pero leyendo una carpeta de datapack que indique el jugador | Más pasos para el usuario; queda como plan de respaldo si B falla |

El usuario eligió B, sin spike. El riesgo de B se atiende así: la primera tarea del plan es el cargador de datos, y
si no puede reconstruir el generador se **detiene el modo con un mensaje claro** (no genera nada, no cae a mar).

## Diseño

### Piezas nuevas
Todas las clases de Minecraft quedan delgadas; la lógica con reglas va en `core/`.

**`core/` (con pruebas, valores calculados a mano):**
- `SeedText`: texto del jugador → `long`, como vanilla (un número tal cual; cualquier otro texto, su `hashCode`;
  vacío = no hay semilla).
- `GenMode` (`MEZCLA`, `SEMILLA`).
- `Ledger`: registro de chunks escritos por modo y semilla (ver "Limpieza"), con su (de)serialización a `long[]`.
- `Regen`: dado (modo, semilla) actuales y los del registro, decide `NADA` o `LIMPIAR_Y_EMPEZAR`.
- `SeedBlend`: mezcla la altura de la semilla con la del terreno real vecino según la distancia (cerca = real,
  a partir de `REACH_CHUNKS` = semilla pura). Reutiliza la ponderación de `TerrainBlend`.
- `Layer.Kind` gana `WET_SPONGE`; `FakeDetector` lo trata igual que `SPONGE` (ambos son marcador).
- `AutoPolicy` gana un caso: modo `SEMILLA` sin semilla → `AVISAR_SIN_SEMILLA` (no arranca).

**Con Minecraft (se verifica en el juego):**
- `SeedWorldgen`: carga de los jars los datos de worldgen necesarios y construye `RandomState` +
  `NoiseBasedChunkGenerator` con la semilla. Se crea una vez por semilla, en el hilo del `Worker`. Expone
  `Column at(int blockX, int blockZ)` → altura de superficie y bioma.
- `SeedTerrain`: usa `SeedWorldgen` para rellenar un `LevelChunk` (como `ChunkFactory.terrain`, pero con la
  altura y el bloque de superficie de la semilla). Bloque de superficie por bioma con una tabla corta por etiquetas
  (playa/desierto → arena, nevado → nieve, badlands → terracota, océano → grava/arena, resto → hierba) y reserva
  por defecto para biomas de mods desconocidos. La tabla es el único sitio donde se enumeran biomas.
- `SeedStore`: guarda la semilla por servidor en un JSON junto a la config.
- `SeedScreen`: pantalla con un campo de texto, "Aceptar" y "Cancelar".

### Marcador
`MEZCLA` conserva la esponja en y=48. `SEMILLA` usa **esponja mojada** en y=48. Las dos significan "inventado" para
`limpiar`; la diferencia es solo informativa y ayuda al diagnóstico.

### Altura: muestreo
`getBaseHeight` por cada una de las 256 columnas puede ser caro. Decisión provisional: muestrear una rejilla de
4×4 bloques y rellenar entre puntos por interpolación bilineal. El constructor puede ajustarlo si mide otra cosa
(se verifica con `verbose`).

### Diálogo de la semilla
1. Al entrar (`LoggingIn`), `AutoStarter` ya cuenta ticks. Si el modo es `SEMILLA` y `SeedStore` no tiene semilla
   para este servidor, levanta una bandera (igual que `/marfalso`: el chat/entrada cierra pantallas abiertas en el
   mismo tick, ver `ARQUITECTURA.md`) y un evento de tick abre `SeedScreen`.
2. **Aceptar** con texto válido: se guarda y el modo automático arranca solo (si `automatico`).
3. **Cancelar** o texto vacío: no se genera nada; se avisa en el chat **una vez por sesión** y `/marfalso semilla`
   la vuelve a pedir.
4. `/marfalso semilla [texto]`: sin argumento abre el diálogo; con argumento la fija. Si la semilla cambió, dispara
   la limpieza (abajo).
5. Cambiar `generacion` en la pantalla de Fzzy también dispara la comprobación.

### Limpieza al cambiar de modo o de semilla
**Qué se guarda:** por servidor, un archivo con el modo, la semilla y la lista de chunks que el mod escribió
(`long` empaquetado por chunk; ≈ 8 bytes por chunk, unos cientos de KB con 60 000 chunks). Se actualiza al terminar
cada lote y al parar.

**Cuándo:** `Regen` compara (modo, semilla) actuales con los del archivo.
- Iguales, o archivo inexistente: nada.
- Distintos: `LIMPIAR_Y_EMPEZAR`. Se **detiene** el modo automático, se recorre la lista (cerca del jugador
  primero), y por cada chunk se lee con DH: si `FakeDetector` dice `FAKE` se reemplaza por un chunk vacío; si dice
  `REAL` (el jugador lo visitó y DH ya lo reemplazó) o `EMPTY`, no se toca. Al terminar se vacía la lista, se anota
  el modo y la semilla nuevos y el modo automático arranca de nuevo.

Es el mismo recorrido que `limpiar`, con otra fuente de chunks. Mientras limpia, el chat muestra el avance.

**Límite conocido:** lo escrito por versiones anteriores del mod (antes de este registro) no está en la lista. Para
eso queda `/marfalso limpiar <radio>`, que sigue existiendo y reconoce ambos marcadores. Se dirá en el mensaje de
la primera limpieza.

### Fallos y mensajes
- No se pueden cargar los datos de los jars o el generador falla: `StopReason.ERROR` con el motivo en el chat;
  no se escribe nada.
- Semilla guardada pero modo `SEMILLA` desactivado: se ignora.
- Mundo o dimensión cambian mientras limpia: se detiene y se reanuda al volver (el registro conserva lo pendiente).

## Pruebas
- **JUnit/PIT (`core/`)**: `SeedText` (número, texto, negativo, vacío, espacios), `Ledger` (ida y vuelta,
  duplicados, vaciar), `Regen` (todas las combinaciones modo×semilla×archivo), `SeedBlend` (cerca, a mitad, lejos,
  sin muestras), `FakeDetector` con `WET_SPONGE`, `AutoPolicy` con y sin semilla. Los sobrevivientes de PIT se
  justifican en `CONTRIBUIR.md`.
- **En el juego (sin verificar hasta entonces)**: que el generador se construye con Terralith y BOP, que la altura
  y los biomas se parecen a lo que hay al llegar, que el diálogo abre, que cambiar de modo limpia solo lo falso,
  rendimiento con `hilos` > 1. Se añaden a `PENDIENTES.md`.

## Decisiones mías (revisar)
1. `MEZCLA` sigue siendo el predeterminado; `SEMILLA` es opt-in.
2. Semilla por servidor en un JSON propio, no en la config de Fzzy (un solo valor no sirve para varios servidores).
3. Registro de chunks escritos para limpiar con exactitud, en vez de limpiar un radio fijo.
4. Esponja mojada como marcador del modo `SEMILLA`.
5. Rejilla de 4×4 con interpolación para la altura.
6. Tabla corta de bloques de superficie por etiquetas, con reserva por defecto.
7. Cancelar el diálogo no genera nada (no hay semilla por defecto).

## Queda para quien construya
Cómo exactamente se cargan los datos de los jars (el cargador de recursos de Forge o un `PackRepository` propio),
el orden de carga de TerraBlender/Lithostitched y qué mixins hacen falta para que apliquen en el cliente, la
estructura de hilos del `SeedWorldgen`, y los textos de los mensajes.
