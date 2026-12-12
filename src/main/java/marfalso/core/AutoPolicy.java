package marfalso.core;

/** Decide que hacer con el modo automatico cada vez que el supervisor mira el estado. */
public final class AutoPolicy {
    public enum Action { NONE, START, NOTIFY_INACTIVE, NOTIFY_NO_DH, NOTIFY_NO_SEED }

    private AutoPolicy() {}

    /**
     * @param lastStop        por que paro la ultima vez en esta sesion; null si no ha parado
     * @param seedMissing      modo SEMILLA sin semilla para este servidor
     * @param notified        ya se aviso en esta sesion
     * @param waitedLongEnough paso el plazo de espera a que DH cargue
     */
    public static Action decide(boolean enabled, boolean running, boolean dhReady, boolean seedMissing, StopReason lastStop,
                                boolean notified, boolean waitedLongEnough) {
        if (running) return Action.NONE;
        if (!dhReady) return waitedLongEnough && !notified ? Action.NOTIFY_NO_DH : Action.NONE;
        if (enabled && seedMissing) return notified ? Action.NONE : Action.NOTIFY_NO_SEED;
        if (enabled && (lastStop == null || lastStop.restartable())) return Action.START;
        // aqui lastStop == null implica !enabled (si estuviera activo ya habria arrancado)
        if (lastStop == null && !notified) return Action.NOTIFY_INACTIVE;
        return Action.NONE;
    }
}
