package marfalso;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import marfalso.core.BatchRunner;
import marfalso.core.CavePause;
import marfalso.core.Column;
import marfalso.core.Expiry;
import marfalso.core.FakeDetector;
import marfalso.core.GenMode;
import marfalso.core.Layer;
import marfalso.core.Ledger;
import marfalso.core.Regen;
import marfalso.core.Limits;
import marfalso.core.Ring;
import marfalso.core.StopReason;
import marfalso.core.TerrainBlend;
import marfalso.core.Timings;
import marfalso.core.ViewCone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** Una sola pasada a la vez, en segundo plano; cada lote se reparte entre los hilos configurados. */
final class Worker {
    private static final int MAX_WRITES = 60000; // tope por pasada, para no llenar el disco sin querer
    static final Timings TIMINGS = new Timings();

    /** Trabajo sobre un chunk (coordenadas de chunk). 1 = genero, 0 = nada que hacer, -1 = DH fallo. */
    private interface Step {
        int apply(DhStore store, Sampler sampler, int x, int z) throws InterruptedException;
    }

    /** Lo que usa un hilo: caches propias, porque no se sabe si las de DH toleran varios hilos. */
    private record Slot(DhStore store, Sampler sampler) {}

    /** Ajustes que deciden de donde sale el terreno. */
    private record Settings(GenMode mode, long seed) {
        /** null si el modo es SEMILLA y no hay semilla para este servidor. */
        static Settings current() {
            GenMode mode = MarFalsoConfig.INSTANCE.generacion.get();
            if (mode == GenMode.MEZCLA) return new Settings(mode, 0);
            OptionalLong seed = SeedStore.seed(SeedStore.key());
            return seed.isPresent() ? new Settings(mode, seed.getAsLong()) : null;
        }
    }

    private final BatchRunner runner = new BatchRunner();
    private final List<Slot> slots = new ArrayList<>(); // solo la toca el hilo de la pasada
    private final Map<Long, Optional<Layer<BlockState>>> surfaces = new ConcurrentHashMap<>(); // muestras reales
    private final Expiry surfacesAge = new Expiry(60_000_000_000L); // nanos; solo para el modo automatico
    private Settings settings; // los de la pasada en curso
    private String key; // servidor de la pasada; null en mundo local (el registro no se guarda)
    private Ledger ledger;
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

    /** Fija los ajustes de la pasada. false si no se puede generar. */
    private boolean prepare() {
        Settings now = Settings.current();
        if (now == null) {
            Chat.say("Modo SEMILLA sin semilla (solo multijugador): escribe /marfalso semilla.");
            return false;
        }
        settings = now;
        key = SeedStore.key();
        return true;
    }

    private void save() {
        if (key != null && ledger != null) SeedStore.saveLedger(key, ledger);
    }

    /** Borra lo inventado con otro modo u otra semilla. false si no termino. */
    private boolean regen(DhStore store) throws Exception {
        // aqui y no en prepare(): el archivo puede ser grande y esto no es el hilo del juego
        Ledger saved = key == null ? null : SeedStore.loadLedger(key);
        ledger = saved != null ? saved : new Ledger(settings.mode(), settings.seed());
        if (Regen.decide(settings.mode(), settings.seed(), ledger) == Regen.Action.NONE) {
            if (ledger.size() == 0) ledger.clear(settings.mode(), settings.seed());
            return true;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;
        int px = player.chunkPosition().x, pz = player.chunkPosition().z;
        List<int[]> old = new ArrayList<>();
        for (long c : ledger.chunks()) old.add(new int[] {ChunkPos.getX(c), ChunkPos.getZ(c)});
        old.sort(Comparator.comparingLong(c -> (long) (c[0] - px) * (c[0] - px) + (long) (c[1] - pz) * (c[1] - pz)));
        Chat.say("Cambio el modo o la semilla: borro " + old.size() + " chunks inventados. Lo de versiones anteriores "
            + "del mod no esta anotado: usa /marfalso limpiar <radio>.");
        List<int[]> failed = Collections.synchronizedList(new ArrayList<>());
        // lo cargado es real y DH lo reescribe: borrarlo a la vez podria pisarlo
        Step erase = (s, sampler, x, z) -> {
            if (s.world.getChunkSource().hasChunk(x, z)) return 0;
            int result = clearOne(s, x, z);
            if (result == -1) failed.add(new int[] {x, z});
            return result;
        };
        for (int from = 0; from < old.size(); ) {
            if (stop || store.worldChanged()) return false;
            forgetAll();
            int to = Math.min(old.size(), from + MarFalsoConfig.INSTANCE.lote.get());
            batch(store, old.subList(from, to), erase);
            from = to;
            Chat.show("borrando: " + from + "/" + old.size(), true);
        }
        if (stop) return false;
        if (!failed.isEmpty()) {
            List<int[]> retry = List.copyOf(failed);
            failed.clear();
            forgetAll();
            batch(store, retry, erase);
            if (stop) return false;
        }
        if (!failed.isEmpty()) {
            int far = 0;
            for (int[] c : failed) far = Math.max(far, (int) Math.ceil(Math.hypot(c[0] - px, c[1] - pz)));
            Chat.say(failed.size() + " chunks no se pudieron borrar: usa /marfalso limpiar " + Math.max(1, far) + ".");
        }
        ledger.clear(settings.mode(), settings.seed());
        save();
        return true;
    }

    private void run(Runnable job) {
        stop = false;
        thread = new Thread(job, "marfalso");
        thread.setDaemon(true);
        thread.start();
    }

    void auto() {
        DhStore store = open();
        if (store == null || !prepare()) return;
        lastStop = null;
        Chat.say("Modo automatico: genero hacia donde miras. /marfalso parar para detener.");
        run(() -> follow(store));
    }

    /** Reparte los chunks entre los hilos configurados y espera a que terminen. */
    private BatchRunner.Tally batch(DhStore store, List<int[]> chunks, Step step) throws Exception {
        int threads = MarFalsoConfig.INSTANCE.hilos.get();
        while (slots.size() < Math.min(threads, chunks.size())) {
            DhStore own = store.fork();
            slots.add(new Slot(own, new Sampler(own, surfaces)));
        }
        return runner.run(chunks, threads, () -> stop, (slot, chunk) -> {
            Slot s = slots.get(slot);
            return step.apply(s.store(), s.sampler(), chunk[0], chunk[1]);
        });
    }

    /** Un dato viejo en cache podria hacer pisar terreno recien explorado. */
    private void forgetAll() {
        for (Slot s : slots) s.store().forget();
    }

    private void forgetSurfaces() {
        surfaces.clear();
        surfacesAge.renew(System.nanoTime());
    }

    /** Cada pasada empieza de cero: sin caches ni tiempos de la anterior. */
    private void reset() {
        ledger = null;
        slots.clear();
        forgetSurfaces();
        SeedWorldgen.forgetHeights();
        TIMINGS.report(1);
    }

    /** Lotes pequenos para que el siguiente lote siga la mirada actual. */
    private void follow(DhStore store) {
        reset();
        int radius = 0, inner = 0;
        List<int[]> offsets = List.of();
        Set<Long> done = new HashSet<>();
        int written = 0;
        boolean paused = false;
        StopReason why;
        try {
            boolean clean = regen(store);
            while (true) {
                if (stop) { why = StopReason.USER; break; }
                if (!Objects.equals(settings, Settings.current())) { why = StopReason.SETTINGS_CHANGED; break; }
                if (written >= MAX_WRITES) { why = StopReason.CAP; break; }
                if (store.worldChanged()) { why = StopReason.WORLD_CHANGED; break; }
                LocalPlayer player = Minecraft.getInstance().player;
                if (player == null) { why = StopReason.NO_PLAYER; break; }
                if (!clean) { why = store.worldChanged() ? StopReason.WORLD_CHANGED : StopReason.USER; break; }
                int skyLight = store.world.getBrightness(LightLayer.SKY, BlockPos.containing(player.getEyePosition()));
                boolean dark = CavePause.pause(MarFalsoConfig.INSTANCE.pausaEnCueva.get(), skyLight);
                if (dark != paused) Chat.show((paused = dark) ? "auto: en pausa, no te llega luz del cielo" : "auto: sigo generando", true);
                if (dark) {
                    Thread.sleep(500);
                    continue;
                }
                int wanted = MarFalsoConfig.INSTANCE.radio.get(), near = innerRadius();
                if (radius != wanted || inner != near) offsets = Ring.offsets(inner = near, radius = wanted);
                int cx = player.chunkPosition().x, cz = player.chunkPosition().z;
                double yaw = player.getYRot();
                forgetAll();
                // el automatico no termina: se renuevan para ver el terreno recien explorado
                if (surfacesAge.due(System.nanoTime())) forgetSurfaces();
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
                long start = System.nanoTime();
                BatchRunner.Tally tally = batch(store, chunks, this::fillOne);
                double seconds = (System.nanoTime() - start) / 1e9;
                written += tally.done();
                save();
                if (MarFalsoConfig.INSTANCE.verbose.get()) Chat.show("auto: +" + tally.done() + " (total " + written + "), revisados "
                    + done.size() + ", a " + (int) Math.sqrt(reached) + "/" + radius + " chunks, fallos " + tally.failed()
                    + ", hilos " + MarFalsoConfig.INSTANCE.hilos.get(), true);
                reportTimings(tally.done(), seconds);
            }
            Chat.say("Modo automatico detenido: " + why.text() + ". Chunks generados: " + written);
        } catch (Throwable e) {
            why = StopReason.ERROR;
            Chat.say("Error, me detengo: " + e + ". Chunks generados: " + written);
            e.printStackTrace();
        }
        save();
        lastStop = why;
    }

    private static int innerRadius() {
        return Limits.innerRadius(Minecraft.getInstance().options.getEffectiveRenderDistance());
    }

    /** Sin verbose tambien pone a cero, para no mezclar lotes viejos al encenderlo. */
    private void reportTimings(int done, double seconds) {
        if (done == 0) return;
        String report = TIMINGS.report(done);
        // al chat y no a la barra: la linea es larga y hay que poder compararla
        if (MarFalsoConfig.INSTANCE.verbose.get()) Chat.show(String.format(Locale.ROOT, "lote %.1f s, %d chunks, rejilla %s | %s",
            seconds, done, MarFalsoConfig.INSTANCE.rejilla.get(), report), false);
    }

    void pass(int radius, boolean clear) {
        DhStore store = open();
        if (store == null || (!clear && !prepare())) return;
        LocalPlayer player = Minecraft.getInstance().player;
        int cx = player.chunkPosition().x, cz = player.chunkPosition().z;
        // al limpiar se puede ir hasta el jugador: solo se toca lo que se reconoce como falso
        List<int[]> offsets = Ring.offsets(clear ? 0 : innerRadius(), radius);
        Chat.say((clear ? "Limpiando " : "Revisando ") + offsets.size() + " chunks en segundo plano...");
        run(() -> sweep(store, offsets, cx, cz, clear));
    }

    private void sweep(DhStore store, List<int[]> offsets, int cx, int cz, boolean clear) {
        reset();
        int checked = 0, changed = 0, failed = 0;
        String what = clear ? " borrados" : " generados";
        Step step = clear ? (s, sampler, x, z) -> clearOne(s, x, z) : this::fillOne;
        try {
            if (!clear && !regen(store)) return;
            while (checked < offsets.size() && !stop && changed < MAX_WRITES && !store.worldChanged()) {
                forgetAll();
                int to = Math.min(offsets.size(), checked + MarFalsoConfig.INSTANCE.lote.get());
                List<int[]> chunks = new ArrayList<>();
                for (int[] o : offsets.subList(checked, to)) chunks.add(new int[] {cx + o[0], cz + o[1]});
                long start = System.nanoTime();
                BatchRunner.Tally tally = batch(store, chunks, step);
                if (!clear) reportTimings(tally.done(), (System.nanoTime() - start) / 1e9);
                checked = to; // si se paro a mitad del lote, "revisados" cuenta de mas hasta un lote
                if (!clear) save();
                changed += tally.done();
                failed += tally.failed();
                Chat.show(checked + " revisados, " + changed + what, !MarFalsoConfig.INSTANCE.verbose.get());
            }
            Chat.say("Listo. " + changed + what + ", " + checked + " revisados, fallos: " + failed);
        } catch (Throwable e) {
            Chat.say("Error, me detengo: " + e);
            e.printStackTrace();
        } finally {
            if (!clear) save();
        }
    }

    /** 1 = genero, 0 = ya habia algo, -1 = DH fallo (no se escribe). */
    private int fillOne(DhStore store, Sampler sampler, int x, int z) throws InterruptedException {
        // lo cargado es real: con el radio interior ajustado a la vision, los dos se tocan
        if (store.world.getChunkSource().hasChunk(x, z)) return 0;
        List<Layer<BlockState>> column = store.read(x, z);
        if (column == null) return -1;
        // lo inventado por el otro modo se reemplaza aunque no este anotado
        GenMode made = FakeDetector.madeBy(column);
        if (FakeDetector.classify(column) != Column.EMPTY && (made == null || made == settings.mode())) return 0;
        double sink = TerrainBlend.maxSink(MarFalsoConfig.INSTANCE.terrenoAlto.get());
        List<TerrainBlend.Sample<BlockState>> samples = sampler.around(x, z);
        LevelChunk chunk = settings.mode() == GenMode.SEMILLA
            ? SeedTerrain.chunk(store.world, x, z, SeedWorldgen.forSeed(settings.seed(), store.world),
                MarFalsoConfig.INSTANCE.rejilla.get(), samples)
            : ChunkFactory.terrain(store.world, x, z, samples, sink);
        ledger.add(ChunkPos.asLong(x, z)); // antes de escribir: que sobre una entrada no hace dano
        return store.write(chunk) ? 1 : -1;
    }

    /** Reemplaza lo falso por un chunk vacio. 1 = borrado, 0 = no era falso, -1 = DH fallo. */
    private int clearOne(DhStore store, int x, int z) throws InterruptedException {
        List<Layer<BlockState>> column = store.read(x, z);
        if (column == null) return -1;
        if (FakeDetector.classify(column) != Column.FAKE) return 0;
        return store.write(ChunkFactory.empty(store.world, x, z)) ? 1 : -1;
    }
}
