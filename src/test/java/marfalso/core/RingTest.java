package marfalso.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RingTest {
    private final List<int[]> ring = Ring.offsets(2, 4);

    @Test
    @DisplayName("cada desplazamiento trae su distancia^2 y queda entre el minimo y el maximo")
    void distancesStayInsideBounds() {
        for (int[] o : ring) {
            assertEquals(o[0] * o[0] + o[1] * o[1], o[2], "distancia^2 mal calculada");
            assertTrue(o[2] >= 4 && o[2] <= 16, "fuera del anillo: " + o[2]);
        }
    }

    @Test
    @DisplayName("van del mas cercano al mas lejano")
    void sortedNearestFirst() {
        for (int i = 1; i < ring.size(); i++) {
            assertTrue(ring.get(i)[2] >= ring.get(i - 1)[2], "desordenado en " + i);
        }
    }

    @Test
    @DisplayName("tamano del anillo 2..4: 40 chunks (contados a mano)")
    void size() {
        assertEquals(40, ring.size());
    }
}
