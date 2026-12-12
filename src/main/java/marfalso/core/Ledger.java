package marfalso.core;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Chunks escritos por el mod, y con que modo y semilla. */
public final class Ledger {
    private static final long VERSION = 1;
    private static final int HEADER = 3;

    private final Set<Long> chunks = ConcurrentHashMap.newKeySet();
    private volatile GenMode mode;
    private volatile long seed;

    public Ledger(GenMode mode, long seed) {
        this.mode = mode;
        this.seed = seed;
    }

    public GenMode mode() {
        return mode;
    }

    public long seed() {
        return seed;
    }

    public void add(long chunk) {
        chunks.add(chunk);
    }

    public int size() {
        return chunks.size();
    }

    public long[] chunks() {
        return chunks.stream().mapToLong(Long::longValue).toArray();
    }

    public void clear(GenMode mode, long seed) {
        chunks.clear();
        this.mode = mode;
        this.seed = seed;
    }

    public long[] toArray() {
        long[] body = chunks();
        long[] data = new long[HEADER + body.length];
        data[0] = VERSION;
        data[1] = mode.ordinal();
        data[2] = seed;
        System.arraycopy(body, 0, data, HEADER, body.length);
        return data;
    }

    /** null si los datos no son un registro valido. */
    public static Ledger fromArray(long[] data) {
        if (data == null || data.length < HEADER || data[0] != VERSION) return null;
        if (data[1] < 0 || data[1] >= GenMode.values().length) return null;
        Ledger ledger = new Ledger(GenMode.values()[(int) data[1]], data[2]);
        for (int i = HEADER; i < data.length; i++) ledger.add(data[i]);
        return ledger;
    }
}
