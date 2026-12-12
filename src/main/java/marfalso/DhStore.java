package marfalso;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.interfaces.data.IDhApiTerrainDataCache;
import com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper;
import com.seibel.distanthorizons.api.objects.DhApiResult;
import com.seibel.distanthorizons.api.objects.data.DhApiTerrainDataPoint;
import java.util.ArrayList;
import java.util.List;
import marfalso.core.Layer;
import marfalso.core.Timings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** Lectura y escritura en la base de DH. Las lecturas bloquean: nunca en el hilo del juego. */
final class DhStore {
    final ClientLevel world;
    private final IDhApiLevelWrapper level;
    private final IDhApiTerrainDataCache cache = DhApi.Delayed.terrainRepo.createSoftCache();

    private DhStore(ClientLevel world, IDhApiLevelWrapper level) {
        this.world = world;
        this.level = level;
    }

    /** null si no es el Overworld o DH no esta cargado. */
    static DhStore overworld() {
        ClientLevel world = Minecraft.getInstance().level;
        IDhApiLevelWrapper wrapper = overworldWrapper(world);
        return wrapper == null ? null : new DhStore(world, wrapper);
    }

    /** Lo mismo que {@code overworld() != null}, sin crear una cache de DH. */
    static boolean overworldReady() {
        return overworldWrapper(Minecraft.getInstance().level) != null;
    }

    private static IDhApiLevelWrapper overworldWrapper(ClientLevel world) {
        if (world == null || DhApi.Delayed.worldProxy == null) return null;
        for (IDhApiLevelWrapper w : DhApi.Delayed.worldProxy.getAllLoadedLevelWrappers()) {
            if (w.getWrappedMcObject() == world && w.getDimensionName().contains("overworld")) return w;
        }
        return null;
    }

    /** Mismo nivel de DH, cache propia: una por hilo. */
    DhStore fork() {
        return new DhStore(world, level);
    }

    boolean worldChanged() {
        return Minecraft.getInstance().level != world;
    }

    void forget() {
        cache.clear();
    }

    /** Columna central del chunk. null si DH no pudo responder o algun bloque no se puede leer. */
    List<Layer<BlockState>> read(int chunkX, int chunkZ) {
        long start = System.nanoTime();
        DhApiResult<DhApiTerrainDataPoint[]> result = DhApi.Delayed.terrainRepo
            .getColumnDataAtBlockPos(level, chunkX * 16 + 8, chunkZ * 16 + 8, cache);
        Worker.TIMINGS.add(Timings.Phase.LEER, System.nanoTime() - start);
        if (!result.success) return null;
        List<Layer<BlockState>> layers = new ArrayList<>();
        if (result.payload == null) return layers;
        for (DhApiTerrainDataPoint p : result.payload) {
            if (p == null || p.blockStateWrapper == null || p.blockStateWrapper.isAir()) continue;
            if (!(p.blockStateWrapper.getWrappedMcObject() instanceof BlockState state)) return null;
            layers.add(new Layer<>(kind(state), p.bottomYBlockPos, p.topYBlockPos, state));
        }
        return layers;
    }

    private static Layer.Kind kind(BlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.WATER) return Layer.Kind.WATER;
        if (block == Blocks.SAND) return Layer.Kind.SAND;
        if (block == Blocks.SPONGE) return Layer.Kind.SPONGE;
        if (block == Blocks.WET_SPONGE) return Layer.Kind.WET_SPONGE;
        return Layer.Kind.OTHER;
    }

    boolean write(LevelChunk chunk) throws InterruptedException {
        long start = System.nanoTime();
        boolean ok = DhApi.Delayed.terrainRepo.overwriteChunkDataAsync(level, new Object[] {chunk, world}).success;
        Worker.TIMINGS.add(Timings.Phase.ESCRIBIR, System.nanoTime() - start); // sin la pausa
        Thread.sleep(MarFalsoConfig.INSTANCE.pausa.get()); // no saturar la cola de DH
        return ok;
    }
}