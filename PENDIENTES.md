# Pendientes (al 2026-12-11)

Estado: modo automático y terreno continuado funcionando en el juego (20077 chunks, 0 fallos).

- [ ] Probar `/marfalso limpiar 64` sobre terreno nuevo (marcador de esponja, sin verificar).
- [ ] Revisar el acantilado blanco que cae recto al agua: ¿real o corte del relleno?
- [x] El terreno real reemplaza al falso al visitar la zona (comprobado en el juego el 2026-12-12, 0.3.1).
- [ ] Probar en el juego la pantalla de Fzzy (`/marfalso` y Mods > Mar Falso). Los ajustes viejos (`config/marfalso-client.toml`, p.ej. verbose=true) no se migran: config nueva en `config/marfalso.toml`.
- [ ] Medir `hilos` 1, 2, 4 y 8 (chunks por minuto con `verbose`) y anotar si DH falla con más de 1 hilo.
- [ ] Probar `automatico`: entrar a un servidor con él apagado (debe avisar) y encendido (debe arrancar solo).
- [ ] Borrar cuando ya no sirvan: en la instancia, `respaldo-DH-antes-de-restaurar` y el shader `PRUEBA-niebla-huecos`.

No borrar `respaldo-DH-marfalso`: es la base limpia (`scripts\install.ps1 -Restaurar`).

## Modo SEMILLA (todo sin verificar en el juego)
- [ ] Con Terralith y BOP, `SeedWorldgen` arma el generador y las alturas y biomas se parecen a los del servidor.
- [ ] TerraBlender mete los biomas de BOP en el cliente. Lithostitched no se aplica: si se nota, plan C del diseño.
- [ ] El diálogo de semilla abre al entrar sin semilla, y `/marfalso semilla` lo reabre.
- [ ] Cambiar `generacion` o la semilla borra solo lo falso y reinicia.
- [ ] Lo escrito por versiones anteriores se limpia con `/marfalso limpiar <radio>`.
- [ ] Rendimiento con `hilos` 1, 4 y 8.
- [ ] 0.5.0: leer la linea "alturas: N/64 iguales al juego" y comparar `altura` ms en `verbose` con la 0.4.0.
