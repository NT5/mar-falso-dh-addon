package marfalso;

import marfalso.core.GenMode;
import marfalso.core.Limits;
import marfalso.core.SeedGrid;
import me.fzzyhmstrs.fzzy_config.annotations.Comment;
import me.fzzyhmstrs.fzzy_config.api.ConfigApiJava;
import me.fzzyhmstrs.fzzy_config.api.RegisterType;
import me.fzzyhmstrs.fzzy_config.config.Config;
import me.fzzyhmstrs.fzzy_config.validation.misc.ValidatedBoolean;
import me.fzzyhmstrs.fzzy_config.validation.misc.ValidatedEnum;
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedInt;
import net.minecraft.resources.ResourceLocation;

/**
 * config/marfalso.toml; Fzzy Config genera la pantalla (Mods > Mar Falso, o /marfalso).
 * Los @Comment van al archivo .toml; los textos de la pantalla estan en assets/marfalso/lang/en_us.json
 * (clave marfalso.marfalso.&lt;campo&gt; y .desc): al cambiar uno, cambia el otro.
 */
public final class MarFalsoConfig extends Config {
    // Fzzy pide (por defecto, maximo, minimo)
    @Comment("Hasta donde se genera, en chunks (16 a 256). Lo que ves (hasta 14 chunks) no se toca.")
    public ValidatedInt radio = new ValidatedInt(Limits.RADIUS_DEFAULT, Limits.RADIUS_MAX, Limits.RADIUS_MIN);
    @Comment("Milisegundos de espera tras cada chunk escrito (0 a 200), por hilo. Subela si hay tirones.")
    public ValidatedInt pausa = new ValidatedInt(Limits.PAUSE_DEFAULT, Limits.PAUSE_MAX, Limits.PAUSE_MIN);
    @Comment("Chunks que se revisan por vuelta del modo automatico (20 a 2000). Bajalo si hay tirones.")
    public ValidatedInt lote = new ValidatedInt(Limits.BATCH_DEFAULT, Limits.BATCH_MAX, Limits.BATCH_MIN);
    // la pausa se aplica por hilo: con N hilos se escribe N veces mas rapido
    @Comment("Hilos que reparten cada lote (1 a 8). Con N hilos se escribe unas N veces mas rapido.")
    public ValidatedInt hilos = new ValidatedInt(Limits.THREADS_DEFAULT, Limits.THREADS_MAX, Limits.THREADS_MIN);
    // arranca el modo automatico solo al estar en el Overworld con Distant Horizons listo
    @Comment("Arranca el modo automatico solo al entrar al Overworld con Distant Horizons listo.")
    public ValidatedBoolean automatico = new ValidatedBoolean(false);
    // el terreno falso lejano se hunde como mucho un 30 % hacia el mar: menos salto de altura, pero mas montanas
    @Comment("Si esta activo, el terreno falso lejano se hunde como mucho un 30 % hacia el mar. Solo afecta a chunks nuevos.")
    public ValidatedBoolean terrenoAlto = new ValidatedBoolean(false);
    @Comment("El modo automatico espera mientras no te llegue luz del cielo (cuevas y fondo del mar).")
    public ValidatedBoolean pausaEnCueva = new ValidatedBoolean(true);
    @Comment("Muestra en el chat el avance del modo automatico.")
    public ValidatedBoolean verbose = new ValidatedBoolean(false);
    @Comment("MEZCLA continua el terreno real; SEMILLA lo calcula desde la semilla del servidor (experimental).")
    public ValidatedEnum<GenMode> generacion = new ValidatedEnum<>(GenMode.MEZCLA);
    @Comment("Solo modo SEMILLA: altura cada 4 (FINA), 8 (MEDIA) o 16 bloques (GRUESA). Mas gruesa, menos CPU.")
    public ValidatedEnum<SeedGrid> rejilla = new ValidatedEnum<>(SeedGrid.GRUESA);

    static final MarFalsoConfig INSTANCE = ConfigApiJava.registerAndLoadConfig(MarFalsoConfig::new, RegisterType.CLIENT);

    MarFalsoConfig() {
        super(new ResourceLocation("marfalso", "marfalso"));
    }
}
