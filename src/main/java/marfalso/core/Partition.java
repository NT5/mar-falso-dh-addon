package marfalso.core;

import java.util.ArrayList;
import java.util.List;

public final class Partition {
    private Partition() {}

    /**
     * Reparte por turnos (el elemento i va a la lista i % n) para que cada hilo reciba una mezcla de cercanos y
     * lejanos. Devuelve min(parts, tamano) listas, nunca vacias, y conserva el orden dentro de cada una.
     */
    public static <T> List<List<T>> split(List<T> items, int parts) {
        if (parts < 1) throw new IllegalArgumentException("parts < 1: " + parts);
        int count = Math.min(parts, items.size());
        List<List<T>> result = new ArrayList<>();
        for (int i = 0; i < count; i++) result.add(new ArrayList<>());
        for (int i = 0; i < items.size(); i++) result.get(i % count).add(items.get(i));
        return result;
    }
}
