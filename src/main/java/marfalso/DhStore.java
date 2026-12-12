package marfalso;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.interfaces.data.IDhApiTerrainDataCache;
import com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper;
import com.seibel.distanthorizons.api.objects.DhApiResult;
import com.seibel.distanthorizons.api.objects.data.DhApiTerrainDataPoint;
import java.util.ArrayList;
import java.util.List;
import marfalso.core.Layer;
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
        ClientLevel world = Minecraft.m_91087_().f_91073_;
        for (IDhApiLevelWrapper w : DhApi.Delayed.worldProxy.getAllLoadedLevelWrappers()) {
            if (w.getWrappedMcObject() == world && w.getDimensionName().contains("overworld")) return new DhStore(world, w);
        }
        return null;
    }

    boolean worldChanged() {
        return Minecraft.m_91087_().f_91073_ != world;
    }

    void forget() {
        cache.clear();
    }

    /** Columna central del chunk. null si DH no pudo responder o algun bloque no se puede leer. */
    List<Layer<BlockState>> read(int chunkX, int chunkZ) {
        DhApiResult<DhApiTerrainDataPoint[]> result = DhApi.Delayed.terrainRepo
            .getColumnDataAtBlockPos(level, chunkX * 16 + 8, chunkZ * 16 + 8, cache);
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
        Block block = state.m_60734_();
        if (block == Blocks.f_49990_) return Layer.Kind.WATER;
        if (block == Blocks.f_49992_) return Layer.Kind.SAND;
        if (block == Blocks.f_50056_) return Layer.Kind.SPONGE;
        return Layer.Kind.OTHER;
    }

    boolean write(LevelChunk chunk) throws InterruptedException {
        boolean ok = DhApi.Delayed.terrainRepo.overwriteChunkDataAsync(level, new Object[] {chunk, world}).success;
        Thread.sleep(MarFalsoConfig.INSTANCE.pausa.get()); // no saturar la cola de DH
        return ok;
    }
}