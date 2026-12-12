package marfalso;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import marfalso.core.BatchRunner;
import marfalso.core.Column;
import marfalso.core.FakeDetector;
import marfalso.core.Layer;
import marfalso.core.Limits;
import marfalso.core.Ring;
import marfalso.core.StopReason;
import marfalso.core.TerrainBlend;
import marfalso.core.ViewCone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;

/** Una sola pasada a la vez, en segundo plano; cada lote se reparte entre los hilos configurados. */
final class Worker {
    private static final int MAX_WRITES = 60000; // tope por pasada, para no llenar el disco sin querer

    /** Trabajo sobre un chunk (coordenadas de chunk). 1 = genero, 0 = nada que hacer, -1 = DH fallo. */
    private interface Step {
        int apply(DhStore store, Sampler sampler, int x, int z) throws InterruptedException;
    }

    /** Lo que usa un hilo: caches propias, porque no se sabe si las de DH toleran varios hilos. */
    private record Slot(DhStore store, Sampler sampler) {}

    private final BatchRunner runner = new BatchRunner();
    private final List<Slot> slots = new ArrayList<>(); // solo la toca el hilo de la pasada
    private Thread thread;
    private volatile boolean stop;
    private volatile StopReason lastStop;

    void stop() {
        stop = true;
        lastStop = StopReason.USER; // aunque no haya pasada: que el supervisor no la reinicie contra la voluntad del jugador
    }

    boolean isRunning() {
        return thread != null && thread.isAlive();
    }

    /** Por que paro la ultima pasada automatica; null si no ha parado desde el ultimo clearLastStop. */
    StopReason lastStop() {
        return lastStop;
    }

    void clearLastStop() {
        lastStop = null;
    }

    private DhStore open() {
        if (isRunning()) { Chat.say("Ya hay una pasada en curso. Usa /marfalso parar"); return null; }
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
        lastStop = null;
        Chat.say("Modo automatico: genero hacia donde miras. /marfalso parar para detener.");
        run(() -> follow(store));
    }

    /** Reparte los chunks entre los hilos configurados y espera a que terminen. */
    private BatchRunner.Tally batch(DhStore store, List<int[]> chunks, Step step) throws Exception {
        int threads = MarFalsoConfig.INSTANCE.hilos.get();
        while (slots.size() < Math.min(threads, chunks.size())) {
            DhStore own = store.fork();
            slots.add(new Slot(own, new Sampler(own)));
        }
        return runner.run(chunks, threads, () -> stop, (slot, chunk) -> {
            Slot s = slots.get(slot);
            return step.apply(s.store(), s.sampler(), chunk[0], chunk[1]);
        });
    }

    /** Un dato viejo en cache podria hacer pisar terreno recien explorado. */
    private void forgetAll() {
        for (Slot s : slots) {
            s.store().forget();
            s.sampler().forget();
        }
    }

    /** Lotes pequenos para que el siguiente lote siga la mirada actual. */
    private void follow(DhStore store) {
        slots.clear();
        int radius = 0;
        List<int[]> offsets = List.of();
        Set<Long> done = new HashSet<>();
        int written = 0;
        StopReason why;
        try {
            while (true) {
                if (stop) { why = StopReason.USER; break; }
                if (written >= MAX_WRITES) { why = StopReason.CAP; break; }
                if (store.worldChanged()) { why = StopReason.WORLD_CHANGED; break; }
                LocalPlayer player = Minecraft.getInstance().player;
                if (player == null) { why = StopReason.NO_PLAYER; break; }
                if (radius != MarFalsoConfig.INSTANCE.radio.get()) offsets = Ring.offsets(Limits.SAFE_RADIUS, radius = MarFalsoConfig.INSTANCE.radio.get());
                int cx = player.chunkPosition().x, cz = player.chunkPosition().z;
                double yaw = player.getYRot();
                forgetAll();
                List<int[]> chunks = new ArrayList<>();
                int reached = 0;
                for (int[] o : offsets) {
                    if (chunks.size() >= MarFalsoConfig.INSTANCE.lote.get() || stop) break;
                    if (!ViewCone.visible(o[0], o[1], yaw)) continue;
                    int x = cx + o[0], z = cz + o[1];
                    if (!done.add(ChunkPos.asLong(x, z))) continue;
                    chunks.add(new int[] {x, z});
                    reached = o[2];
                }
                if (chunks.isEmpty()) {
                    Thread.sleep(500);
                    continue;
                }
                BatchRunner.Tally tally = batch(store, chunks, this::fillOne);
                written += tally.done();
                if (MarFalsoConfig.INSTANCE.verbose.get()) Chat.show("auto: +" + tally.done() + " (total " + written + "), revisados "
                    + done.size() + ", a " + (int) Math.sqrt(reached) + "/" + radius + " chunks, fallos " + tally.failed()
                    + ", hilos " + MarFalsoConfig.INSTANCE.hilos.get(), true);
            }
            Chat.say("Modo automatico detenido: " + why.text() + ". Chunks generados: " + written);
        } catch (Throwable e) {
            why = StopReason.ERROR;
            Chat.say("Error, me detengo: " + e + ". Chunks generados: " + written);
            e.printStackTrace();
        }
        lastStop = why;
    }

    void pass(int radius, boolean clear) {
        DhStore store = open();
        if (store == null) return;
        LocalPlayer player = Minecraft.getInstance().player;
        int cx = player.chunkPosition().x, cz = player.chunkPosition().z;
        // al limpiar se puede ir hasta el jugador: solo se toca lo que se reconoce como falso
        List<int[]> offsets = Ring.offsets(clear ? 0 : Limits.SAFE_RADIUS, radius);
        Chat.say((clear ? "Limpiando " : "Revisando ") + offsets.size() + " chunks en segundo plano...");
        run(() -> sweep(store, offsets, cx, cz, clear));
    }

    private void sweep(DhStore store, List<int[]> offsets, int cx, int cz, boolean clear) {
        slots.clear();
        int checked = 0, changed = 0, failed = 0;
        String what = clear ? " borrados" : " generados";
        Step step = clear ? (s, sampler, x, z) -> clearOne(s, x, z) : this::fillOne;
        try {
            while (checked < offsets.size() && !stop && changed < MAX_WRITES && !store.worldChanged()) {
                forgetAll();
                int to = Math.min(offsets.size(), checked + MarFalsoConfig.INSTANCE.lote.get());
                List<int[]> chunks = new ArrayList<>();
                for (int[] o : offsets.subList(checked, to)) chunks.add(new int[] {cx + o[0], cz + o[1]});
                BatchRunner.Tally tally = batch(store, chunks, step);
                checked = to; // si se paro a mitad del lote, "revisados" cuenta de mas hasta un lote
                changed += tally.done();
                failed += tally.failed();
                Chat.show(checked + " revisados, " + changed + what, !MarFalsoConfig.INSTANCE.verbose.get());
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
        double sink = TerrainBlend.maxSink(MarFalsoConfig.INSTANCE.terrenoAlto.get());
        return store.write(ChunkFactory.terrain(store.world, x, z, sampler.around(x, z), sink)) ? 1 : -1;
    }

    /** Reemplaza lo falso por un chunk vacio. 1 = borrado, 0 = no era falso, -1 = DH fallo. */
    private int clearOne(DhStore store, int x, int z) throws InterruptedException {
        List<Layer<BlockState>> column = store.read(x, z);
        if (column == null) return -1;
        if (FakeDetector.classify(column) != Column.FAKE) return 0;
        return store.write(ChunkFactory.empty(store.world, x, z)) ? 1 : -1;
    }
}
