package marfalso.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** DH guarda y carga secciones de 4x4 chunks: un lote toma secciones enteras para cargar cada una una vez. */
public final class Sections {
    private static final int SIDE = 4;

    private Sections() {}

    public interface Visible {
        boolean test(int dx, int dz);
    }

    /** La seccion de un chunk. */
    public static long of(int x, int z) {
        return key(Math.floorDiv(x, SIDE), Math.floorDiv(z, SIDE));
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xffffffffL;
    }

    /**
     * Recorre los desplazamientos (del mas cercano al mas lejano) y, por cada uno pendiente, anade todos los
     * pendientes de su seccion. Para al llegar a {@code limit} con un numero de secciones multiplo de
     * {@code slots}.
     *
     * @return chunks {x, z, distancia^2 al jugador}, anotados ya en {@code done}
     */
    public static List<int[]> pick(List<int[]> offsets, int cx, int cz, int min, int max, int limit, int slots,
                                   Visible visible, Set<Long> done) {
        List<int[]> chunks = new ArrayList<>();
        int sections = 0;
        for (int[] o : offsets) {
            if (chunks.size() >= limit && sections % slots == 0) break;
            int x = cx + o[0], z = cz + o[1];
            if (!visible.test(o[0], o[1]) || done.contains(key(x, z))) continue;
            int fromX = Math.floorDiv(x, SIDE) * SIDE, fromZ = Math.floorDiv(z, SIDE) * SIDE;
            for (int i = fromX; i < fromX + SIDE; i++)
                for (int j = fromZ; j < fromZ + SIDE; j++) {
                    int dx = i - cx, dz = j - cz, d = dx * dx + dz * dz;
                    if (d >= min * min && d <= max * max && visible.test(dx, dz) && done.add(key(i, j)))
                        chunks.add(new int[] {i, j, d});
                }
            sections++;
        }
        return chunks;
    }
}
