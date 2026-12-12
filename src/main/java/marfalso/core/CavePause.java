package marfalso.core;

/** Bajo tierra el terreno lejano no se ve: el modo automatico espera. */
public final class CavePause {
    private CavePause() {}

    /** @param skyLight luz del cielo (0 a 15) donde estan los ojos del jugador */
    public static boolean pause(boolean enabled, int skyLight) {
        return enabled && skyLight == 0;
    }
}
