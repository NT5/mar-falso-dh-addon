package marfalso;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.interfaces.data.IDhApiTerrainDataCache;
import com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper;
import com.seibel.distanthorizons.api.objects.DhApiResult;
import com.seibel.distanthorizons.api.objects.data.DhApiTerrainDataPoint;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

/** /marfalso: escribe agua en DH solo en chunks sin datos. */
@Mod("marfalso")
public class MarFalso {
    private static final int SEA_TOP = 62, FLOOR = 48;
    private static final int MAX_WRITES = 60000; // tope por pasada, para no llenar el disco sin querer
    // dentro de MIN_RADIUS el servidor manda el terreno real: ahi no se escribe nunca
    private static final int MIN_RADIUS = 14;

    // config/marfalso-client.toml
    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.IntValue RADIUS =
        B.comment("Alcance del modo automatico, en chunks").defineInRange("radio", 256, 16, 256);
    private static final ForgeConfigSpec.IntValue PAUSE_MS =
        B.comment("Pausa tras cada chunk escrito; subir si hay tirones").defineInRange("pausa", 5, 0, 200);
    private static final ForgeConfigSpec.IntValue BATCH =
        B.comment("Chunks por lote; menos = sigue la mirada mas rapido").defineInRange("lote", 200, 20, 2000);
    private static final ForgeConfigSpec.BooleanValue VERBOSE =
        B.comment("Mostrar el avance del modo automatico").define("verbose", false);
    private static final ForgeConfigSpec CONFIG = B.build();

    private enum Column { EMPTY, FAKE, REAL }

    private Thread worker;
    private volatile boolean stop;

    public MarFalso() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, CONFIG);
        MinecraftForge.EVENT_BUS.addListener(this::commands);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> literal(String name) {
        return LiteralArgumentBuilder.literal(name);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> number(String name, int min, int max) {
        return RequiredArgumentBuilder.argument(name, IntegerArgumentType.integer(min, max));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> intOption(String name, ForgeConfigSpec.IntValue option, int min, int max) {
        return literal(name).then(number("valor", min, max).executes(c -> {
            option.set(IntegerArgumentType.getInteger(c, "valor"));
            CONFIG.save();
            showConfig();
            return 1;
        }));
    }

    private void commands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(literal("marfalso")
            .then(literal("parar").executes(c -> { stop = true; return 1; }))
            .then(literal("auto").executes(c -> { startAuto(); return 1; }))
            .then(literal("limpiar").then(number("radio", 1, 256)
                .executes(c -> { startPass(IntegerArgumentType.getInteger(c, "radio"), true); return 1; })))
            .then(literal("config")
                .executes(c -> { showConfig(); return 1; })
                .then(intOption("radio", RADIUS, 16, 256))
                .then(intOption("pausa", PAUSE_MS, 0, 200))
                .then(intOption("lote", BATCH, 20, 2000))
                .then(literal("verbose").then(RequiredArgumentBuilder
                    .<CommandSourceStack, Boolean>argument("valor", BoolArgumentType.bool())
                    .executes(c -> {
                        VERBOSE.set(BoolArgumentType.getBool(c, "valor"));
                        CONFIG.save();
                        showConfig();
                        return 1;
                    }))))
            .then(number("radio", 1, 256)
                .executes(c -> { startPass(IntegerArgumentType.getInteger(c, "radio"), false); return 1; })));
    }

    private static void showConfig() {
        say("radio=" + RADIUS.get() + " pausa=" + PAUSE_MS.get() + " lote=" + BATCH.get() + " verbose=" + VERBOSE.get());
    }

    /** actionBar: linea sobre la barra de objetos, no llena el chat. */
    private static void show(String text, boolean actionBar) {
        System.out.println("[marfalso] " + text);
        Minecraft mc = Minecraft.m_91087_();
        mc.execute(() -> {
            if (mc.f_91074_ != null) mc.f_91074_.m_5661_(Component.m_237113_("[MarFalso] " + text), actionBar);
        });
    }

    private static void say(String text) {
        show(text, false);
    }

    private IDhApiLevelWrapper overworld() {
        Minecraft mc = Minecraft.m_91087_();
        if (worker != null && worker.isAlive()) { say("Ya hay una pasada en curso. Usa /marfalso parar"); return null; }
        for (IDhApiLevelWrapper w : DhApi.Delayed.worldProxy.getAllLoadedLevelWrappers()) {
            if (w.getWrappedMcObject() == mc.f_91073_ && w.getDimensionName().contains("overworld")) return w;
        }
        say("Solo funciona en el Overworld con Distant Horizons cargado.");
        return null;
    }

    private void run(Runnable job) {
        stop = false;
        // las lecturas de DH bloquean: nunca en el hilo del juego
        worker = new Thread(job, "marfalso");
        worker.setDaemon(true);
        worker.start();
    }

    /** Desplazamientos {x, z, distancia^2} dentro del anillo, del mas cercano al mas lejano. */
    private static List<int[]> ring(int min, int max) {
        List<int[]> offsets = new ArrayList<>();
        for (int x = -max; x <= max; x++)
            for (int z = -max; z <= max; z++) {
                int d = x * x + z * z;
                if (d >= min * min && d <= max * max) offsets.add(new int[] {x, z, d});
            }
        offsets.sort(Comparator.comparingInt(a -> a[2]));
        return offsets;
    }

    private void startAuto() {
        IDhApiLevelWrapper level = overworld();
        if (level == null) return;
        ClientLevel world = Minecraft.m_91087_().f_91073_;
        say("Modo automatico: genero hacia donde miras. /marfalso parar para detener.");
        run(() -> follow(level, world));
    }

    /** Lotes pequenos para que el siguiente lote siga la mirada actual. */
    private void follow(IDhApiLevelWrapper level, ClientLevel world) {
        int radius = 0;
        List<int[]> offsets = List.of();
        Set<Long> done = new HashSet<>();
        int written = 0;
        try {
            IDhApiTerrainDataCache cache = DhApi.Delayed.terrainRepo.createSoftCache();
            while (!stop && written < MAX_WRITES && Minecraft.m_91087_().f_91073_ == world) {
                LocalPlayer player = Minecraft.m_91087_().f_91074_;
                if (player == null) break;
                if (radius != RADIUS.get()) offsets = ring(MIN_RADIUS, radius = RADIUS.get());
                int cx = player.m_146902_().f_45578_, cz = player.m_146902_().f_45579_;
                double yaw = Math.toRadians(player.m_146908_()), dirX = -Math.sin(yaw), dirZ = Math.cos(yaw);
                cache.clear(); // un dato viejo en cache podria hacer pisar terreno recien explorado
                int batch = 0, sea = 0, failed = 0, reached = 0;
                for (int[] o : offsets) {
                    if (batch >= BATCH.get() || stop) break;
                    if (o[0] * dirX + o[1] * dirZ < 0.5 * Math.sqrt(o[2])) continue; // cono de 120 grados
                    int x = cx + o[0], z = cz + o[1];
                    if (!done.add(ChunkPos.m_45589_(x, z))) continue;
                    batch++;
                    reached = o[2];
                    int outcome = fillOne(level, world, cache, x, z);
                    if (outcome == 1) sea++;
                    else if (outcome == -1) failed++;
                }
                written += sea;
                if (batch == 0) Thread.sleep(500);
                else if (VERBOSE.get()) show("auto: +" + sea + " mar (total " + written + "), revisados " + done.size()
                    + ", a " + (int) Math.sqrt(reached) + "/" + radius + " chunks, fallos " + failed, true);
            }
            say("Modo automatico detenido. Mar escrito: " + written);
        } catch (Throwable e) {
            say("Error, me detengo: " + e);
            e.printStackTrace();
        }
    }

    private void startPass(int radius, boolean clear) {
        IDhApiLevelWrapper level = overworld();
        if (level == null) return;
        Minecraft mc = Minecraft.m_91087_();
        int cx = mc.f_91074_.m_146902_().f_45578_, cz = mc.f_91074_.m_146902_().f_45579_;
        // al limpiar se puede ir hasta el jugador: solo se toca lo que se reconoce como falso
        List<int[]> offsets = ring(clear ? 0 : MIN_RADIUS, radius);
        say((clear ? "Limpiando " : "Revisando ") + offsets.size() + " chunks en segundo plano...");
        ClientLevel world = mc.f_91073_;
        run(() -> pass(level, world, offsets, cx, cz, clear));
    }

    private void pass(IDhApiLevelWrapper level, ClientLevel world, List<int[]> offsets, int cx, int cz, boolean clear) {
        int checked = 0, changed = 0, failed = 0;
        String what = clear ? " de mar borrados" : " de mar";
        try {
            IDhApiTerrainDataCache cache = DhApi.Delayed.terrainRepo.createSoftCache();
            for (int[] o : offsets) {
                if (stop || changed >= MAX_WRITES || Minecraft.m_91087_().f_91073_ != world) break;
                if (checked % 200 == 0) cache.clear();
                int x = cx + o[0], z = cz + o[1];
                int outcome = clear ? clearOne(level, world, cache, x, z) : fillOne(level, world, cache, x, z);
                checked++;
                if (outcome == 1) changed++;
                else if (outcome == -1) failed++;
                if (checked % 500 == 0) show(checked + " revisados, " + changed + what, !VERBOSE.get());
            }
            say("Listo. " + changed + what + ", " + checked + " revisados, fallos: " + failed);
        } catch (Throwable e) {
            say("Error, me detengo: " + e);
            e.printStackTrace();
        }
    }

    /** null si DH no pudo responder: en ese caso no se escribe nada. */
    private static Column read(IDhApiLevelWrapper level, IDhApiTerrainDataCache cache, int x, int z) {
        DhApiResult<DhApiTerrainDataPoint[]> result = DhApi.Delayed.terrainRepo
            .getColumnDataAtBlockPos(level, x * 16 + 8, z * 16 + 8, cache);
        if (!result.success) return null;
        boolean any = false;
        if (result.payload != null) {
            for (DhApiTerrainDataPoint p : result.payload) {
                if (p == null || p.blockStateWrapper == null || p.blockStateWrapper.isAir()) continue;
                any = true;
                // falso = solo agua y arena, sin nada debajo; un oceano real sigue hasta la roca base
                Object block = p.blockStateWrapper.getWrappedMcObject();
                boolean ours = block instanceof BlockState s
                    && (s.m_60734_() == Blocks.f_49990_ || s.m_60734_() == Blocks.f_49992_)
                    && p.bottomYBlockPos >= FLOOR - 8;
                if (!ours) return Column.REAL;
            }
        }
        return any ? Column.FAKE : Column.EMPTY;
    }

    /** 1 = escribio mar, 0 = ya habia algo, -1 = DH fallo. */
    private static int fillOne(IDhApiLevelWrapper level, ClientLevel world, IDhApiTerrainDataCache cache, int x, int z)
            throws InterruptedException {
        Column column = read(level, cache, x, z);
        if (column == null) return -1;
        return column == Column.EMPTY ? write(level, world, sea(world, x, z)) : 0;
    }

    /** Reemplaza mar falso por un chunk vacio. 1 = borrado, 0 = no era falso, -1 = DH fallo. */
    private static int clearOne(IDhApiLevelWrapper level, ClientLevel world, IDhApiTerrainDataCache cache, int x, int z)
            throws InterruptedException {
        Column column = read(level, cache, x, z);
        if (column == null) return -1;
        return column == Column.FAKE ? write(level, world, new LevelChunk(world, new ChunkPos(x, z))) : 0;
    }

    private static int write(IDhApiLevelWrapper level, ClientLevel world, LevelChunk chunk) throws InterruptedException {
        DhApiResult<Void> result = DhApi.Delayed.terrainRepo.overwriteChunkDataAsync(level, new Object[] {chunk, world});
        Thread.sleep(PAUSE_MS.get()); // no saturar la cola de DH
        return result.success ? 1 : -1;
    }

    private static LevelChunk sea(ClientLevel world, int cx, int cz) {
        LevelChunk chunk = new LevelChunk(world, new ChunkPos(cx, cz));
        BlockState water = Blocks.f_49990_.m_49966_(), sand = Blocks.f_49992_.m_49966_();
        LevelChunkSection[] sections = chunk.m_7103_();
        for (int y = FLOOR; y <= SEA_TOP; y++) {
            LevelChunkSection section = sections[chunk.m_151564_(y)];
            for (int x = 0; x < 16; x++)
                for (int z = 0; z < 16; z++)
                    section.m_62986_(x, y & 15, z, y == FLOOR ? sand : water);
        }
        for (LevelChunkSection section : sections) section.m_63018_();
        return chunk;
    }
}
