# Terreno continuado: plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans. Pasos con `- [ ]`.

**Goal:** reordenar el mod con pruebas y rellenar huecos continuando el terreno vecino.
**Architecture:** `core` es Java puro y probado; el resto adapta Minecraft y DH.
**Tech Stack:** Java 17, Forge 1.20.1-47.3.10, DH API 3.4.0, javac + PowerShell.
**Spec:** `docs/superpowers/specs/2026-12-11-terreno-continuado-design.md`

## Global Constraints
- Comandos sin cambios. Sin Gradle ni dependencias nuevas.
- Nunca escribir sobre terreno real ni a menos de 14 chunks del jugador.
- Alturas DH: absolutas, `top` exclusivo. Fondo 48, superficie del agua 62, alcance 24 chunks.

## Review Focus
- Isla flotante real: `limpiar` no la toca.
- DH no responde al leer un vecino: se ignora como muestra, no se inventa altura.
- Hueco sin ningún terreno en 24 chunks: mar.
- Muestra bajo el agua: se rellena de agua hasta 62.
- Columna sin datos legibles: no se escribe.

## Task 1: estructura y pruebas de lo existente
**Files:** `src/main/java/marfalso/{MarFalso,Commands,Config,Worker,DhStore,ChunkFactory}.java`,
`core/{Ring,ViewCone,FakeDetector,Layer}.java`, `src/main/resources/`, `scripts/{build,test,install}.ps1`,
`src/test/java/marfalso/core/CoreTest.java`, `README.md`.
**Produces:** `Ring.offsets(int min,int max): List<int[]{dx,dz,d2}>`; `ViewCone.visible(int dx,int dz,double yawDeg)`;
`record Layer<B>(Layer.Kind kind,int bottom,int top,B block)`, `Kind{WATER,SAND,SPONGE,OTHER}`;
`FakeDetector.classify(List<? extends Layer<?>>): Column{EMPTY,FAKE,REAL}`.
- [ ] Escribir `CoreTest` (anillo ordenado y acotado; cono; vacío, mar viejo, océano real, isla flotante).
- [ ] `scripts/test.ps1` falla (no existen las clases).
- [ ] Mover el código y crear `core`; `test.ps1` pasa; `build.ps1` compila.
- [ ] Commit.

## Task 2: terreno continuado
**Files:** `core/TerrainBlend.java`, `ChunkFactory.java`, `DhStore.java`, `Worker.java`, `CoreTest.java`.
**Produces:** `record TerrainBlend.Sample<B>(int x,int z,int height,B block)` (bloques, relativo al chunk);
`TerrainBlend.column(int x,int z,List<Sample<B>>): Result<B>(int height,B block)`; `block == null` es mar.
`height` = Y del bloque superior, entre 48 y 319.
- [ ] Pruebas: sin muestras → 48 y null; muestra pegada → su altura (±2); a 24 chunks → 48;
      dos muestras → altura intermedia; bloque de la más cercana; marcador esponja → FAKE.
- [ ] `test.ps1` falla.
- [ ] Implementar mezcla (peso 1/d², `t = min(1, dmin/384)`), muestreo en 8 direcciones con caché y marcador.
- [ ] `test.ps1` pasa; `build.ps1` compila; commit.
