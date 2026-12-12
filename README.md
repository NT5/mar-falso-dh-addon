# MarFalso
Rellena los huecos de Distant Horizons en servidores sin DH. Forge 1.20.1, solo cliente.

| Comando | Hace |
|---|---|
| `/marfalso <radio>` | genera en ese radio |
| `/marfalso auto` | genera hacia donde miras |
| `/marfalso parar` | detiene |
| `/marfalso limpiar <radio>` | borra lo inventado |
| `/marfalso` | abre los ajustes (Fzzy Config; también en Mods > Mar Falso). Requiere Fzzy Config 0.7+ |

## Desarrollo
Requisitos: solo un JDK 17 o superior para arrancar Gradle; Gradle (wrapper), el JDK 17 de compilación,
Minecraft/Forge y las dependencias (Distant Horizons, Fzzy Config, Kotlin for Forge, desde Modrinth) se descargan solos.
Las versiones están en `gradle.properties`; Forge debe coincidir con el de la instancia.

| Comando | Hace |
|---|---|
| `.\gradlew build` | compila, corre las pruebas y deja el jar (ya reofuscado) en `build/libs/` |
| `.\gradlew test` | solo las pruebas (JUnit 5, sobre `core/`) |
| `.\gradlew pitest` | pruebas de mutación del núcleo (PIT); falla si bajan del 90 % (informe en `build/reports/pitest/`) |
| `.\scripts\install.ps1` | con el juego cerrado: respalda la base de DH y copia el jar; `-Restaurar` la devuelve |

`install.ps1` apunta a la instancia "DY10 Perfection" de PrismLauncher; para otra: `-Instancia "ruta"` o la variable `MARFALSO_INSTANCE`.
Los nombres de Minecraft son los oficiales (Mojang); ForgeGradle los traduce al compilar el jar.
