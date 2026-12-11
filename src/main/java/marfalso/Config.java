package marfalso;

import net.minecraftforge.common.ForgeConfigSpec;

/** config/marfalso-client.toml */
final class Config {
    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.IntValue RADIUS =
        B.comment("Alcance del modo automatico, en chunks").defineInRange("radio", 256, 16, 256);
    static final ForgeConfigSpec.IntValue PAUSE_MS =
        B.comment("Pausa tras cada chunk escrito; subir si hay tirones").defineInRange("pausa", 5, 0, 200);
    static final ForgeConfigSpec.IntValue BATCH =
        B.comment("Chunks por lote; menos = sigue la mirada mas rapido").defineInRange("lote", 200, 20, 2000);
    static final ForgeConfigSpec.BooleanValue VERBOSE =
        B.comment("Mostrar el avance del modo automatico").define("verbose", false);
    static final ForgeConfigSpec SPEC = B.build();

    private Config() {}
}