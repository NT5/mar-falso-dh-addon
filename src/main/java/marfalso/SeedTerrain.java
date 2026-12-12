package marfalso;

import java.util.List;
import marfalso.core.Bilinear;
import marfalso.core.SeedBlend;
import marfalso.core.SeedGrid;
import marfalso.core.Surface;
import marfalso.core.TerrainBlend;
import marfalso.core.Timings;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** Chunk inventado desde la semilla: altura en las esquinas de la rejilla, un bioma y bloque por celda. */
final class SeedTerrain {
    private SeedTerrain() {}

    static LevelChunk chunk(ClientLevel world, int cx, int cz, SeedWorldgen gen,
                            SeedGrid grid, List<TerrainBlend.Sample<BlockState>> samples) {
        int step = grid.step(), cells = grid.cells();
        int[][] heights = grid.corners(cx * 16, cz * 16,
            (x, z) -> SeedBlend.height(gen.height(x, z), x - cx * 16, z - cz * 16, samples));
        // el bioma del cliente es el que tiene las etiquetas y el color; el de los jars, la forma
        Registry<Biome> clientBiomes = world.registryAccess().registryOrThrow(Registries.BIOME);
        BlockState[][] ground = new BlockState[cells][cells];
        @SuppressWarnings("unchecked") Holder<Biome>[][] tint = new Holder[cells][cells];
        for (int i = 0; i < cells; i++)
            for (int j = 0; j < cells; j++) {
                long start = System.nanoTime();
                Holder<Biome> biome = gen.biome(cx * 16 + i * step + step / 2, cz * 16 + j * step + step / 2);
                Worker.TIMINGS.add(Timings.Phase.BIOMA, System.nanoTime() - start);
                ResourceKey<Biome> key = biome.unwrapKey().orElse(Biomes.PLAINS);
                Holder<Biome> known = clientBiomes.getHolder(key)
                    .<Holder<Biome>>map(h -> h).orElseGet(() -> clientBiomes.getHolderOrThrow(Biomes.PLAINS));
                tint[i][j] = known;
                ground[i][j] = block(Surface.of(key.location().toString(), known.is(BiomeTags.IS_OCEAN),
                    known.is(BiomeTags.IS_BEACH), known.is(BiomeTags.IS_BADLANDS), biome.value().getBaseTemperature()));
            }
        long start = System.nanoTime();
        LevelChunk chunk = ChunkFactory.empty(world, cx, cz);
        int quarts = step / 4; // los biomas del chunk van de 4 en 4 bloques
        chunk.fillBiomesFromNoise((x, y, z, sampler) -> tint[(x & 3) / quarts][(z & 3) / quarts], null);
        BlockState marker = Blocks.WET_SPONGE.defaultBlockState();
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++)
                ChunkFactory.fill(chunk, x, z, Bilinear.at(heights, step, x, z), ground[x / step][z / step], marker);
        ChunkFactory.finish(chunk);
        Worker.TIMINGS.add(Timings.Phase.BLOQUES, System.nanoTime() - start);
        return chunk;
    }

    private static BlockState block(Surface surface) {
        return (switch (surface) {
            case GRASS -> Blocks.GRASS_BLOCK;
            case SAND -> Blocks.SAND;
            case SNOW -> Blocks.SNOW_BLOCK;
            case TERRACOTTA -> Blocks.TERRACOTTA;
            case GRAVEL -> Blocks.GRAVEL;
            case STONE -> Blocks.STONE;
        }).defaultBlockState();
    }
}
