package marfalso.core;

import java.util.List;

/** Altura de una columna inventada a partir del terreno real que la rodea. */
public final class TerrainBlend {
    public static final int REACH_CHUNKS = 24;
    private static final int MAX_HEIGHT = 319;
    private static final double LIMITED_SINK = 0.3;

    private TerrainBlend() {}

    /** Cuanto puede hundirse hacia el fondo marino: 1 = del todo (por defecto), 0.3 = el terreno se mantiene alto. */
    public static double maxSink(boolean limited) {
        return limited ? LIMITED_SINK : 1;
    }

    /** x, z en bloques relativos al chunk; height = Y del bloque superior. */
    public record Sample<B>(int x, int z, int height, B block) {}

    /** block null: no hay terreno cerca, es mar. */
    public record Result<B>(int height, B block) {}

    public static <B> Result<B> column(int x, int z, List<Sample<B>> samples, double maxSink) {
        double weights = 0, heights = 0, nearest = Double.MAX_VALUE;
        B block = null;
        for (Sample<B> s : samples) {
            double d2 = Math.max(1, (s.x() - x) * (double) (s.x() - x) + (s.z() - z) * (double) (s.z() - z));
            weights += 1 / d2;
            heights += s.height() / d2;
            if (d2 < nearest) {
                nearest = d2;
                block = s.block();
            }
        }
        if (block == null) return new Result<>(FakeDetector.FLOOR, null);
        // cuanto mas lejos del terreno real, mas baja hacia el fondo marino (hasta maxSink)
        double fade = Math.min(maxSink,Math.sqrt(nearest) / (REACH_CHUNKS * 16));
        long height = Math.round(heights / weights * (1 - fade) + FakeDetector.FLOOR * fade);
        return new Result<>((int) Math.max(FakeDetector.FLOOR, Math.min(MAX_HEIGHT, height)), block);
    }
}