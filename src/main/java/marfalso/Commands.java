package marfalso;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.OptionalLong;
import marfalso.core.SeedText;
import net.minecraft.commands.CommandSourceStack;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;

final class Commands {
    private final Worker worker;

    Commands(Worker worker) {
        this.worker = worker;
    }

    void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(literal("marfalso")
            .executes(c -> { MarFalso.openConfig = true; return 1; })
            .then(literal("semilla")
                .executes(c -> { askSeed(); return 1; })
                .then(RequiredArgumentBuilder.<CommandSourceStack, String>argument("texto", StringArgumentType.greedyString())
                    .executes(c -> { setSeed(StringArgumentType.getString(c, "texto")); return 1; })))
            .then(literal("parar").executes(c -> { worker.stop(); return 1; }))
            .then(literal("auto").executes(c -> { worker.auto(); return 1; }))
            .then(literal("limpiar").then(number("radio", 1, 256)
                .executes(c -> { worker.pass(IntegerArgumentType.getInteger(c, "radio"), true); return 1; })))
            .then(number("radio", 1, 256)
                .executes(c -> { worker.pass(IntegerArgumentType.getInteger(c, "radio"), false); return 1; })));
    }

    private static void askSeed() {
        if (SeedStore.key() == null) Chat.say("El modo SEMILLA solo funciona en servidores multijugador.");
        else MarFalso.openSeedDialog = true;
    }

    private static void setSeed(String text) {
        String key = SeedStore.key();
        OptionalLong seed = SeedText.parse(text);
        if (key == null) Chat.say("El modo SEMILLA solo funciona en servidores multijugador.");
        else if (seed.isEmpty()) Chat.say("Semilla vacia: no cambio nada.");
        else {
            SeedStore.setSeed(key, seed.getAsLong());
            Chat.say("Semilla guardada: " + seed.getAsLong());
        }
    }

    private static LiteralArgumentBuilder<CommandSourceStack> literal(String name) {
        return LiteralArgumentBuilder.literal(name);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> number(String name, int min, int max) {
        return RequiredArgumentBuilder.argument(name, IntegerArgumentType.integer(min, max));
    }
}
