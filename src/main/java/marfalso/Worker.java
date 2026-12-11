package marfalso;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import marfalso.core.Column;
import marfalso.core.FakeDetector;
import marfalso.core.Layer;
import marfalso.core.Ring;
import marfalso.core.ViewCone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;

/** Una sola pasada a la vez, en segundo plano. */
final class Worker {
    private static final int MAX_WRITES = 60000; // tope por pasada, para no llenar el disco sin querer
    // dentro de MIN_RADIUS el servidor manda el terreno real: ahi no se escribe nunca
    private static final int MIN_RADIUS = 14;

    private Thread thread;
    private volatile boolean stop;

    void stop() {
        stop = true;
    }

    private DhStore open() {
        if (thread != null && thread.isAlive()) { Chat.say("Ya hay una pasada en curso. Usa /marfalso parar"); return null; }
        DhStore store = DhStore.overworld();
        if (store == null) Chat.say("Solo funciona en el Overworld con Distant Horizons cargado.");
        return store;
    }

    private void run(Runnable job) {
        stop = false;
        thread = new Thread(job, "marfalso");
        thread.setDaemon(true);
        thread.start();
    }

    void auto() {
        DhStore store = open();
        if (store == null) return;
        Chat.say("Modo automatico: genero hacia donde miras. /marfalso parar para detener.");
        run(() -> follow(store));
    }

    /** Lotes pequenos para que el siguiente lote siga la mirada actual. */
    private void follow(DhStore store) {
        int radius = 0;
        List<int[]> offsets = List.of();
        Set<Long> done = new HashSet<>();
        int written = 0;
        Sampler sampler = new Sampler(store);
        try {
            while (!stop && written < MAX_WRITES && !store.worldChanged()) {
                LocalPlayer player = Minecraft.m_91087_().f_91074_;
                if (player == null) break;
                if (radius != Config.RADIUS.get()) offsets = Ring.offsets(MIN_RADIUS, radius = Config.RADIUS.get());
                int cx = player.m_146902_().f_45578_, cz = player.m_146902_().f_45579_;
                double yaw = player.m_146908_();
                store.forget(); // un dato viejo en cache podria hacer pisar terreno recien explorado
                sampler.forget();
                int batch = 0, made = 0, failed = 0, reached = 0;
                for (int[] o : offsets) {
                    if (batch >= Config.BATCH.get() || stop) break;
                    if (!ViewCone.visible(o[0], o[1], yaw)) continue;
                    int x = cx + o[0], z = cz + o[1];
                    if (!done.add(ChunkPos.m_45589_(x, z))) continue;
                    batch++;
                    reached = o[2];
                    int outcome = fillOne(store, sampler, x, z);
                    if (outcome == 1) made++;
                    else if (outcome == -1) failed++;
                }
                written += made;
                if (batch == 0) Thread.sleep(500);
                else if (Config.VERBOSE.get()) Chat.show("auto: +" + made + " (total " + written + "), revisados "
                    + done.size() + ", a " + (int) Math.sqrt(reached) + "/" + radius + " chunks, fallos " + failed, true);
            }
            Chat.say("Modo automatico detenido. Chunks generados: " + written);
        } catch (Throwable e) {
            Chat.say("Error, me detengo: " + e);
            e.printStackTrace();
        }
    }

    void pass(int radius, boolean clear) {
        DhStore store = open();
        if (store == null) return;
        LocalPlayer player = Minecraft.m_91087_().f_91074_;
        int cx = player.m_146902_().f_45578_, cz = player.m_146902_().f_45579_;
        // al limpiar se puede ir hasta el jugador: solo se toca lo que se reconoce como falso
        List<int[]> offsets = Ring.offsets(clear ? 0 : MIN_RADIUS, radius);
        Chat.say((clear ? "Limpiando " : "Revisando ") + offsets.size() + " chunks en segundo plano...");
        run(() -> sweep(store, offsets, cx, cz, clear));
    }

    private void sweep(DhStore store, List<int[]> offsets, int cx, int cz, boolean clear) {
        int checked = 0, changed = 0, failed = 0;
        String what = clear ? " borrados" : " generados";
        Sampler sampler = new Sampler(store);
        try {
            for (int[] o : offsets) {
                if (stop || changed >= MAX_WRITES || store.worldChanged()) break;
                if (checked % 200 == 0) {
                    store.forget();
                    sampler.forget();
                }
                int x = cx + o[0], z = cz + o[1];
                int outcome = clear ? clearOne(store, x, z) : fillOne(store, sampler, x, z);
                checked++;
                if (outcome == 1) changed++;
                else if (outcome == -1) failed++;
                if (checked % 500 == 0) Chat.show(checked + " revisados, " + changed + what, !Config.VERBOSE.get());
            }
            Chat.say("Listo. " + changed + what + ", " + checked + " revisados, fallos: " + failed);
        } catch (Throwable e) {
            Chat.say("Error, me detengo: " + e);
            e.printStackTrace();
        }
    }

    /** 1 = genero, 0 = ya habia algo, -1 = DH fallo (no se escribe). */
    private int fillOne(DhStore store, Sampler sampler, int x, int z) throws InterruptedException {
        List<Layer<BlockState>> column = store.read(x, z);
        if (column == null) return -1;
        if (FakeDetector.classify(column) != Column.EMPTY) return 0;
        return store.write(ChunkFactory.terrain(store.world, x, z, sampler.around(x, z))) ? 1 : -1;
    }

    /** Reemplaza lo falso por un chunk vacio. 1 = borrado, 0 = no era falso, -1 = DH fallo. */
    private int clearOne(DhStore store, int x, int z) throws InterruptedException {
        List<Layer<BlockState>> column = store.read(x, z);
        if (column == null) return -1;
        if (FakeDetector.classify(column) != Column.FAKE) return 0;
        return store.write(ChunkFactory.empty(store.world, x, z)) ? 1 : -1;
    }
}