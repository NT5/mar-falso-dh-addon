package marfalso.core;

import java.util.function.IntBinaryOperator;

/** Cada cuantos bloques se calcula la altura en modo SEMILLA; entre puntos se interpola. */
public enum SeedGrid {
    FINA(4), MEDIA(8), GRUESA(16);

    private final int step;

    SeedGrid(int step) {
        this.step = step;
    }

    public int step() {
        return step;
    }

    /** Celdas por lado del chunk: hay un bioma por celda. */
    public int cells() {
        return 16 / step;
    }

    /** Alturas en las esquinas de las celdas; [i][j] esta en (originX + i*step, originZ + j*step). */
    public int[][] corners(int originX, int originZ, IntBinaryOperator height) {
        int[][] corners = new int[cells() + 1][cells() + 1];
        for (int i = 0; i <= cells(); i++)
            for (int j = 0; j <= cells(); j++)
                corners[i][j] = height.applyAsInt(originX + i * step, originZ + j * step);
        return corners;
    }
}
