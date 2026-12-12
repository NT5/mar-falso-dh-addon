package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BilinearTest {
    private static final int[][] GRID = {{0, 8}, {4, 12}};

    @Test
    @DisplayName("en los puntos de la rejilla devuelve su valor y entre ellos interpola")
    void interpolates() {
        assertEquals(0, Bilinear.at(GRID, 4, 0, 0));
        assertEquals(4, Bilinear.at(GRID, 4, 4, 0));
        assertEquals(8, Bilinear.at(GRID, 4, 0, 4));
        assertEquals(12, Bilinear.at(GRID, 4, 4, 4));
        assertEquals(6, Bilinear.at(GRID, 4, 2, 2));
        assertEquals(1, Bilinear.at(GRID, 4, 1, 0));
    }

    @Test
    @DisplayName("en una rejilla de tres puntos usa la celda que toca")
    void secondCell() {
        int[][] grid = {{0, 0, 0}, {10, 10, 10}, {50, 50, 50}};
        assertEquals(30, Bilinear.at(grid, 4, 6, 0));
    }

    @Test
    @DisplayName("dentro de una celda lejana mezcla bien los dos ejes")
    void offCenter() {
        int[][] grid = {{0, 0, 0}, {0, 0, 0}, {0, 8, 40}};
        assertEquals(8, Bilinear.at(grid, 4, 6, 5));
        assertEquals(0, Bilinear.at(grid, 4, 2, 6));
        assertEquals(2, Bilinear.at(grid, 4, 6, 2));
        assertEquals(4, Bilinear.at(new int[][] {{8, 0}, {8, 0}}, 4, 0, 2));
    }
}
