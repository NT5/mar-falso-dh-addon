package marfalso.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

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

    /** Como {@link #split(List, int)}, pero cada grupo entero va a la lista que menos lleve. */
    public static <T> List<List<T>> split(List<T> items, int parts, Function<? super T, ?> group) {
        if (parts < 1) throw new IllegalArgumentException("parts < 1: " + parts);
        Map<Object, List<T>> groups = new LinkedHashMap<>();
        for (T item : items) groups.computeIfAbsent(group.apply(item), k -> new ArrayList<>()).add(item);
        List<List<T>> result = new ArrayList<>();
        for (int i = 0; i < Math.min(parts, groups.size()); i++) result.add(new ArrayList<>());
        for (List<T> members : groups.values()) {
            List<T> least = result.get(0);
            for (List<T> part : result)
                if (part.size() < least.size()) least = part;
            least.addAll(members);
        }
        return result;
    }
}
