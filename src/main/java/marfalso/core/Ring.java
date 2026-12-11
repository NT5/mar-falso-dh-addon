package marfalso.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Ring {
    private Ring() {}

    /** Desplazamientos {x, z, distancia^2} entre min y max, del mas cercano al mas lejano. */
    public static List<int[]> offsets(int min, int max) {
        List<int[]> offsets = new ArrayList<>();
        for (int x = -max; x <= max; x++)
            for (int z = -max; z <= max; z++) {
                int d = x * x + z * z;
                if (d >= min * min && d <= max * max) offsets.add(new int[] {x, z, d});
            }
        offsets.sort(Comparator.comparingInt(a -> a[2]));
        return offsets;
    }
}