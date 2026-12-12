package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LedgerTest {
    @Test
    @DisplayName("un chunk anadido dos veces cuenta una")
    void noDuplicates() {
        Ledger l = new Ledger(GenMode.MEZCLA, 0);
        l.add(5);
        l.add(5);
        assertEquals(1, l.size());
        assertArrayEquals(new long[] {5}, l.chunks());
    }

    @Test
    @DisplayName("se guarda como version, modo, semilla y chunks, y se recupera igual")
    void roundTrip() {
        Ledger l = new Ledger(GenMode.SEMILLA, 99);
        l.add(5);
        l.add(7);
        long[] data = l.toArray();
        assertEquals(5, data.length);
        assertArrayEquals(new long[] {1, 1, 99}, java.util.Arrays.copyOf(data, 3));
        Ledger back = Ledger.fromArray(data);
        assertEquals(GenMode.SEMILLA, back.mode());
        assertEquals(99, back.seed());
        long[] chunks = back.chunks();
        java.util.Arrays.sort(chunks);
        assertArrayEquals(new long[] {5, 7}, chunks);
    }

    @Test
    @DisplayName("un registro sin chunks tambien es valido")
    void emptyRoundTrip() {
        assertEquals(0, Ledger.fromArray(new long[] {1, 0, 3}).size());
    }

    @Test
    @DisplayName("vaciar borra los chunks y cambia la cabecera")
    void clear() {
        Ledger l = new Ledger(GenMode.SEMILLA, 99);
        l.add(5);
        l.clear(GenMode.MEZCLA, 4);
        assertEquals(0, l.size());
        assertEquals(GenMode.MEZCLA, l.mode());
        assertEquals(4, l.seed());
    }

    @Test
    @DisplayName("datos corruptos, truncados o de otra version no se aceptan")
    void invalid() {
        assertNull(Ledger.fromArray(null));
        assertNull(Ledger.fromArray(new long[0]));
        assertNull(Ledger.fromArray(new long[] {1, 0}));
        assertNull(Ledger.fromArray(new long[] {2, 0, 0}));
        assertNull(Ledger.fromArray(new long[] {1, 2, 0})); // solo hay modos 0 y 1
        assertNull(Ledger.fromArray(new long[] {1, 9, 0}));
        assertNull(Ledger.fromArray(new long[] {1, -1, 0}));
    }
}
