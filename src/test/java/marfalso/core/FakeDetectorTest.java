package marfalso.core;

import static marfalso.core.Layer.Kind.OTHER;
import static marfalso.core.Layer.Kind.SAND;
import static marfalso.core.Layer.Kind.SPONGE;
import static marfalso.core.Layer.Kind.WATER;
import static marfalso.core.Layer.Kind.WET_SPONGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FakeDetectorTest {
    private static Layer<String> layer(Layer.Kind kind, int bottom, int top) {
        return new Layer<>(kind, bottom, top, kind.name());
    }

    private static Column classify(Layer<String>... layers) {
        return FakeDetector.classify(List.of(layers));
    }

    @Test
    @DisplayName("sin capas la columna esta vacia")
    void noLayersIsEmpty() {
        assertEquals(Column.EMPTY, FakeDetector.classify(List.of()));
    }

    @Test
    @DisplayName("solo arena y agua desde el fondo es el mar viejo del mod")
    void sandAndWaterFromTheFloorIsFake() {
        assertEquals(Column.FAKE, classify(layer(SAND, 48, 49), layer(WATER, 49, 63)));
    }

    @Test
    @DisplayName("un oceano real baja hasta la roca: no es falso")
    void realOceanReachesBedrock() {
        assertEquals(Column.REAL, classify(layer(OTHER, -64, 40), layer(SAND, 40, 49), layer(WATER, 49, 63)));
    }

    @Test
    @DisplayName("una isla flotante no tiene marcador: es real")
    void floatingIslandIsReal() {
        assertEquals(Column.REAL, classify(layer(OTHER, 150, 160)));
    }

    @Test
    @DisplayName("la esponja en el fondo marca el chunk como falso")
    void spongeAtTheFloorMarksFake() {
        assertEquals(Column.FAKE, classify(layer(SPONGE, 48, 49), layer(OTHER, 49, 90)));
    }

    @Test
    @DisplayName("la esponja mojada en el fondo (modo semilla) tambien marca el chunk como falso")
    void wetSpongeAtTheFloorMarksFake() {
        assertEquals(Column.FAKE, classify(layer(WET_SPONGE, 48, 49), layer(OTHER, 49, 90)));
    }

    @Test
    @DisplayName("el orden de las capas no importa: de arriba abajo el marcador del fondo tambien se encuentra")
    void layerOrderDoesNotMatter() {
        assertEquals(Column.FAKE, classify(layer(OTHER, 60, 90), layer(SPONGE, 48, 49)));
    }

    @Test
    @DisplayName("una esponja sobre roca es un bloque normal: real")
    void spongeOnRockIsReal() {
        assertEquals(Column.REAL, classify(layer(OTHER, -64, 48), layer(SPONGE, 48, 49)));
    }

    @Test
    @DisplayName("el fondo puede quedar hasta 8 bloques bajo FLOOR: 40 aun es falso")
    void floorToleranceUpperEdge() {
        assertEquals(Column.FAKE, classify(layer(SAND, 40, 49), layer(WATER, 49, 63)));
    }

    @Test
    @DisplayName("39 ya no es falso")
    void floorToleranceLowerEdge() {
        assertEquals(Column.REAL, classify(layer(SAND, 39, 49), layer(WATER, 49, 63)));
    }

    @Test
    @DisplayName("el marcador dice que modo invento la columna; el mar viejo sin marcador es de mezcla")
    void madeBy() {
        assertEquals(GenMode.MEZCLA, FakeDetector.madeBy(List.of(layer(SPONGE, 48, 49), layer(OTHER, 49, 90))));
        assertEquals(GenMode.SEMILLA, FakeDetector.madeBy(List.of(layer(OTHER, 49, 90), layer(WET_SPONGE, 48, 49))));
        assertEquals(GenMode.MEZCLA, FakeDetector.madeBy(List.of(layer(SAND, 48, 49), layer(WATER, 49, 63))));
    }

    @Test
    @DisplayName("lo real y lo vacio no los invento ningun modo")
    void madeByNobody() {
        assertNull(FakeDetector.madeBy(List.of()));
        assertNull(FakeDetector.madeBy(List.of(layer(OTHER, -64, 48), layer(WET_SPONGE, 48, 49))));
    }
}
