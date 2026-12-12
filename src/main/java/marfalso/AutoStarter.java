package marfalso;

import marfalso.core.AutoPolicy;
import net.minecraft.client.Minecraft;

/** Cada 2 s mira si el modo automatico debe arrancar solo o avisar; la decision vive en {@link AutoPolicy}. */
final class AutoStarter {
    private static final int CHECK_EVERY_TICKS = 40;
    private static final int WAIT_FOR_DH_TICKS = 600; // 30 s desde que se entra

    private final Worker worker;
    private int ticks;
    private boolean notified;
    private boolean inGame;

    AutoStarter(Worker worker) {
        this.worker = worker;
    }

    /** Entrar a un servidor o mundo: empieza una sesion nueva. */
    void onLogin() {
        ticks = 0;
        notified = false;
        inGame = true;
        worker.clearLastStop();
    }

    void onLogout() {
        inGame = false;
    }

    /** Llamar en cada tick del cliente. */
    void tick() {
        if (!inGame || Minecraft.getInstance().player == null || ++ticks % CHECK_EVERY_TICKS != 0) return;
        switch (AutoPolicy.decide(MarFalsoConfig.INSTANCE.automatico.get(), worker.isRunning(),
                DhStore.overworldReady(), worker.lastStop(), notified, ticks >= WAIT_FOR_DH_TICKS)) {
            case START -> worker.auto();
            case NOTIFY_INACTIVE -> {
                notified = true;
                Chat.say("Modo automatico inactivo. Activalo en los ajustes (/marfalso) o escribe /marfalso auto.");
            }
            case NOTIFY_NO_DH -> {
                notified = true;
                Chat.say("Inactivo: solo funciona en el Overworld con Distant Horizons cargado, y ahora no lo esta.");
            }
            case NONE -> { }
        }
    }
}
