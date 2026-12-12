package marfalso.core;

/** Plazo para tirar datos guardados. El reloj lo pone quien llama (System.nanoTime). */
public final class Expiry {
    private final long delay;
    private long since;

    public Expiry(long delay) {
        this.delay = delay;
    }

    public void renew(long now) {
        since = now;
    }

    public boolean due(long now) {
        return now - since >= delay; // restando: nanoTime puede dar la vuelta
    }
}
