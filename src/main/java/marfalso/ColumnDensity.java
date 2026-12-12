package marfalso;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;

/**
 * Copia de la densidad que calcula una vez por columna lo que el juego marca como 2D (flat_cache, cache_2d):
 * continentes, erosion y splines. Sin un NoiseChunk esos marcadores no guardan nada. No es segura entre hilos.
 */
final class ColumnDensity {
    private ColumnDensity() {}

    static DensityFunction of(DensityFunction density) {
        return density.mapAll(function -> {
            if (!(function instanceof DensityFunctions.MarkerOrMarked marker)) return function;
            // Marker.Type no es visible fuera de su paquete; su nombre serializado si
            String type = ((StringRepresentable) (Object) marker.type()).getSerializedName();
            return type.equals("flat_cache") || type.equals("cache_2d") ? new PerColumn(marker.wrapped()) : function;
        });
    }

    private static final class PerColumn implements DensityFunction.SimpleFunction {
        private final DensityFunction wrapped;
        private boolean known;
        private int x, z;
        private double value;

        PerColumn(DensityFunction wrapped) {
            this.wrapped = wrapped;
        }

        @Override
        public double compute(DensityFunction.FunctionContext context) {
            if (!known || x != context.blockX() || z != context.blockZ()) {
                x = context.blockX();
                z = context.blockZ();
                // en y = 0, como la FlatCache del juego
                value = wrapped.compute(new DensityFunction.SinglePointContext(x, 0, z));
                known = true;
            }
            return value;
        }

        @Override
        public double minValue() {
            return wrapped.minValue();
        }

        @Override
        public double maxValue() {
            return wrapped.maxValue();
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            throw new UnsupportedOperationException("solo en memoria");
        }
    }
}
