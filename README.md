# Mar Falso

Mod **solo de cliente** (Forge 1.20.1) que rellena los huecos de [Distant Horizons](https://modrinth.com/mod/distanthorizons)
cuando juegas en un servidor que no tiene DH. En vez de dejar el horizonte vacío, genera terreno que **continúa el real
de los alrededores** y baja suavemente hasta el mar.

> Estado: prueba personal (versión 0.1). Los pendientes están en [`PENDIENTES.md`](PENDIENTES.md).

## Usarlo

Requisitos en el juego: Forge 47.x (1.20.1), Distant Horizons 3.4, [Fzzy Config](https://modrinth.com/mod/fzzy-config) 0.7+.

| Comando | Hace |
|---|---|
| `/marfalso` | abre los ajustes (Fzzy Config; también en Mods > Mar Falso) |
| `/marfalso auto` | genera hacia donde miras, en segundo plano |
| `/marfalso parar` | detiene la pasada en curso |
| `/marfalso <radio>` | revisa y genera en ese radio (en chunks, 1 a 256) |
| `/marfalso limpiar <radio>` | borra lo que inventó el mod; nunca toca terreno real |
| `/marfalso semilla [texto]` | fija la semilla del servidor (sin texto, abre el diálogo) |

Ajustes (`config/marfalso.toml`, se editan desde la pantalla): `radio`, `pausa`, `lote`, `hilos`, `automatico`, `terrenoAlto`, `verbose`, `generacion`.
- `hilos` (1 a 8, por defecto 1): reparte cada lote entre varios hilos. `pausa` se aplica **por hilo**: con 4 hilos se escribe
  unas 4 veces más rápido, así que sube `pausa` si hay tirones o DH se satura.
- `automatico`: arranca el modo automático solo al estar en el Overworld con Distant Horizons listo. Si está apagado,
  al entrar a un servidor el mod avisa una vez de que está inactivo.
- `terrenoAlto` (apagado por defecto): el terreno falso lejano se hunde como mucho un 30 % hacia el mar en vez de llegar al
  fondo. Reduce el salto de altura al llegar el chunk real, pero puede dar montañas de más. Solo afecta a chunks nuevos.
- `generacion` (`MEZCLA` por defecto): `SEMILLA` (experimental) calcula el terreno lejano desde la semilla del servidor,
  que se pide al entrar. Solo multijugador; sin cuevas, estructuras ni vegetación. Al cambiar de modo o de semilla se
  borra lo inventado antes.

Si hay tirones, sube `pausa` o baja `lote`.

## Desarrollar

Solo necesitas un JDK 17 o superior para arrancar Gradle; lo demás se descarga solo
(el JDK 17 de compilación, Minecraft, Forge y las dependencias desde Modrinth).

```powershell
.\gradlew build      # compila, corre las pruebas y deja el jar listo para el juego en build\libs\
.\gradlew test       # solo las pruebas (JUnit 5)
.\gradlew pitest     # pruebas de mutación del núcleo; falla si bajan del 90 %
.\scripts\install.ps1   # con el juego cerrado: respalda la base de DH y copia el jar
```

`install.ps1` apunta a la instancia "DY10 Perfection" de PrismLauncher; para otra usa `-Instancia "ruta"`
o la variable de entorno `MARFALSO_INSTANCE`. `-Restaurar` devuelve la base de DH al respaldo y quita el mod.

### Dónde está cada cosa

| Quiero... | Mira |
|---|---|
| entender cómo está armado | [`docs/ARQUITECTURA.md`](docs/ARQUITECTURA.md) |
| arreglar un error sin adivinar | [`docs/DEPURACION.md`](docs/DEPURACION.md) |
| saber las reglas de trabajo (pruebas, mutación) | [`CONTRIBUIR.md`](CONTRIBUIR.md) |
| cambiar versiones, rangos de dependencias o la versión del mod | `gradle.properties` (alimenta `mods.toml`) |
| cambiar nombre, descripción o icono del mod | `src/main/resources/META-INF/mods.toml`; el icono se regenera con `scripts/icono.ps1` |
| ver por qué se diseñó así el relleno | `docs/superpowers/specs/` (histórico) |
