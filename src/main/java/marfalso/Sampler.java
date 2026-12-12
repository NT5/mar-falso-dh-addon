package marfalso;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import marfalso.core.Column;
import marfalso.core.FakeDetector;
import marfalso.core.Layer;
import marfalso.core.TerrainBlend;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;

/** Busca el primer chunk real en 8 direcciones. */
final class Sampler {
    private static final int[][] DIRECTIONS = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};

    private final DhStore store;
    // superficie de cada chunk ya leido; vacio = no sirve de muestra. La comparten todos los hilos.
    private final Map<Long, Optional<Layer<BlockState>>> seen;

    /** @param seen mapa concurrente: cada hilo tiene su Sampler, pero lo leido sirve a todos. */
    Sampler(DhStore store, Map<Long, Optional<Layer<BlockState>>> seen) {
        this.store = store;
        this.seen = seen;
    }

    List<TerrainBlend.Sample<BlockState>> around(int cx, int cz) {
        List<TerrainBlend.Sample<BlockState>> samples = new ArrayList<>();
        for (int[] d : DIRECTIONS) {
            for (int step = 1; step <= TerrainBlend.REACH_CHUNKS; step++) {
                int x = d[0] * step, z = d[1] * step;
                Optional<Layer<BlockState>> surface = surface(cx + x, cz + z);
                if (surface.isPresent()) {
                    Layer<BlockState> top = surface.get();
                    samples.add(new TerrainBlend.Sample<>(x * 16 + 8, z * 16 + 8, top.top() - 1, top.block()));
                    break;
                }
            }
        }
        return samples;
    }

    /** Capa solida mas alta de un chunk real (bajo el agua, el lecho). */
    private Optional<Layer<BlockState>> surface(int x, int z) {
        long key = ChunkPos.asLong(x, z);
        Optional<Layer<BlockState>> known = seen.get(key);
        if (known != null) return known;
        // fuera de computeIfAbsent: la lectura bloquea y frenaria a los otros hilos
        List<Layer<BlockState>> column = store.read(x, z);
        if (column == null) return Optional.empty(); // DH fallo: no se guarda, se reintenta
        Optional<Layer<BlockState>> read = highestSolid(column);
        seen.put(key, read);
        return read;
    }

    private static Optional<Layer<BlockState>> highestSolid(List<Layer<BlockState>> column) {
        if (FakeDetector.classify(column) != Column.REAL) return Optional.empty();
        Layer<BlockState> best = null;
        for (Layer<BlockState> layer : column) {
            if (layer.kind() != Layer.Kind.WATER && (best == null || layer.top() > best.top())) best = layer;
        }
        return Optional.ofNullable(best);
    }
}