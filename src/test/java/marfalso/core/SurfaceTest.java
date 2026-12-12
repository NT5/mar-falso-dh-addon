package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SurfaceTest {
    @ParameterizedTest(name = "{0} oceano={1} playa={2} badlands={3} t={4} -> {5}")
    @CsvSource({
        "minecraft:cold_ocean,      true,  false, false,  0.0, GRAVEL",
        "minecraft:ocean,           true,  false, false,  0.8, SAND",
        "minecraft:ocean,           true,  false, false,  0.5, SAND",
        "minecraft:beach,           false, true,  false,  0.8, SAND",
        "minecraft:badlands,        false, false, true,   2.0, TERRACOTTA",
        "minecraft:desert,          false, false, false,  2.0, SAND",
        "terralith:desert_spires,   false, false, false,  2.0, SAND",
        "minecraft:stony_peaks,     false, false, false,  1.0, STONE",
        "minecraft:snowy_plains,    false, false, false,  0.0, SNOW",
        "minecraft:plains,          false, false, false,  0.8, GRASS",
        "minecraft:snowy_beach,     false, true,  false, -0.5, SAND",
    })
    void surface(String biome, boolean ocean, boolean beach, boolean badlands, float t, Surface expected) {
        assertEquals(expected, Surface.of(biome, ocean, beach, badlands, t));
    }
}
