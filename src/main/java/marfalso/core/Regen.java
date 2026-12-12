package marfalso.core;

/** Si lo ya generado sirve o hay que borrarlo antes de seguir. */
public final class Regen {
    public enum Action { NONE, CLEAN }

    private Regen() {}

    public static Action decide(GenMode mode, long seed, Ledger previous) {
        if (previous == null || previous.size() == 0) return Action.NONE;
        boolean same = previous.mode() == mode && (mode == GenMode.MEZCLA || previous.seed() == seed);
        return same ? Action.NONE : Action.CLEAN;
    }
}
