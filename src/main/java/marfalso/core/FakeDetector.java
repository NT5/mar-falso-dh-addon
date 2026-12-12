package marfalso.core;

import java.util.List;

/** Reconoce lo inventado por el mod: nada debajo del fondo, y marcador o solo agua y arena. */
public final class FakeDetector {
    public static final int FLOOR = 48;

    private FakeDetector() {}

    /** Que modo invento la columna; null si no es inventada. El mar viejo sin marcador es de mezcla. */
    public static GenMode madeBy(List<? extends Layer<?>> column) {
        if (classify(column) != Column.FAKE) return null;
        boolean wet = column.stream().anyMatch(l -> l.kind() == Layer.Kind.WET_SPONGE);
        return wet ? GenMode.SEMILLA : GenMode.MEZCLA;
    }

    public static Column classify(List<? extends Layer<?>> column) {
        Layer<?> lowest = null;
        boolean onlySea = true;
        for (Layer<?> layer : column) {
            if (lowest == null || layer.bottom() < lowest.bottom()) lowest = layer;
            if (layer.kind() != Layer.Kind.WATER && layer.kind() != Layer.Kind.SAND) onlySea = false;
        }
        if (lowest == null) return Column.EMPTY;
        // el terreno real baja hasta la roca base; una isla flotante no tiene marcador
        boolean fake = lowest.bottom() >= FLOOR - 8 && (onlySea || lowest.kind() == Layer.Kind.SPONGE
            || lowest.kind() == Layer.Kind.WET_SPONGE);
        return fake ? Column.FAKE : Column.REAL;
    }
}