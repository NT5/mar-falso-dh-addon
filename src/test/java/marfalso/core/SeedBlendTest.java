package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SeedBlendTest {
    @SafeVarargs
    private static int height(int seed, TerrainBlend.Sample<String>... samples) {
        return SeedBlend.height(seed, 8, 8, List.of(samples));
    }

    private static TerrainBlend.Sample<String> sample(int x) {
        return new TerrainBlend.Sample<>(x, 8, 80, "tierra");
    }

    @Test
    @DisplayName("sin terreno real cerca sale la altura de la semilla")
    void noSamples() {
        assertEquals(100, height(100));
    }

    @Test
    @DisplayName("pegado al terreno real manda el real; a media distancia, mitad; lejos, la semilla")
    void blendsByDistance() {
        assertEquals(80, height(40 + 8, sample(8)));
        assertEquals(70, height(60, sample(200)));
        assertEquals(49, height(49, sample(408)));
    }

    @Test
    @DisplayName("la altura se recorta entre el fondo y el techo")
    void clamped() {
        assertEquals(48, height(10));
        assertEquals(319, height(400));
    }

    @Test
    @DisplayName("la muestra mas cercana pesa mas (inverso del cuadrado), en x y en z")
    void weighsByInverseSquare() {
        // a 96 y a 192 bloques: pesos 4 a 1, real 90; fade 96/384 = 0,25 -> 67,5 + 5,5 = 73
        assertEquals(73, height(22, new TerrainBlend.Sample<>(104, 8, 100, "a"),
            new TerrainBlend.Sample<>(8, 200, 50, "b")));
        assertEquals(73, SeedBlend.height(22, 100, 100, List.of(new TerrainBlend.Sample<>(196, 100, 100, "a"),
            new TerrainBlend.Sample<>(100, 292, 50, "b"))));
    }
}
