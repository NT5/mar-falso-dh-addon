# Reglas para trabajar en este repo (Claude y personas)

- Lee `CONTRIBUIR.md` (reglas de pruebas) y `docs/ARQUITECTURA.md` antes de cambiar código.
- **Prueba primero (TDD)** para la lógica de `src/main/java/marfalso/core/`. No saltes, desactives ni falsifiques pruebas.
  Valores esperados calculados a mano, no con el código que se prueba.
- Antes de decir que algo funciona: `.\gradlew build pitest` (ver la salida real). Lo que solo se puede ver en el
  juego se dice como "sin verificar en el juego".
- **Depurar = `docs/DEPURACION.md`.** Evidencia primero (log, traza, `javap`), una hipótesis con predicción,
  un cambio a la vez. Nada de probar cosas al azar ni de subir/bajar versiones sin una hipótesis que lo justifique.
  Tras tres intentos fallidos, para y pide el dato que falta.
- Usa nombres oficiales de Mojang (nunca `m_xxxx`/`f_xxxx`).
- Los sobrevivientes de PIT se justifican por escrito en `CONTRIBUIR.md`; no se ocultan ni se excluyen.
- **Versión (`mod_version` en `gradle.properties`):** cada feature nueva o cambio importante sube el número del medio
  (0.2.0 → 0.3.0); un arreglo suelto sube el último (0.2.0 → 0.2.1). Se sube en el mismo cambio, antes de instalar.
- Haz commit al cerrar cada iteración (con `.\gradlew build pitest` en verde). No hagas push sin que te lo pidan.
- Al instalar una versión en la instancia, restaura antes la base limpia: `scripts\install.ps1 -Restaurar` y luego
  `scripts\install.ps1`, con el juego cerrado y guardando una copia de la base actual.
