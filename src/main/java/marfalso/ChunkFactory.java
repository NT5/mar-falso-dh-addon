package marfalso;

import java.util.List;
import marfalso.core.FakeDetector;
import marfalso.core.TerrainBlend;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Construye los chunks que se le entregan a DH. */
final class ChunkFactory {
    private static final int SEA_TOP = 62;

    private ChunkFactory() {}

    static LevelChunk empty(ClientLevel world, int cx, int cz) {
        return new LevelChunk(world, new ChunkPos(cx, cz));
    }

    /** Sin muestras sale mar. La capa de esponja del fondo marca el chunk como inventado. */
    static LevelChunk terrain(ClientLevel world, int cx, int cz, List<TerrainBlend.Sample<BlockState>> samples,
                              double maxSink) {
        LevelChunk chunk = empty(world, cx, cz);
        BlockState water = Blocks.WATER.defaultBlockState(), sand = Blocks.SAND.defaultBlockState(),
            marker = Blocks.SPONGE.defaultBlockState();
        LevelChunkSection[] sections = chunk.getSections();
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) {
                TerrainBlend.Result<BlockState> column = TerrainBlend.column(x, z, samples, maxSink);
                BlockState ground = column.block() == null ? sand : column.block();
                int top = Math.max(column.height(), SEA_TOP);
                for (int y = FakeDetector.FLOOR; y <= top; y++) {
                    BlockState state = y == FakeDetector.FLOOR ? marker : y <= column.height() ? ground : water;
                    sections[chunk.getSectionIndex(y)].setBlockState(x, y & 15, z, state);
                }
            }
        for (LevelChunkSection section : sections) section.recalcBlockCounts();
        return chunk;
    }
}