package marfalso;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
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
            .then(literal("parar").executes(c -> { worker.stop(); return 1; }))
            .then(literal("auto").executes(c -> { worker.auto(); return 1; }))
            .then(literal("limpiar").then(number("radio", 1, 256)
                .executes(c -> { worker.pass(IntegerArgumentType.getInteger(c, "radio"), true); return 1; })))
            .then(number("radio", 1, 256)
                .executes(c -> { worker.pass(IntegerArgumentType.getInteger(c, "radio"), false); return 1; })));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> literal(String name) {
        return LiteralArgumentBuilder.literal(name);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> number(String name, int min, int max) {
        return RequiredArgumentBuilder.argument(name, IntegerArgumentType.integer(min, max));
    }
}
