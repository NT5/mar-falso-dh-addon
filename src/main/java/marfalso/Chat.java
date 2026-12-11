package marfalso;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

final class Chat {
    private Chat() {}

    /** actionBar: linea sobre la barra de objetos, no llena el chat. */
    static void show(String text, boolean actionBar) {
        System.out.println("[marfalso] " + text);
        Minecraft mc = Minecraft.m_91087_();
        mc.execute(() -> {
            if (mc.f_91074_ != null) mc.f_91074_.m_5661_(Component.m_237113_("[MarFalso] " + text), actionBar);
        });
    }

    static void say(String text) {
        show(text, false);
    }
}