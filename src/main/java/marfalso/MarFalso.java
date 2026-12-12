package marfalso;

import me.fzzyhmstrs.fzzy_config.api.ConfigApiJava;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("marfalso")
public class MarFalso {
    /** El comando solo levanta la bandera: abrir la pantalla en el mismo tick la cierra el chat. */
    static volatile boolean openConfig;
    static volatile boolean openSeedDialog;

    public MarFalso() {
        MarFalsoConfig.INSTANCE.getClass(); // registra la config en Fzzy
        Worker worker = new Worker();
        AutoStarter starter = new AutoStarter(worker);
        MinecraftForge.EVENT_BUS.addListener(new Commands(worker)::register);
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn e) -> starter.onLogin());
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> starter.onLogout());
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase != TickEvent.Phase.END) return;
            starter.tick();
            Minecraft mc = Minecraft.getInstance();
            // solo sin otra pantalla delante: el chat aun puede estar abierto
            if (openSeedDialog && mc.screen == null) {
                openSeedDialog = false;
                String key = SeedStore.key();
                if (key != null) mc.setScreen(new SeedScreen(null, seed -> SeedStore.setSeed(key, seed)));
            }
            if (!openConfig) return;
            openConfig = false;
            ConfigApiJava.INSTANCE.openScreen("marfalso");
        });
    }
}
