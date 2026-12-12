# Cómo trabajar en este repo

## Reglas
1. **Prueba primero.** Todo cambio de lógica empieza con una prueba que falla, y la ves fallar por la razón correcta
   antes de escribir el código (rojo, verde, refactor).
2. **Las pruebas no se saltan ni se falsifican.** Nada de `@Disabled`, aserciones vacías ni valores esperados calculados
   con el mismo código que se prueba: usa valores hechos a mano (ver los comentarios de `TerrainBlendTest`).
3. **Una prueba, un comportamiento, un archivo por clase.** `FakeDetector` se prueba en `FakeDetectorTest`, etc.
   El nombre dice qué se rompe si falla (`@DisplayName` en español).
4. **Mutación antes de dar algo por probado.** `.\gradlew pitest` cambia el código de `core/` y exige que alguna prueba
   falle. Un mutante que sobrevive es una prueba que falta, o un cambio equivalente que se justifica por escrito
   (hoy hay 3, explicados en la sección de abajo). El umbral es 90 %.
5. **La lógica va en `core/`** (Java puro, sin Minecraft): ahí se puede probar sin abrir el juego.
   Lo que toca Minecraft o DH es pegamento fino y se verifica en el juego (ver `docs/DEPURACION.md`).
6. **Nombres oficiales de Mojang** (`Minecraft.getInstance()`, no `m_91087_`). ForgeGradle los traduce al armar el jar.
7. **Un error se depura con evidencia**, siguiendo `docs/DEPURACION.md`; no se prueban cambios al azar.

## Antes de abrir un cambio
```powershell
.\gradlew build pitest
```
Debe terminar en `BUILD SUCCESSFUL`. Si tocaste algo que carga el juego, instala el jar y prueba `/marfalso`.

## Mutantes que sobreviven hoy (revisados a mano)
| Dónde | Por qué es equivalente |
|---|---|
| `TerrainBlend`, `if (block == null)` | sin muestras, saltarse la rama da el mismo resultado (altura 48, sin bloque) por una vía numérica menos clara; la rama se deja por legibilidad |
| `FakeDetector`, `<` por `<=` al buscar la capa más baja | solo cambia el resultado si dos capas empiezan en la misma altura, algo que DH no entrega (las capas no se solapan) |
| `Sections.pick`, `sections++` por `sections--` | solo se usa en `sections % slots == 0`, que da lo mismo para un número y su negativo |

## Subir versiones
`gradle.properties` tiene Forge y las tres dependencias. Forge **debe** coincidir con el de la instancia de juego.
Después de subir cualquiera: `.\gradlew build`, instalar y probar `/marfalso` en el juego.

> Historia: la primera versión de este archivo contaba 3 sobrevivientes. Uno de los dos de `FakeDetector` **no** era
> equivalente: faltaba una prueba con las capas de arriba abajo (`layerOrderDoesNotMatter`). Por eso cada "equivalente"
> se razona y se escribe aquí, en vez de darlo por bueno.
