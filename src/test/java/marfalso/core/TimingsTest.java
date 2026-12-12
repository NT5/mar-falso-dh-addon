package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TimingsTest {
    @Test
    @DisplayName("reparte los milisegundos de cada fase entre los chunks generados")
    void averagesPerChunk() {
        Timings timings = new Timings();
        timings.add(Timings.Phase.ALTURA, 3_000_000);
        timings.add(Timings.Phase.ALTURA, 5_000_000);
        timings.add(Timings.Phase.BIOMA, 2_000_000);
        timings.add(Timings.Phase.LEER, 1_000_000);
        timings.add(Timings.Phase.BLOQUES, 500_000);
        timings.add(Timings.Phase.ESCRIBIR, 7_000_000);
        assertEquals("ms/chunk: altura 4.00 (1.0 calc), bioma 1.00, leer 0.50 (0.5 lect), bloques 0.25, escribir 3.50",
            timings.report(2));
    }

    @Test
    @DisplayName("informar pone los contadores a cero")
    void reportResets() {
        Timings timings = new Timings();
        timings.add(Timings.Phase.ALTURA, 3_000_000);
        timings.report(1);
        assertEquals("ms/chunk: altura 0.00 (0.0 calc), bioma 0.00, leer 0.00 (0.0 lect), bloques 0.00, escribir 0.00",
            timings.report(1));
    }
}
