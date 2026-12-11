package marfalso;

import marfalso.core.FakeDetector;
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

    static LevelChunk sea(ClientLevel world, int cx, int cz) {
        LevelChunk chunk = empty(world, cx, cz);
        BlockState water = Blocks.f_49990_.m_49966_(), sand = Blocks.f_49992_.m_49966_();
        LevelChunkSection[] sections = chunk.m_7103_();
        for (int y = FakeDetector.FLOOR; y <= SEA_TOP; y++) {
            LevelChunkSection section = sections[chunk.m_151564_(y)];
            for (int x = 0; x < 16; x++)
                for (int z = 0; z < 16; z++)
                    section.m_62986_(x, y & 15, z, y == FakeDetector.FLOOR ? sand : water);
        }
        for (LevelChunkSection section : sections) section.m_63018_();
        return chunk;
    }
}