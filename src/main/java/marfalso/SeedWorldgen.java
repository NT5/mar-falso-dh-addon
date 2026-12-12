package marfalso;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import marfalso.core.ColumnSurface;
import marfalso.core.HeightCache;
import marfalso.core.Timings;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.resource.ResourcePackLoader;

/** Worldgen armado en el cliente desde los jars; firmas comprobadas con javap en 1.20.1-47.3.10. */
final class SeedWorldgen {
    private static SeedWorldgen cached;

    private final long seed;
    private final ClientLevel world;
    private final ChunkGenerator generator;
    private final BiomeSource biomes;
    private final RandomState random;
    private final HeightCache heights = new HeightCache(200_000);
    private final NoiseSettings noiseSettings;
    private final ThreadLocal<DensityFunction> density;

    private SeedWorldgen(long seed, ClientLevel world) throws ReflectiveOperationException {
        this.seed = seed;
        this.world = world;
        List<PackResources> packs = new ArrayList<>();
        packs.add(ServerPacksSource.createVanillaPackSource());
        for (IModFileInfo mod : ModList.get().getModFiles()) {
            if (mod.getMods().stream().anyMatch(m -> m.getModId().equals("minecraft"))) continue;
            packs.add(ResourcePackLoader.createPackForMod(mod));
        }
        try (MultiPackResourceManager resources = new MultiPackResourceManager(PackType.SERVER_DATA, packs)) {
            LayeredRegistryAccess<RegistryLayer> layers = RegistryLayer.createRegistryAccess();
            layers = layers.replaceFrom(RegistryLayer.WORLDGEN, RegistryDataLoader.load(resources,
                layers.getAccessForLoading(RegistryLayer.WORLDGEN), RegistryDataLoader.WORLDGEN_REGISTRIES));
            layers = layers.replaceFrom(RegistryLayer.DIMENSIONS, RegistryDataLoader.load(resources,
                layers.getAccessForLoading(RegistryLayer.DIMENSIONS), RegistryDataLoader.DIMENSION_REGISTRIES));
            RegistryAccess.Frozen access = layers.compositeAccess();
            // Terralith trae dimension/overworld.json; vanilla sola sale del preset normal
            Registry<LevelStem> stems = access.registryOrThrow(Registries.LEVEL_STEM);
            LevelStem stem = stems.getOptional(LevelStem.OVERWORLD).orElseGet(() -> access
                .registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)
                .createWorldDimensions().get(LevelStem.OVERWORLD).orElseThrow());
            generator = stem.generator();
            if (!(generator instanceof NoiseBasedChunkGenerator noise))
                throw new IllegalStateException("el generador del Overworld no es de ruido: " + generator);
            applyTerraBlender(access);
            biomes = generator.getBiomeSource();
            random = RandomState.create(noise.generatorSettings().value(),
                access.lookupOrThrow(Registries.NOISE), seed);
            noiseSettings = noise.generatorSettings().value().noiseSettings().clampToHeightAccessor(world);
            density = ThreadLocal.withInitial(() -> ColumnDensity.of(random.router().finalDensity()));
        }
    }

    /** TerraBlender mete los biomas de BOP al arrancar un servidor; en el cliente hay que pedirlo. */
    private void applyTerraBlender(RegistryAccess access) throws ReflectiveOperationException {
        if (!ModList.get().isLoaded("terrablender")) return;
        Class.forName("terrablender.util.LevelUtils")
            .getMethod("initializeBiomes", RegistryAccess.class, Holder.class, ResourceKey.class,
                ChunkGenerator.class, long.class)
            // la dimension del cliente trae las etiquetas que TerraBlender mira
            .invoke(null, access, (Holder<DimensionType>) world.dimensionTypeRegistration(), LevelStem.OVERWORLD,
                generator, seed);
    }

    /** Cargar tarda: se hace una vez por semilla y mundo. */
    static synchronized SeedWorldgen forSeed(long seed, ClientLevel world) {
        if (cached == null || cached.seed != seed || cached.world != world) {
            try {
                cached = new SeedWorldgen(seed, world);
                Chat.say(cached.selfCheck());
            } catch (Exception e) {
                throw new IllegalStateException("No pude armar el worldgen: " + e, e);
            }
        }
        return cached;
    }

    /** Cada pasada empieza sin alturas guardadas: asi los tiempos de dos pasadas se pueden comparar. */
    static synchronized void forgetHeights() {
        if (cached != null) cached.heights.clear();
    }

    /** Altura del suelo (bajo el agua, el lecho). */
    int height(int x, int z) {
        return heights.get(x, z, this::computeHeight);
    }

    private int computeHeight(int x, int z) {
        long start = System.nanoTime();
        // la rejilla solo pide multiplos de 4: ahi una columna de ruido basta
        int height = Math.floorMod(x, noiseSettings.getCellWidth()) == 0 && Math.floorMod(z, noiseSettings.getCellWidth()) == 0
            ? columnHeight(x, z) : gameHeight(x, z);
        Worker.TIMINGS.add(Timings.Phase.ALTURA, System.nanoTime() - start);
        return height;
    }

    private int columnHeight(int x, int z) {
        DensityFunction column = density.get();
        return ColumnSurface.height(y -> column.compute(new DensityFunction.SinglePointContext(x, y, z)),
            noiseSettings.minY(), noiseSettings.minY() + noiseSettings.height(), noiseSettings.getCellHeight());
    }

    private int gameHeight(int x, int z) {
        return generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, world, random) - 1;
    }

    /** Compara el atajo con el juego en columnas sueltas: es la unica forma de saber si vale en este worldgen. */
    String selfCheck() {
        Random spots = new Random(1);
        int equal = 0, worst = 0, total = 64;
        long fast = 0, game = 0;
        for (int i = 0; i < total; i++) {
            int x = (spots.nextInt(2000) - 1000) * 16, z = (spots.nextInt(2000) - 1000) * 16;
            long start = System.nanoTime();
            int mine = columnHeight(x, z);
            long middle = System.nanoTime();
            int theirs = gameHeight(x, z);
            game += System.nanoTime() - middle;
            fast += middle - start;
            if (mine == theirs) equal++;
            worst = Math.max(worst, Math.abs(mine - theirs));
        }
        return String.format(Locale.ROOT, "alturas: %d/%d iguales al juego, diferencia maxima %d; %.2f ms contra %.2f ms",
            equal, total, worst, fast / 1e6 / total, game / 1e6 / total);
    }

    Holder<Biome> biome(int x, int z) {
        return biomes.getNoiseBiome(x >> 2, generator.getSeaLevel() >> 2, z >> 2, random.sampler());
    }
}
