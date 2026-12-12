package marfalso;

import marfalso.core.Limits;
import me.fzzyhmstrs.fzzy_config.api.ConfigApiJava;
import me.fzzyhmstrs.fzzy_config.api.RegisterType;
import me.fzzyhmstrs.fzzy_config.config.Config;
import me.fzzyhmstrs.fzzy_config.validation.misc.ValidatedBoolean;
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedInt;
import net.minecraft.resources.ResourceLocation;

/** config/marfalso.toml; Fzzy Config genera la pantalla (Mods > Mar Falso, o /marfalso). */
public final class MarFalsoConfig extends Config {
    // Fzzy pide (por defecto, maximo, minimo)
    public ValidatedInt radio = new ValidatedInt(Limits.RADIUS_DEFAULT, Limits.RADIUS_MAX, Limits.RADIUS_MIN);
    public ValidatedInt pausa = new ValidatedInt(Limits.PAUSE_DEFAULT, Limits.PAUSE_MAX, Limits.PAUSE_MIN);
    public ValidatedInt lote = new ValidatedInt(Limits.BATCH_DEFAULT, Limits.BATCH_MAX, Limits.BATCH_MIN);
    // la pausa se aplica por hilo: con N hilos se escribe N veces mas rapido
    public ValidatedInt hilos = new ValidatedInt(Limits.THREADS_DEFAULT, Limits.THREADS_MAX, Limits.THREADS_MIN);
    // arranca el modo automatico solo al estar en el Overworld con Distant Horizons listo
    public ValidatedBoolean automatico = new ValidatedBoolean(false);
    public ValidatedBoolean verbose = new ValidatedBoolean(false);

    static final MarFalsoConfig INSTANCE = ConfigApiJava.registerAndLoadConfig(MarFalsoConfig::new, RegisterType.CLIENT);

    MarFalsoConfig() {
        super(new ResourceLocation("marfalso", "marfalso"));
    }
}
