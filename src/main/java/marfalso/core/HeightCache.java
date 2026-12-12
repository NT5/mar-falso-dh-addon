package marfalso.core;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntBinaryOperator;

/** Alturas ya calculadas: los chunks vecinos comparten los puntos del borde. */
public final class HeightCache {
    private final ConcurrentHashMap<Long, Integer> known = new ConcurrentHashMap<>();
    private final int capacity;

    public HeightCache(int capacity) {
        this.capacity = capacity;
    }

    public void clear() {
        known.clear();
    }

    public int get(int x, int z, IntBinaryOperator source) {
        long key = (long) x << 32 | z & 0xffffffffL;
        Integer cached = known.get(key);
        if (cached != null) return cached;
        // fuera de computeIfAbsent: el calculo es lento y bloquearia a los otros hilos
        int height = source.applyAsInt(x, z);
        if (known.size() >= capacity) known.clear();
        known.put(key, height);
        return height;
    }
}
