# Mar Falso DH Addon

Addon **solo de cliente** (Forge 1.20.1) para [Distant Horizons](https://modrinth.com/mod/distanthorizons): rellena
el horizonte cuando juegas en un servidor que no tiene DH. En vez de dejarlo vacío, genera terreno falso que
**continúa el real de los alrededores** y baja suavemente hasta el mar.

- Nunca escribe sobre terreno real, y lo inventado se reemplaza solo cuando visitas la zona.
- Trabaja en segundo plano, hacia donde miras.
- Lo inventado queda marcado y se puede borrar con `/marfalso limpiar`.
- No se instala en el servidor.

## Instalar

1. Instala Forge 47.x (1.20.1), Distant Horizons 3.4+ y [Fzzy Config](https://modrinth.com/mod/fzzy-config) 0.7+.
2. Descarga el jar de la pestaña **Releases** y cópialo a `mods/`.
3. Entra a un servidor y escribe `/marfalso auto`.

## Comandos

| Comando | Hace |
|---|---|
| `/marfalso` | abre los ajustes (también en Mods > Mar Falso DH Addon) |
| `/marfalso auto` | genera hacia donde miras, en segundo plano |
| `/marfalso parar` | detiene la pasada en curso |
| `/marfalso <radio>` | revisa y genera en ese radio (en chunks, 1 a 256) |
| `/marfalso limpiar <radio>` | borra lo que inventó el mod |
| `/marfalso semilla [texto]` | fija la semilla del servidor (sin texto, abre el diálogo) |

## Ajustes (`config/marfalso.toml`)

| Ajuste | Para qué |
|---|---|
| `radio` | hasta dónde se genera, en chunks (16 a 256) |
| `pausa` | ms de espera tras cada chunk, **por hilo**; súbela si hay tirones |
| `lote` | chunks por vuelta del modo automático; bájalo si hay tirones |
| `hilos` | 1 a 8 hilos por lote |
| `automatico` | arranca solo al entrar al Overworld |
| `terrenoAlto` | el terreno lejano se hunde como mucho un 30 % hacia el mar |
| `pausaEnCueva` | espera mientras no te llegue luz del cielo |
| `verbose` | muestra el avance y los tiempos en el chat |
| `generacion` | `MEZCLA` (por defecto) o `SEMILLA` |
| `rejilla` | solo `SEMILLA`: altura cada 4, 8 o 16 bloques |

`SEMILLA` es **experimental**: calcula el terreno lejano desde la semilla del servidor. Solo multijugador, sin cuevas,
estructuras ni vegetación. Lo pendiente de verificar está en [`PENDIENTES.md`](PENDIENTES.md).

## Desarrollar

Necesitas un JDK 17 o superior; Minecraft, Forge y las dependencias se descargan solos.

```powershell
.\gradlew build         # compila, corre las pruebas y deja el jar en build\libs\
.\gradlew pitest        # pruebas de mutación del núcleo; falla si bajan del 90 %
.\scripts\install.ps1   # con el juego cerrado: respalda la base de DH y copia el jar
```

`install.ps1` apunta a la instancia "DY10 Perfection" de PrismLauncher; para otra usa `-Instancia "ruta"`
o la variable `MARFALSO_INSTANCE`. `-Restaurar` devuelve la base de DH al respaldo y quita el mod.

### CI y releases

Cada push a `main` y cada pull request corre `build pitest` ([`ci.yml`](.github/workflows/ci.yml)).
Para publicar el jar, sube un tag igual a `mod_version`:

```powershell
git tag v0.6.0
git push origin v0.6.0
```

### Dónde está cada cosa

| Quiero... | Mira |
|---|---|
| entender cómo está armado | [`docs/ARQUITECTURA.md`](docs/ARQUITECTURA.md) |
| arreglar un error sin adivinar | [`docs/DEPURACION.md`](docs/DEPURACION.md) |
| saber las reglas de trabajo | [`CONTRIBUIR.md`](CONTRIBUIR.md) |
| cambiar versiones y rangos | `gradle.properties` |
| cambiar nombre, descripción o icono | `src/main/resources/META-INF/mods.toml`, `scripts/icono.ps1` |

Licencia [MIT](LICENSE).
