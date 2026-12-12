package marfalso.core;

/** Rangos de las opciones del usuario; fuera de ellos el modo automatico no avanza o falla. */
public final class Limits {
    /** Tope del radio interior (chunks) donde no se escribe; con menos distancia de vision es menor. */
    public static final int SAFE_RADIUS = 14;

    /** Desde donde se rellena: lo que el jugador ve lo dibuja el juego, y mas alla de ahi solo DH. */
    public static int innerRadius(int viewDistance) {
        return Math.min(SAFE_RADIUS, viewDistance);
    }

    public static final int RADIUS_MIN = 16, RADIUS_MAX = 256, RADIUS_DEFAULT = 256;
    public static final int PAUSE_MIN = 0, PAUSE_MAX = 200, PAUSE_DEFAULT = 5;
    public static final int BATCH_MIN = 20, BATCH_MAX = 2000, BATCH_DEFAULT = 200;
    public static final int THREADS_MIN = 1, THREADS_MAX = 8, THREADS_DEFAULT = 1;

    private Limits() {}
}
