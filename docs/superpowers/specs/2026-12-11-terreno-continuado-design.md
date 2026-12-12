> **Nota histórica (2026-12-11):** este diseño se escribió cuando el proyecto aún compilaba con `javac` y
> scripts `.ps1`. Hoy se usa Gradle y la config es de Fzzy Config; ver `README.md` y `docs/ARQUITECTURA.md`.

# Terreno continuado: diseño

## Para qué
Distant Horizons (DH), en un servidor sin DH, deja huecos donde no has estado.
El mod ya los rellena con mar. Ahora el relleno debe continuar el terreno vecino,
sin paredes ni cortes, y el proyecto debe quedar ordenado, con pruebas y en git.

## Metas
- Cada hueco sigue la altura y el color del terreno real cercano, y baja al mar al alejarse.
- Los comandos actuales siguen igual: `<radio>`, `auto`, `parar`, `limpiar`, `config`.
- Nunca se escribe sobre terreno real, y `limpiar` solo borra lo inventado por el mod.

## No son metas
Árboles, estructuras o cuevas falsas. Importar Xaero. Pantalla de configuración. Otras dimensiones.

## Enfoques
| Enfoque | Costo y límite |
|---|---|
| **A. Continuar el terreno vecino (elegido)** | Funciona en todos los huecos; es inventado |
| B. Importar Xaero | Formato sin API; cubre solo 3 zonas más que DH |
| C. B y después A | El más largo para poca ganancia |

## Cómo funciona el relleno
1. Para un chunk vacío, buscar el primer chunk **real** en 8 direcciones, hasta 24 chunks.
   De cada uno: altura y bloque superior (tal cual, incluidas hojas, para conservar el color).
2. Cada columna (16×16) mezcla las alturas por distancia inversa, y tiende al fondo
   marino (y 48) según la distancia a la muestra más cercana. Sin muestras: mar.
3. El bloque superior es el de la muestra más cercana. Bajo el nivel 62 se llena de agua.
4. Todo chunk inventado lleva en y 48 una capa marcadora (esponja), sin nada debajo.
   Así `limpiar` lo reconoce. El mar de la versión anterior (solo agua y arena) también.

Los chunks de mar ya escritos no cambian solos: primero `limpiar`, después generar.

## Estructura
```
src/main/java/marfalso/        MarFalso (arranque), Commands, Config, Worker, DhStore, ChunkFactory
src/main/java/marfalso/core/   Ring, ViewCone, FakeDetector, TerrainBlend  (sin Minecraft)
src/main/resources/            mods.toml, pack.mcmeta
src/test/java/marfalso/core/   pruebas con assert, sin dependencias
scripts/                       build.ps1, test.ps1, install.ps1
README.md
```
Se sigue compilando con `javac` contra las librerías ya instaladas (sin Gradle).

## Pruebas
Automáticas para `core`: orden y límites del anillo, cono de visión, detección de falso
(incluida una isla flotante real, que **no** debe detectarse) y mezcla de alturas.
Lo que depende de Minecraft o DH se prueba a mano en el juego.

## Orden de trabajo
1. Reordenar sin cambiar comportamiento, con pruebas de lo que ya existe.
2. Relleno continuado.

## Riesgos sin comprobar
- Que DH conserve la capa marcadora oculta (si no, `limpiar` no reconocería el terreno falso).
- Que el terreno real reemplace al falso al visitar la zona.
- Velocidad: leer vecinos cuesta más que escribir mar.

## A criterio de quien programe
Fórmula exacta de la mezcla, caché de muestras y nombres internos.
