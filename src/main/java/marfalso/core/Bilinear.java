package marfalso.core;

/** Interpolacion en una rejilla: grid[i][j] vale en el punto (i*step, j*step). */
public final class Bilinear {
    private Bilinear() {}

    public static int at(int[][] grid, int step, int x, int z) {
        // en el borde derecho se usa la ultima celda
        int i = Math.min(x / step, grid.length - 2), j = Math.min(z / step, grid[0].length - 2);
        double fx = (x - i * step) / (double) step, fz = (z - j * step) / (double) step;
        double near = grid[i][j] * (1 - fz) + grid[i][j + 1] * fz;
        double far = grid[i + 1][j] * (1 - fz) + grid[i + 1][j + 1] * fz;
        return (int) Math.round(near * (1 - fx) + far * fx);
    }
}
