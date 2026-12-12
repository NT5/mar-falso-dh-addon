package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SeedGridTest {
    @Test
    @DisplayName("cada rejilla tiene su paso y sus celdas por lado")
    void sizes() {
        assertEquals(4, SeedGrid.FINA.step());
        assertEquals(8, SeedGrid.MEDIA.step());
        assertEquals(16, SeedGrid.GRUESA.step());
        assertEquals(4, SeedGrid.FINA.cells());
        assertEquals(2, SeedGrid.MEDIA.cells());
        assertEquals(1, SeedGrid.GRUESA.cells());
    }

    @Test
    @DisplayName("pide las alturas de las esquinas en coordenadas de bloque y las coloca en su sitio")
    void corners() {
        List<String> asked = new ArrayList<>();
        int[][] heights = SeedGrid.GRUESA.corners(32, -16, (x, z) -> {
            asked.add(x + "," + z);
            return x * 100 + z;
        });
        assertEquals(List.of("32,-16", "32,0", "48,-16", "48,0"), asked);
        assertArrayEquals(new int[] {3184, 3200}, heights[0]);
        assertArrayEquals(new int[] {4784, 4800}, heights[1]);
        assertEquals(5, SeedGrid.FINA.corners(0, 0, (x, z) -> 0).length);
        assertEquals(3, SeedGrid.MEDIA.corners(0, 0, (x, z) -> 0)[0].length);
    }
}
