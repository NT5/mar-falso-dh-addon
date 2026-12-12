package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HeightCacheTest {
    private final AtomicInteger calls = new AtomicInteger();

    private int source(int x, int z) {
        calls.incrementAndGet();
        return x * 10 + z;
    }

    @Test
    @DisplayName("la misma posicion se calcula una sola vez")
    void cachesByPosition() {
        HeightCache cache = new HeightCache(100);
        assertEquals(12, cache.get(1, 2, this::source));
        assertEquals(12, cache.get(1, 2, this::source));
        assertEquals(1, calls.get());
    }

    @Test
    @DisplayName("posiciones distintas no se confunden, tampoco con negativos")
    void keysDoNotCollide() {
        HeightCache cache = new HeightCache(100);
        assertEquals(12, cache.get(1, 2, this::source));
        assertEquals(21, cache.get(2, 1, this::source));
        assertEquals(-1, cache.get(0, -1, this::source));
        assertEquals(-10, cache.get(-1, 0, this::source));
        assertEquals(4, calls.get());
    }

    @Test
    @DisplayName("vaciarlo obliga a calcular otra vez, para medir cada pasada desde cero")
    void clearForgets() {
        HeightCache cache = new HeightCache(100);
        cache.get(1, 2, this::source);
        cache.clear();
        cache.get(1, 2, this::source);
        assertEquals(2, calls.get());
    }

    @Test
    @DisplayName("al llenarse se vacia para no crecer sin limite")
    void bounded() {
        HeightCache cache = new HeightCache(2);
        cache.get(1, 0, this::source);
        cache.get(2, 0, this::source);
        cache.get(1, 0, this::source);
        assertEquals(2, calls.get());
        cache.get(3, 0, this::source);
        cache.get(1, 0, this::source);
        assertEquals(4, calls.get());
    }
}
