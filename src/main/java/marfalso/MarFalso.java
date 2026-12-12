package marfalso;

import me.fzzyhmstrs.fzzy_config.api.ConfigApiJava;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("marfalso")
public class MarFalso {
    /** El comando solo levanta la bandera: abrir la pantalla en el mismo tick la cierra el chat. */
    static volatile boolean openConfig;

    public MarFalso() {
        MarFalsoConfig.INSTANCE.getClass(); // registra la config en Fzzy
        MinecraftForge.EVENT_BUS.addListener(new Commands(new Worker())::register);
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (!openConfig || e.phase != TickEvent.Phase.END) return;
            openConfig = false;
            ConfigApiJava.INSTANCE.openScreen("marfalso");
        });
    }
}
