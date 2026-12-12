package marfalso.core;

import java.util.function.IntToDoubleFunction;

/** Suelo de una columna alineada a la rejilla de ruido: baja de esquina en esquina y para en el primer solido. */
public final class ColumnSurface {
    private ColumnSurface() {}

    /** El bloque solido mas alto (densidad > 0), o minY - 1 si no hay ninguno. */
    public static int height(IntToDoubleFunction density, int minY, int maxY, int cellHeight) {
        double above = density.applyAsDouble(maxY);
        for (int y = maxY - cellHeight; y >= minY; y -= cellHeight) {
            double below = density.applyAsDouble(y);
            // el juego interpola en linea recta entre las esquinas de la celda
            for (int t = cellHeight - 1; t >= 0; t--)
                if (below + (above - below) * t / cellHeight > 0) return y + t;
            above = below;
        }
        return minY - 1;
    }
}
