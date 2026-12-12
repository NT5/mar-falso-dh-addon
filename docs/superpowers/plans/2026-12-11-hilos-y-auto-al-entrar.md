# Hilos configurables y modo automático al entrar: plan de implementación

> **Para quien ejecute:** usar superpowers:subagent-driven-development (recomendado) o superpowers:executing-plans.
> Los pasos usan casillas `- [ ]`.

**Meta:** repartir cada lote del modo automático entre N hilos configurables, permitir activar el modo automático desde
las opciones, avisar al entrar si estará inactivo, e indicar por qué se detiene.

**Arquitectura:** la lógica de decisión (reparto de lotes, razones de parada, política de arranque) va en `core/`, con
prueba primero y mutación; el pegamento con Minecraft (`Worker`, `DhStore`, `AutoStarter`) se mantiene delgado.

**Tecnología:** Java 17, JUnit 5, PIT, ForgeGradle 6, Fzzy Config.

**Spec:** `docs/superpowers/specs/2026-12-11-hilos-y-auto-al-entrar-design.md`

## Restricciones globales
- `hilos`: 1 a 8, por defecto 1. `automatico`: por defecto `false`. `pausa` se aplica por hilo.
- Nombres oficiales de Mojang. Pruebas primero; ver `CONTRIBUIR.md`. Sin saltar ni falsificar pruebas.
- Comprobación final de cada tarea: `.\gradlew build pitest` en `BUILD SUCCESSFUL`.
- No se comparte la caché de DH entre hilos. No se escribe nunca terreno real (sin cambios en `SAFE_RADIUS`).

## Qué puede morder (Review Focus)
1. Más hilos que chunks en el lote (o lote vacío): no debe haber hilos sin trabajo ni división por cero. → Task 1.
2. `hilos = 1` debe dar exactamente el orden y el resultado de hoy. → Task 1.
3. Una parada manual no debe reiniciarse sola, ni un error repetirse en bucle. → Task 2.
4. DH nunca listo (Nether, DH apagado): un solo aviso, sin spam cada 2 s. → Task 2.
5. Una excepción en un hilo debe detener el lote entero y reportar `ERROR`, sin dejar hilos colgados. → Task 3 (verificación en juego).

## Mapa de archivos
- Crear `core/Partition.java`, `core/StopReason.java`, `core/AutoPolicy.java`; sus pruebas en `src/test/java/marfalso/core/`.
- Modificar `core/Limits.java` (+ `LimitsTest`), `MarFalsoConfig.java`, `DhStore.java` (`fork()`), `Worker.java`,
  `Commands.java`, `MarFalso.java`.
- Crear `AutoStarter.java` (pegamento).
- Docs: `docs/ARQUITECTURA.md`, `docs/DEPURACION.md`, `README.md`.

---

### Task 1: Reparto de lotes y límite de hilos

**Files:** crear `core/Partition.java`, `PartitionTest.java`; modificar `core/Limits.java`, `LimitsTest.java`.

**Produces:** `static <T> List<List<T>> Partition.split(List<T> items, int parts)`;
`Limits.THREADS_MIN = 1, THREADS_MAX = 8, THREADS_DEFAULT = 1`.

- [ ] **Paso 1: pruebas que fallan.** En `PartitionTest` (valores hechos a mano):
  `split([a,b,c,d,e], 2) == [[a,c,e],[b,d]]`; `split([a,b], 5) == [[a],[b]]` (nunca listas vacías);
  `split([], 3) == []`; `split([a,b,c], 1) == [[a,b,c]]`; `split(x, 0)` lanza `IllegalArgumentException`.
  En `LimitsTest`: `THREADS_MIN >= 1`, `THREADS_DEFAULT` dentro de `[THREADS_MIN, THREADS_MAX]`.
- [ ] **Paso 2:** `.\gradlew test` → falla por compilación (`Partition`/`THREADS_*` no existen).
- [ ] **Paso 3:** implementar `Partition.split` (el elemento i va a la lista `i % min(parts, size)`; conserva el orden)
  y las tres constantes. Los mutantes de PIT sobre `split` deben morir; si sobrevive alguno, falta una prueba.
- [ ] **Paso 4:** `.\gradlew build pitest` → `BUILD SUCCESSFUL`.
- [ ] **Paso 5:** commit "Reparto de lotes entre hilos".

### Task 2: Razones de parada y política de arranque

**Files:** crear `core/StopReason.java`, `core/AutoPolicy.java`, `StopReasonTest.java`, `AutoPolicyTest.java`.

**Produces:**
```java
enum StopReason { USER, CAP, WORLD_CHANGED, NO_PLAYER, ERROR;
                  boolean restartable();  // solo WORLD_CHANGED y NO_PLAYER
                  String text(); }        // frase corta para el jugador
enum AutoPolicy.Action { NONE, START, NOTIFY_INACTIVE, NOTIFY_NO_DH }
static Action AutoPolicy.decide(boolean enabled, boolean running, boolean dhReady,
                                StopReason lastStop /* null = ninguna */, boolean notified, boolean waitedLongEnough)
```

- [ ] **Paso 1: pruebas que fallan.** `StopReasonTest`: `restartable()` es true solo para `WORLD_CHANGED` y `NO_PLAYER`
  (una aserción por valor). `AutoPolicyTest` (tabla con resultados literales):
  | enabled | running | dhReady | lastStop | notified | waited | esperado |
  |---|---|---|---|---|---|---|
  | t | t | t | null | f | f | NONE |
  | t | f | t | null | f | f | START |
  | t | f | t | WORLD_CHANGED | f | f | START |
  | t | f | t | USER | f | f | NONE |
  | t | f | t | CAP | f | f | NONE |
  | t | f | t | ERROR | f | f | NONE |
  | f | f | t | null | f | f | NOTIFY_INACTIVE |
  | f | f | t | null | t | f | NONE |
  | f | f | t | USER | f | f | NONE |
  | t | f | f | null | f | f | NONE |
  | t | f | f | null | f | t | NOTIFY_NO_DH |
  | t | f | f | null | t | t | NONE |
  | f | f | f | null | f | t | NOTIFY_NO_DH |
- [ ] **Paso 2:** `.\gradlew test` → falla por compilación.
- [ ] **Paso 3:** implementar ambos tipos; `decide` es una cadena de `if` en el orden de la tabla; los textos de
  `StopReason.text()` explican la causa en una frase (sin probar el texto exacto).
- [ ] **Paso 4:** `.\gradlew build pitest` → `BUILD SUCCESSFUL`, sin sobrevivientes nuevos sin justificar.
- [ ] **Paso 5:** commit "Razones de parada y politica de arranque del modo automatico".

### Task 3: Opciones y ejecución en paralelo en `Worker`

**Files:** modificar `MarFalsoConfig.java`, `DhStore.java`, `Worker.java`, `Commands.java`.

**Consumes:** `Partition.split`, `Limits.THREADS_*`, `StopReason`.
**Produces:** `MarFalsoConfig.INSTANCE.hilos` (`ValidatedInt`, default/max/min de `Limits`) y `.automatico`
(`ValidatedBoolean`, `false`); `DhStore.fork()` (misma capa y mundo, caché de DH nueva); `Worker.isRunning()`;
`Worker.lastStop()` (`StopReason` o `null`); `Worker.clearLastStop()`; `Worker.stop()` fija `USER`.

- [ ] **Paso 1:** agregar las dos opciones a `MarFalsoConfig`.
- [ ] **Paso 2:** `DhStore.fork()`; `forget()` sigue limpiando solo su caché.
- [ ] **Paso 3:** en `Worker`, ejecutar cada lote así: `Partition.split(chunks, hilos)` → una tarea por lista, cada una
  con su ranura (`DhStore` bifurcado + `Sampler` propio, reutilizadas entre lotes y recreadas si cambia `hilos`) en un
  pool de hilos daemon; esperar a todas (`invokeAll`). Cada tarea revisa `stop` entre chunks. Sumar `{generados,
  fallos}`. Una excepción de cualquier tarea detiene el lote y fija `ERROR`. Aplicar a `follow` y a `sweep`.
- [ ] **Paso 4:** al terminar `follow`, fijar `lastStop` según la causa (`stop` → `USER`; 60000 → `CAP`;
  `worldChanged` → `WORLD_CHANGED`; sin jugador → `NO_PLAYER`; excepción → `ERROR`) y decirlo con `StopReason.text()`.
- [ ] **Paso 5:** `.\gradlew build pitest` → `BUILD SUCCESSFUL`. Con `hilos = 1` el recorrido y los resultados son los de
  antes (misma lista, mismo orden).
- [ ] **Paso 6:** commit "Hilos configurables y razon de parada en el Worker".

### Task 4: `AutoStarter` y avisos al entrar

**Files:** crear `AutoStarter.java`; modificar `MarFalso.java`.

**Consumes:** `AutoPolicy.decide`, `Worker.isRunning/lastStop/clearLastStop/auto`, `DhStore.overworldReady()` (nuevo,
estático, sin crear caché), `MarFalsoConfig.INSTANCE.automatico`.

- [ ] **Paso 1:** `AutoStarter.onLogin()` reinicia `notified`, el contador de espera y `worker.clearLastStop()`;
  `AutoStarter.tick()` corre cada 40 ticks y actúa según la `Action`: `START` → `worker.auto()`;
  `NOTIFY_INACTIVE` → aviso con cómo activarlo (ajustes o `/marfalso auto`); `NOTIFY_NO_DH` → aviso de que no se
  está en el Overworld o DH no cargó; ambos marcan `notified`. `waitedLongEnough` = 30 s desde el login.
- [ ] **Paso 2:** en `MarFalso`, registrar `ClientPlayerNetworkEvent.LoggingIn` → `onLogin()` y llamar a `tick()` desde el
  evento de tick que ya existe.
- [ ] **Paso 3:** `.\gradlew build pitest` → `BUILD SUCCESSFUL`.
- [ ] **Paso 4:** commit "Modo automatico al entrar y aviso si esta inactivo".

### Task 5: Documentación, instalación y medición

- [ ] **Paso 1:** actualizar `docs/ARQUITECTURA.md` (hilos, supervisor), `docs/DEPURACION.md` (tabla de razones de
  parada y mensajes nuevos) y `README.md` (opciones `hilos` y `automatico`).
- [ ] **Paso 2:** `.\gradlew clean build pitest`; con el juego cerrado `.\scripts\install.ps1`.
- [ ] **Paso 3 (en el juego, lo hace quien juega):** con `verbose` activo medir chunks por minuto con `hilos` 1, 2, 4 y 8
  y anotar el resultado y cualquier fallo de DH en `PENDIENTES.md`.
- [ ] **Paso 4:** commit "Documenta hilos y modo automatico al entrar".

## Autorrevisión
- Cobertura: hilos (T1, T3), `automatico` (T3, T4), aviso al entrar (T2, T4), razones de parada (T2, T3).
- Firmas coherentes entre tareas (`Partition.split`, `StopReason`, `AutoPolicy.decide`, `Worker.*`).
- Lo que no se prueba solo: tareas 3 y 4 (pegamento con Minecraft y DH); se verifican en el juego (T5, paso 3).
