package marfalso;

import java.util.List;
import marfalso.core.Bilinear;
import marfalso.core.SeedBlend;
import marfalso.core.Surface;
import marfalso.core.TerrainBlend;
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

/** Chunk inventado desde la semilla: altura en rejilla de 4 bloques, bioma y bloque por celda de 4x4. */
final class SeedTerrain {
    private static final int STEP = 4;

    private SeedTerrain() {}

    static LevelChunk chunk(ClientLevel world, int cx, int cz, SeedWorldgen gen,
                            List<TerrainBlend.Sample<BlockState>> samples) {
        int[][] heights = new int[5][5];
        for (int i = 0; i < 5; i++)
            for (int j = 0; j < 5; j++)
                heights[i][j] = SeedBlend.height(gen.height(cx * 16 + i * STEP, cz * 16 + j * STEP),
                    i * STEP, j * STEP, samples);
        // el bioma del cliente es el que tiene las etiquetas y el color; el de los jars, la forma
        Registry<Biome> clientBiomes = world.registryAccess().registryOrThrow(Registries.BIOME);
        BlockState[][] ground = new BlockState[4][4];
        @SuppressWarnings("unchecked") Holder<Biome>[][] tint = new Holder[4][4];
        for (int i = 0; i < 4; i++)
            for (int j = 0; j < 4; j++) {
                Holder<Biome> biome = gen.biome(cx * 16 + i * STEP + 2, cz * 16 + j * STEP + 2);
                ResourceKey<Biome> key = biome.unwrapKey().orElse(Biomes.PLAINS);
                Holder<Biome> known = clientBiomes.getHolder(key)
                    .<Holder<Biome>>map(h -> h).orElseGet(() -> clientBiomes.getHolderOrThrow(Biomes.PLAINS));
                tint[i][j] = known;
                ground[i][j] = block(Surface.of(key.location().toString(), known.is(BiomeTags.IS_OCEAN),
                    known.is(BiomeTags.IS_BEACH), known.is(BiomeTags.IS_BADLANDS), biome.value().getBaseTemperature()));
            }
        LevelChunk chunk = ChunkFactory.empty(world, cx, cz);
        chunk.fillBiomesFromNoise((x, y, z, sampler) -> tint[x & 3][z & 3], null);
        BlockState marker = Blocks.WET_SPONGE.defaultBlockState();
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++)
                ChunkFactory.fill(chunk, x, z, Bilinear.at(heights, STEP, x, z), ground[x / STEP][z / STEP], marker);
        ChunkFactory.finish(chunk);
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
