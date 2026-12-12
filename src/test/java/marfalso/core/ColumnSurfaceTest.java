package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Overworld: de -64 a 320, esquinas cada 8 bloques (..., 56, 64, 72, ...). Solido es densidad > 0. */
class ColumnSurfaceTest {
    @Test
    @DisplayName("el suelo entre dos esquinas sale interpolando: solido hasta 69 si la densidad es 70 - y")
    void interpolatesInsideTheCell() {
        assertEquals(69, ColumnSurface.height(y -> 70 - y, -64, 320, 8));
    }

    @Test
    @DisplayName("la interpolacion usa solo las esquinas, como el juego: 6 abajo y -10 arriba llega a 66")
    void usesOnlyCorners() {
        // en 64 vale 6, en 72 vale -10: cruza cero en 64 + 6*8/16 = 67, que ya no es solido
        assertEquals(66, ColumnSurface.height(y -> y == 64 ? 6 : y < 64 ? 50 : -10, -64, 320, 8));
    }

    @Test
    @DisplayName("de varias capas solidas gana la de arriba")
    void highestLayerWins() {
        // 192 es la ultima esquina solida; hacia 200 (-1000) la recta cruza cero antes del bloque 193
        assertEquals(192, ColumnSurface.height(y -> y < 40 || y >= 184 && y < 200 ? 1 : -1000, -64, 320, 8));
    }

    @Test
    @DisplayName("tambien mira la celda de mas abajo")
    void findsGroundInTheLowestCell() {
        assertEquals(-61, ColumnSurface.height(y -> -60 - y, -64, 320, 8));
    }

    @Test
    @DisplayName("sin nada solido devuelve un bloque bajo el fondo, igual que getBaseHeight - 1")
    void emptyColumn() {
        assertEquals(-65, ColumnSurface.height(y -> -1, -64, 320, 8));
    }

    @Test
    @DisplayName("solido hasta el techo devuelve el ultimo bloque")
    void fullColumn() {
        assertEquals(319, ColumnSurface.height(y -> 1, -64, 320, 8));
    }

    @Test
    @DisplayName("deja de evaluar en el primer solido: ahi esta el ahorro")
    void stopsAtFirstSolid() {
        List<Integer> asked = new ArrayList<>();
        ColumnSurface.height(y -> {
            asked.add(y);
            return 300 - y;
        }, -64, 320, 8);
        assertEquals(List.of(320, 312, 304, 296), asked);
    }
}
