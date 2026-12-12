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
Scripts en `scripts/`: `test.ps1` (pruebas), `build.ps1` (jar en `out/`),
`mutate.ps1` (pruebas de mutación del núcleo: cada mutante debe hacer fallar `test.ps1`),
`install.ps1` (con el juego cerrado; respalda la base de DH; `-Restaurar` la devuelve).
Las rutas apuntan a la instancia "DY10 Perfection" de PrismLauncher.