package marfalso;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

final class Chat {
    private Chat() {}

    /** actionBar: linea sobre la barra de objetos, no llena el chat. */
    static void show(String text, boolean actionBar) {
        System.out.println("[marfalso] " + text);
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player != null) mc.player.displayClientMessage(Component.literal("[MarFalso] " + text), actionBar);
        });
    }

    static void say(String text) {
        show(text, false);
    }
}