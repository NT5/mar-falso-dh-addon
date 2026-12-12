# Hilos configurables y modo automático al entrar: diseño corto

Aprobado por el usuario el 2026-12-11 (hilos); las dos peticiones siguientes (por qué se detiene el modo
automático; activarlo desde las opciones y avisar al entrar) se agregaron en la misma conversación.

## Para qué
Generar el mar falso más rápido, y que el modo automático no dependa de que el jugador recuerde escribir
`/marfalso auto` en cada servidor.

## Metas
- Opción `hilos` (1 a 8, por defecto **1** = comportamiento actual): los chunks de cada lote se reparten entre N hilos.
- Opción `automatico` (por defecto desactivada): el modo automático arranca solo al estar en el Overworld con DH listo.
- Si al entrar a un servidor el modo automático **no** va a correr, se avisa una vez (con el motivo).
- Cada parada del modo automático dice **por qué** se detuvo.

## No son metas
Pipeline continuo con colas; paralelizar la elección de chunks (sigue en un hilo, para seguir la mirada); cambiar el
tope de 60000 escrituras; reintentar solo tras un error.

## Por qué se detiene hoy el modo automático (leído en `Worker.follow`)
| Causa | Hoy | Con este cambio |
|---|---|---|
| `/marfalso parar` | se detiene | `USER`: no se reinicia solo en esa sesión |
| 60000 escrituras (`MAX_WRITES`) | se detiene sin decir por qué | `CAP`: lo dice; no se reinicia solo |
| cambio de mundo o dimensión (`worldChanged`) | se detiene sin decir por qué; hay que escribir el comando otra vez | `WORLD_CHANGED`: se reinicia solo al volver a un Overworld con DH, si `automatico` está activo |
| el jugador deja de existir (`player == null`) | idem | `NO_PLAYER`: igual que el anterior |
| cualquier excepción | mensaje `Error, me detengo` | `ERROR`: no se reinicia solo (repetiría el mismo fallo) |

## Enfoques considerados
1. **Repartir cada lote entre N hilos (elegido).** Conserva el seguimiento de la mirada y la lógica actual; el cuello
   de botella son las lecturas bloqueantes de DH, que sí se solapan.
2. Pool con tarea por chunk y robo de trabajo: mejor balance, pero obliga a `ThreadLocal` para el `Sampler` y la
   caché de DH. Lo ganado no compensa mientras los chunks de un lote cuesten parecido.
3. Pipeline productor/consumidor: rompe el seguimiento de la mirada por lotes.

## Diseño
- `core/Partition.split(items, n)`: reparto por turnos (el chunk i va al hilo i mod n), conserva el orden de cercano a
  lejano dentro de cada hilo. Devuelve `min(n, tamaño)` listas no vacías.
- Cada hilo ("ranura") tiene su propio `Sampler` y su propia caché de DH (`DhStore.fork()`); la caché de DH no se
  comparte porque no se sabe si tolera varios hilos. `forget()` limpia todas las ranuras.
- `pausa` se aplica **por hilo** (N hilos escriben N veces más rápido); queda documentado.
- Se aplica al modo `auto` y a las pasadas manuales (`<radio>`, `limpiar`).
- `core/StopReason`: `USER, CAP, WORLD_CHANGED, NO_PLAYER, ERROR`, con `restartable()` (solo `WORLD_CHANGED` y
  `NO_PLAYER`) y el texto que se muestra.
- `core/AutoPolicy.decide(enabled, running, dhReady, lastStop, notified, waited)` → `NONE | START | NOTIFY_INACTIVE |
  NOTIFY_NO_DH`. Es la única lógica del supervisor y vive en `core` para probarla sin Minecraft.
- `AutoStarter` (pegamento): cada 2 s (40 ticks) arma las entradas, llama a `AutoPolicy` y actúa. Se reinicia con
  `ClientPlayerNetworkEvent.LoggingIn`. Espera hasta 30 s a que DH esté listo antes de avisar que no lo está.
- `Limits`: `THREADS_MIN = 1`, `THREADS_MAX = 8`, `THREADS_DEFAULT = 1`.

## Riesgos sin comprobar (solo se ven en el juego)
- Que DH tolere lecturas concurrentes desde varios hilos con cachés separadas.
- Que `ClientPlayerNetworkEvent.LoggingIn` llegue antes de que DH cargue el nivel (por eso se espera y se reintenta).
- La mejora real de velocidad con `hilos > 1`: hay que medir (chunks por minuto con `verbose`).

## A criterio de quien programe
Nombres internos, texto exacto de los avisos, y el intervalo de comprobación del supervisor.
