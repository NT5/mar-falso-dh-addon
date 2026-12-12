package marfalso.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Las alturas esperadas estan calculadas a mano (ponderando por 1/d^2), no con el codigo bajo prueba. */
class TerrainBlendTest {
    private static TerrainBlend.Sample<String> sample(int x, int z, int height, String block) {
        return new TerrainBlend.Sample<>(x, z, height, block);
    }

    @SafeVarargs
    private static TerrainBlend.Result<String> column(int x, int z, TerrainBlend.Sample<String>... samples) {
        return TerrainBlend.column(x, z, List.of(samples), TerrainBlend.maxSink(false));
    }

    @SafeVarargs
    private static TerrainBlend.Result<String> limited(int x, int z, TerrainBlend.Sample<String>... samples) {
        return TerrainBlend.column(x, z, List.of(samples), TerrainBlend.maxSink(true));
    }

    @Test
    @DisplayName("sin muestras es mar: altura del fondo y sin bloque")
    void noSamplesIsSea() {
        TerrainBlend.Result<String> none = column(0, 0);
        assertEquals(48, none.height());
        assertNull(none.block());
    }

    @Test
    @DisplayName("pegada a una muestra copia su altura (98..100)")
    void nextToASampleCopiesItsHeight() {
        int near = column(0, 0, sample(-8, 0, 100, "grass")).height();
        assertTrue(near >= 98 && near <= 100, "altura " + near);
    }

    @Test
    @DisplayName("sin tope, a 384 bloques o mas (el alcance) no queda nada: fondo marino")
    void beyondReachIsSeaFloor() {
        assertEquals(48, column(0, 0, sample(-384, 0, 100, "grass")).height());
    }

    @Test
    @DisplayName("sin tope, a medio alcance (192 de 384) queda a medio camino del fondo: (100 + 48) / 2")
    void halfwayThroughTheReach() {
        assertEquals(74, column(0, 0, sample(-192, 0, 100, "a")).height());
    }

    @Test
    @DisplayName("con tope, a 384 bloques o mas el hundimiento se queda en 0.3: 100 * 0.7 + 48 * 0.3 = 84.4")
    void limitedBeyondReach() {
        assertEquals(84, limited(0, 0, sample(-384, 0, 100, "grass")).height());
    }

    @Test
    @DisplayName("con tope, a un cuarto del alcance (96 de 384) baja un cuarto: 100 * 0.75 + 48 * 0.25 = 87")
    void limitedQuarterOfTheReach() {
        assertEquals(87, limited(0, 0, sample(-96, 0, 100, "a")).height());
    }

    @Test
    @DisplayName("con tope, a medio alcance (192) ya esta en el tope: 84, no 74")
    void limitedHalfwayThroughTheReach() {
        assertEquals(84, limited(0, 0, sample(-192, 0, 100, "a")).height());
    }

    @Test
    @DisplayName("el tope elegido: 0.3 si esta activo, 1 (sin tope) si no")
    void maxSinkChoice() {
        assertEquals(0.3, TerrainBlend.maxSink(true));
        assertEquals(1.0, TerrainBlend.maxSink(false));
    }

    @Test
    @DisplayName("entre dos muestras la altura queda entre ambas")
    void betweenTwoSamples() {
        int mid = column(8, 8, sample(-8, 8, 100, "a"), sample(24, 8, 70, "b")).height();
        assertTrue(mid > 75 && mid < 95, "altura " + mid);
    }

    @Test
    @DisplayName("la distancia cuenta tambien en Z: a(0,-8,100) a 12 de (0,4) y b(0,24,70) a 20 dan 90.68")
    void distanceCountsInZ() {
        assertEquals(91, column(0, 4, sample(0, -8, 100, "a"), sample(0, 24, 70, "b")).height());
    }

    @Test
    @DisplayName("una muestra justo encima pesa 1, no mas: con otra a 2 bloques da 91.89")
    void sampleRightOnTopWeighsOne() {
        assertEquals(92, column(0, 0, sample(0, 0, 100, "a"), sample(2, 0, 60, "b")).height());
    }

    @Test
    @DisplayName("el bloque es el de la muestra mas cercana")
    void blockComesFromTheNearestSample() {
        assertEquals("b", column(15, 8, sample(-8, 8, 100, "a"), sample(24, 8, 70, "b")).block());
    }

    @Test
    @DisplayName("en un empate de distancia gana la primera muestra")
    void tieGoesToTheFirstSample() {
        assertEquals("a", column(0, 0, sample(-8, 0, 100, "a"), sample(8, 0, 100, "b")).block());
    }

    @Test
    @DisplayName("nunca pasa del tope del mundo (319)")
    void cappedAtWorldTop() {
        assertEquals(319, column(0, 0, sample(-8, 0, 400, "a")).height());
    }

    @Test
    @DisplayName("una muestra bajo el fondo, muy lejos, no sube el terreno por encima del fondo")
    void sampleBelowTheFloorNeverRaisesTerrain() {
        assertEquals(48, column(0, 0, sample(-576, 0, 30, "a")).height());
    }
}
