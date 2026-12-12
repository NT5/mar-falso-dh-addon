package marfalso.core;

import java.util.List;

/** Altura de la semilla, fundida con el terreno real cuando lo hay cerca. */
public final class SeedBlend {
    private SeedBlend() {}

    public static <B> int height(int seedHeight, int x, int z, List<TerrainBlend.Sample<B>> samples) {
        double weights = 0, heights = 0, nearest = Double.MAX_VALUE;
        for (TerrainBlend.Sample<B> s : samples) {
            double d2 = Math.max(1, (s.x() - x) * (double) (s.x() - x) + (s.z() - z) * (double) (s.z() - z));
            weights += 1 / d2;
            heights += s.height() / d2;
            nearest = Math.min(nearest, d2);
        }
        double height = seedHeight;
        if (!samples.isEmpty()) {
            double fade = Math.min(1, Math.sqrt(nearest) / (TerrainBlend.REACH_CHUNKS * 16));
            height = heights / weights * (1 - fade) + seedHeight * fade;
        }
        return (int) Math.max(FakeDetector.FLOOR, Math.min(TerrainBlend.MAX_HEIGHT, Math.round(height)));
    }
}
