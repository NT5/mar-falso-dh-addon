# Pendientes (al 2026-12-11)

Estado: modo automático y terreno continuado funcionando en el juego (20077 chunks, 0 fallos).

- [ ] Probar `/marfalso limpiar 64` sobre terreno nuevo (marcador de esponja, sin verificar).
- [ ] Revisar el acantilado blanco que cae recto al agua: ¿real o corte del relleno?
- [ ] Comprobar que el terreno real reemplaza al falso al visitar la zona.
- [ ] Probar en el juego la pantalla de Fzzy (`/marfalso` y Mods > Mar Falso). Los ajustes viejos (`config/marfalso-client.toml`, p.ej. verbose=true) no se migran: config nueva en `config/marfalso.toml`.
- [ ] Medir `hilos` 1, 2, 4 y 8 (chunks por minuto con `verbose`) y anotar si DH falla con más de 1 hilo.
- [ ] Probar `automatico`: entrar a un servidor con él apagado (debe avisar) y encendido (debe arrancar solo).
- [ ] Borrar cuando ya no sirvan: en la instancia, `respaldo-DH-antes-de-restaurar` y el shader `PRUEBA-niebla-huecos`.

No borrar `respaldo-DH-marfalso`: es la base limpia (`scripts\install.ps1 -Restaurar`).
