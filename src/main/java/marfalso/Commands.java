package marfalso;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.ForgeConfigSpec;

final class Commands {
    private final Worker worker;

    Commands(Worker worker) {
        this.worker = worker;
    }

    void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(literal("marfalso")
            .then(literal("parar").executes(c -> { worker.stop(); return 1; }))
            .then(literal("auto").executes(c -> { worker.auto(); return 1; }))
            .then(literal("limpiar").then(number("radio", 1, 256)
                .executes(c -> { worker.pass(IntegerArgumentType.getInteger(c, "radio"), true); return 1; })))
            .then(literal("config")
                .executes(c -> { showConfig(); return 1; })
                .then(intOption("radio", Config.RADIUS, 16, 256))
                .then(intOption("pausa", Config.PAUSE_MS, 0, 200))
                .then(intOption("lote", Config.BATCH, 20, 2000))
                .then(literal("verbose").then(RequiredArgumentBuilder
                    .<CommandSourceStack, Boolean>argument("valor", BoolArgumentType.bool())
                    .executes(c -> {
                        Config.VERBOSE.set(BoolArgumentType.getBool(c, "valor"));
                        Config.SPEC.save();
                        showConfig();
                        return 1;
                    }))))
            .then(number("radio", 1, 256)
                .executes(c -> { worker.pass(IntegerArgumentType.getInteger(c, "radio"), false); return 1; })));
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
            Config.SPEC.save();
            showConfig();
            return 1;
        }));
    }

    private static void showConfig() {
        Chat.say("radio=" + Config.RADIUS.get() + " pausa=" + Config.PAUSE_MS.get() + " lote=" + Config.BATCH.get()
            + " verbose=" + Config.VERBOSE.get());
    }
}