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
- No hagas commit ni push sin que te lo pidan.
