package marfalso.core;

import java.util.Locale;
import java.util.concurrent.atomic.LongAdder;

/** Tiempo gastado en cada fase, sumado entre todos los hilos. */
public final class Timings {
    public enum Phase { ALTURA, BIOMA, LEER, BLOQUES, ESCRIBIR }

    private final LongAdder[] nanos = new LongAdder[Phase.values().length];
    private final LongAdder heights = new LongAdder();
    private final LongAdder reads = new LongAdder();

    public Timings() {
        for (int i = 0; i < nanos.length; i++) nanos[i] = new LongAdder();
    }

    public void add(Phase phase, long elapsed) {
        nanos[phase.ordinal()].add(elapsed);
        if (phase == Phase.ALTURA) heights.increment();
        if (phase == Phase.LEER) reads.increment();
    }

    /** Medias por chunk generado desde el informe anterior; deja los contadores a cero. */
    public String report(int chunks) {
        double[] ms = new double[nanos.length];
        for (int i = 0; i < ms.length; i++) ms[i] = nanos[i].sumThenReset() / 1e6 / chunks;
        return String.format(Locale.ROOT,
            "ms/chunk: altura %.2f (%.1f calc), bioma %.2f, leer %.2f (%.1f lect), bloques %.2f, escribir %.2f",
            ms[0], heights.sumThenReset() / (double) chunks, ms[1], ms[2], reads.sumThenReset() / (double) chunks, ms[3], ms[4]);
    }
}
