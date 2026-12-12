# Playbook de depuración

**Regla de oro: ningún cambio sin una hipótesis que pueda fallar.** Si no puedes decir "creo que es X, y si lo es,
entonces veré Y en el log", todavía no toca editar código; toca juntar evidencia.

## 1. Protocolo (siempre en este orden)

1. **Describe el síntoma exacto.** Qué hiciste, qué esperabas, qué pasó. Copia el mensaje o la línea del log tal cual.
   "No funciona" no es un síntoma.
2. **Ubica la capa** con la tabla de la sección 2. Cada capa tiene su propia evidencia.
3. **Reúne evidencia antes de tocar nada.** Lee el *primer* error (no el último: los demás suelen ser consecuencias)
   y la primera línea de la traza que sea de `marfalso.*`.
4. **Escribe la hipótesis** en una frase, con su predicción: *"Si X es la causa, entonces el comando Z mostrará Y."*
   Ejecuta Z. Si la predicción falla, la hipótesis murió: descártala, no la "arregles".
5. **Si el fallo es lógica de `core/`, escribe primero una prueba que falle** con la entrada que lo reproduce.
   Esa prueba es la prueba de que entendiste el error, y se queda como protección.
6. **Un cambio a la vez**, el mínimo que explique la evidencia. Nunca dos cambios "por si acaso".
7. **Verifica con la misma reproducción del paso 1**, más `.\gradlew build pitest`.
8. **Tres intentos fallidos = para.** Nombra la suposición que podría estar mal y consigue el dato que la confirme
   (un log nuevo, un `javap`, una prueba). Si el dato solo existe en el juego, pídeselo a quien lo juega.

Prohibido: cambiar versiones, borrar cachés o reinstalar "a ver si así" sin una hipótesis que lo justifique.

## 2. ¿En qué capa está?

| Cuándo aparece | Capa | Dónde mirar |
|---|---|---|
| `.\gradlew ...` falla | construcción | salida de Gradle con `--stacktrace`; §3 |
| El juego no abre o el mod no aparece en la lista | carga | `logs/latest.log` de la instancia; §4 |
| Crash o `NoSuchMethodError` / `NoSuchFieldError` | enlace con Minecraft | `crash-reports/` y `latest.log`; §4 |
| El mod carga pero un comando no hace lo esperado | pegamento (`Commands`, `Worker`) | mensajes `[MarFalso]` en el chat y `[marfalso]` en el log; §5 |
| Resultados raros (alturas, clasificación, orden) | lógica de `core/` | una prueba que lo reproduzca; §6 |
| Genera, pero el terreno se ve mal en el juego | integración con DH | §7 |

Los logs de la instancia están en `%APPDATA%\PrismLauncher\instances\<instancia>\minecraft\logs\latest.log`.
Todo lo que el mod escribe en el chat también se imprime en el log con el prefijo `[marfalso]`, y las excepciones del
`Worker` se imprimen completas (`printStackTrace`).

```powershell
# todo lo del mod, con contexto
Select-String -Path "<instancia>\minecraft\logs\latest.log" -Pattern "marfalso" -Context 0,3
# errores y la causa raiz
Select-String -Path "<instancia>\minecraft\logs\latest.log" -Pattern "Caused by|Exception|ERROR"
```

## 3. Construcción (Gradle)

| Síntoma | Causa probable | Cómo confirmarlo | Arreglo |
|---|---|---|---|
| `Could not find net.minecraftforge:forge:...mapped_official...` | Es un error **secundario**: ForgeGradle no pudo armar Minecraft. La causa real está más arriba, en la traza | `.\gradlew compileJava --stacktrace` y busca el primer `Caused by` | arreglar esa causa (fila siguiente) |
| `ToolchainProvisioningException: Cannot find a Java installation ... languageVersion=17` | No hay JDK 17 y no se puede descargar | confirma que `settings.gradle` tiene el plugin `foojay-resolver-convention` y que hay red | con red, Gradle lo baja solo; sin red, instala un JDK 17 |
| `cannot find symbol` sobre un nombre como `m_91087_` o `f_91074_` | Código con nombres SRG viejos; ahora se usan los oficiales | el símbolo tiene forma `m_<número>_` | usa el nombre oficial (`Minecraft.getInstance()`, `.player`, ...) |
| `Could not find maven.modrinth:...` | La versión en `gradle.properties` no existe en Modrinth | abre `https://api.modrinth.com/maven/maven/modrinth/<proyecto>/maven-metadata.xml` y busca la versión | usa una versión que aparezca ahí |
| `cannot access IntRange` / `class file for kotlin... not found` | Falta Kotlin en el classpath al usar Fzzy | el error nombra una clase `kotlin.*` | mantener `compileOnly kotlin-for-forge` en `build.gradle` |
| `pitest` falla con "mutation score below threshold" | Bajó el porcentaje de mutantes muertos | `build/reports/pitest/index.html`, lista de sobrevivientes | agrega la prueba que falta (CONTRIBUIR.md) |

## 4. Carga y enlace con Minecraft

| Síntoma | Causa probable | Cómo confirmarlo | Arreglo |
|---|---|---|---|
| El mod no aparece; el log dice `Missing or unsupported mandatory dependencies` | Falta Fzzy Config 0.7+ (o la versión de Forge no es 47.x) | busca esa línea en `latest.log`: nombra el mod que falta | instala el mod que nombra |
| El mod no aparece y no hay error | El jar no está en `mods/` | `Get-ChildItem <instancia>\minecraft\mods\mar-falso-dh-addon-*.jar` | `.\scripts\install.ps1` |
| `NoSuchMethodError` / `NoSuchFieldError` con un nombre `m_...` o `f_...` | El jar **no se reofuscó**, o se compiló contra otra versión de Forge | `javap -c -p -cp build\libs\mar-falso-dh-addon-<version>.jar marfalso.Chat` : las llamadas a Minecraft deben verse como `m_91087_`, no `getInstance` | `.\gradlew clean build` y verifica que corrió `reobfJar`; confirma que `forge_version` es el de la instancia |
| `NoSuchMethodError` sobre una clase de `me.fzzyhmstrs` o `com.seibel` | Otra versión de Fzzy o de DH en el juego | compara la versión en `mods/` con `gradle.properties` | alinea las versiones |
| Se instala bien pero `config/marfalso.toml` no existe tras abrir el juego | La config no se registró en Fzzy | `MarFalsoConfig.INSTANCE` se toca en el constructor de `MarFalso`; busca excepciones de `fzzy_config` en el log | revisar el error de Fzzy que aparezca |

Opciones viejas: `config/marfalso-client.toml` ya no se lee (era de la config de Forge anterior). Los ajustes
actuales viven en `config/marfalso.toml`.

## 5. Pegamento: comandos y modo automático

Mensajes que produce el código y qué significan (están en `Worker.java`, `DhStore.java`, `Commands.java`):

| Mensaje | Qué pasó | Qué comprobar |
|---|---|---|
| `Solo funciona en el Overworld con Distant Horizons cargado.` | `DhStore.overworld()` devolvió `null`: ningún nivel de DH coincide con el mundo actual y contiene "overworld" | ¿estás en el Overworld? ¿DH está activado y terminó de cargar el nivel? (`latest.log`, líneas de DH) |
| `Ya hay una pasada en curso. Usa /marfalso parar` | El hilo `marfalso` sigue vivo | `/marfalso parar` y espera el mensaje de detenido |
| `Modo automatico detenido. Chunks generados: N` | El bucle terminó. Razones posibles: tú lo paraste, `N` llegó a 60000 (`MAX_WRITES`), cambiaste de mundo/dimensión, o el jugador dejó de existir | si `N = 60000`, fue el tope; si no, ¿cambiaste de dimensión? |
| `Error, me detengo: ...` | Una excepción no esperada en el `Worker` | la traza completa está en `latest.log`: la primera línea de `marfalso.*` dice dónde |
| `... fallos: K` con `K > 0` | `fillOne`/`clearOne` devolvió -1: DH no pudo leer (`result.success` falso, o un bloque que no es `BlockState`) o la escritura (`overwriteChunkDataAsync`) falló | cuántos y cuándo; si son todos, sospecha de DH (§7); si son pocos, de zonas aún sin cargar |
| `Limpiando/Revisando N chunks...` pero `0 generados` | Todo lo que revisó ya tenía datos (`classify != EMPTY`) o es real | es el comportamiento correcto: no se pisa nada que ya existe |

Con `verbose` activado (pantalla de ajustes) el modo auto muestra el avance: chunks nuevos, revisados, distancia
alcanzada y fallos. Actívalo antes de investigar un comportamiento raro.

`/marfalso` (sin argumentos) no abre la pantalla: levanta `MarFalso.openConfig` y el evento de tick la abre. Si no
abre, comprueba primero que `config/marfalso.toml` exista (la config se registró) antes de sospechar del comando.

## 6. Lógica pura (`core/`)

1. Reproduce con una prueba en el archivo de esa clase (`TerrainBlendTest`, `FakeDetectorTest`, ...), con los
   números de entrada y la salida que **tú** calculas a mano.
2. Corre solo esa clase: `.\gradlew test --tests marfalso.core.TerrainBlendTest`. Debe fallar con el valor equivocado
   que esperabas, no con un error de compilación.
3. Corrige el código mínimo. Todas las pruebas en verde.
4. `.\gradlew pitest`: si el arreglo dejó un mutante vivo, falta otra prueba.

Pistas por clase:
- `Ring`: el orden es por distancia² creciente; incluye ambos extremos (`d >= min²` y `d <= max²`).
- `ViewCone`: `yaw 0` mira a +Z, `yaw 90` a -X. Un error de signo se ve con yaw oblicuos (60°), no con 0° o 90°.
- `FakeDetector`: una columna es falsa si su capa **más baja** empieza en `FLOOR - 8` o más y es solo mar o lleva
  esponja. No asumas que las capas llegan ordenadas.
- `TerrainBlend`: peso `1/d²`, distancia mínima 1, fundido lineal hacia y=48 hasta `REACH_CHUNKS * 16` bloques
  con la opción `terrenoAlto` el tope de hundimiento es 0.3 (`TerrainBlend.maxSink`); apagada es 1, tope de altura 319.

## 7. Integración con DH (solo se ve en el juego)

Aquí no hay prueba automática: hay que **medir** antes de cambiar.

| Síntoma | Hipótesis a descartar, en orden | Cómo medirlo |
|---|---|---|
| Se generan chunks pero no se ven | 1) DH no los dibuja aún (necesita recargar) 2) la escritura falla en silencio | `verbose` activo: ¿"fallos" sube? Revisa el log de DH; muévete y espera la cola de DH |
| `limpiar` no borra nada | La esponja marcadora se perdió en DH y la columna ahora clasifica `REAL` | lee la columna (`DhStore.read`) y mira si hay una capa de esponja en y=48; es el primer riesgo sin comprobar del diseño (`docs/superpowers/specs`) |
| Acantilado blanco cayendo recto al agua | ¿Terreno real o corte del relleno? | compara con el mismo punto en otra zona; ver `PENDIENTES.md` |
| Tirones | Demasiadas escrituras seguidas | sube `pausa`, baja `lote` en los ajustes y compara |
| Terreno falso no se reemplaza al visitar | Pendiente sin verificar | `PENDIENTES.md` |

Si necesitas ver datos que el código no muestra, añade **una** línea temporal con `Chat.show`/`System.out.println`
en el punto exacto de la hipótesis, reproduce, lee y **quítala** antes de terminar.

## 8. Plantilla para anotar una investigación

```
Síntoma:      <mensaje o log exacto>
Capa:         <construcción | carga | pegamento | core | DH>
Evidencia:    <líneas del log / salida de comando>
Hipótesis:    <una frase>      Predicción: <qué veré si es cierta>
Resultado:    <confirmada | descartada, con la salida>
Cambio:       <el mínimo> + <prueba que lo protege>
Verificación: <misma reproducción + gradlew build pitest>
```

## 9. Modo automático que "se para solo" o "no arranca"

Primero lee el mensaje de parada: dice la razón (`StopReason`). Luego:

| Mensaje | Qué pasó | Qué comprobar |
|---|---|---|
| `Modo automatico detenido: lo detuviste con /marfalso parar` | `USER` | no se reinicia solo en esta sesión; `/marfalso auto` |
| `... llego al tope de escrituras de una pasada` | `CAP`: 60000 chunks | normal en pasadas largas; el modo automático arranca otra pasada solo (lo ya generado se salta) |
| `... cambiaste de mundo o dimension` / `saliste del mundo` | `WORLD_CHANGED` / `NO_PLAYER` | con `automatico` activo reinicia solo al estar en el Overworld con DH |
| `Error, me detengo: ...` | `ERROR` | no reinicia solo; la traza completa está en `latest.log` (primera línea de `marfalso.*`) |
| `Modo automatico inactivo. Activalo en los ajustes...` | `automatico` apagado al entrar | actívalo en `/marfalso` o usa `/marfalso auto` |
| `Inactivo: solo funciona en el Overworld con Distant Horizons cargado...` | pasaron 30 s sin DH listo en el Overworld | ¿otra dimensión? ¿DH desactivado o sin terminar de cargar? |

**Con `hilos > 1`:** si aparecen fallos nuevos (`fallos` sube) o errores de DH que con 1 hilo no salían, la hipótesis
es que la API de DH no tolera esas lecturas concurrentes. Confírmalo bajando `hilos` a 1 con el mismo escenario: si los
fallos desaparecen, es concurrencia; si siguen, no lo es y la causa es otra (§7).
