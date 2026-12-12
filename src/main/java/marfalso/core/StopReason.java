package marfalso.core;

/** Por que se detuvo una pasada del modo automatico. */
public enum StopReason {
    USER("lo detuviste con /marfalso parar", false),
    CAP("llego al tope de escrituras de una pasada", true),
    WORLD_CHANGED("cambiaste de mundo o dimension", true),
    NO_PLAYER("saliste del mundo", true),
    ERROR("hubo un error (mira el log)", false),
    SETTINGS_CHANGED("cambiaste el modo de generacion o la semilla", true);

    private final String text;
    private final boolean restartable;

    StopReason(String text, boolean restartable) {
        this.text = text;
        this.restartable = restartable;
    }

    /** Frase corta para el jugador. */
    public String text() {
        return text;
    }

    /** Si el modo automatico puede arrancar solo despues de esta parada. */
    public boolean restartable() {
        return restartable;
    }
}
