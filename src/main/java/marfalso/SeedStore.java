package marfalso;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.OptionalLong;
import marfalso.core.Ledger;
import marfalso.core.SeedText;
import marfalso.core.ServerKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraftforge.fml.loading.FMLPaths;

/** Semilla y registro de cada servidor, en config/marfalso/. */
final class SeedStore {
    private SeedStore() {}

    /** null en un mundo local. */
    static String key() {
        ServerData server = Minecraft.getInstance().getCurrentServer();
        return server == null ? null : ServerKey.of(server.ip);
    }

    private static Path file(String name) {
        return FMLPaths.CONFIGDIR.get().resolve("marfalso").resolve(name);
    }

    static OptionalLong seed(String key) {
        if (key == null) return OptionalLong.empty();
        try {
            return SeedText.parse(Files.readString(file(key + ".seed")));
        } catch (IOException e) {
            return OptionalLong.empty();
        }
    }

    static void setSeed(String key, long seed) {
        try {
            Files.createDirectories(file(""));
            Files.writeString(file(key + ".seed"), Long.toString(seed));
        } catch (IOException e) {
            Chat.say("No pude guardar la semilla: " + e);
        }
    }

    /** null si no existe. Si esta corrupto avisa y lo aparta, para no sobrescribirlo. */
    static Ledger loadLedger(String key) {
        Path path = file(key + ".ledger");
        try (DataInputStream in = new DataInputStream(Files.newInputStream(path))) {
            long[] data = new long[(int) (Files.size(path) / Long.BYTES)];
            for (int i = 0; i < data.length; i++) data[i] = in.readLong();
            Ledger ledger = Ledger.fromArray(data);
            if (ledger != null) return ledger;
        } catch (NoSuchFileException e) {
            return null;
        } catch (IOException e) {
            Chat.say("No pude leer el registro de chunks: " + e);
        }
        try {
            Files.move(path, file(key + ".ledger.bad"), StandardCopyOption.REPLACE_EXISTING);
            Chat.say("Registro de chunks danado: lo aparte como " + key + ".ledger.bad.");
        } catch (IOException e) {
            Chat.say("No pude apartar el registro danado: " + e);
        }
        return null;
    }

    static void saveLedger(String key, Ledger ledger) {
        Path tmp = file(key + ".ledger.tmp");
        try {
            Files.createDirectories(file(""));
            try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(tmp))) {
                for (long value : ledger.toArray()) out.writeLong(value);
            }
            Files.move(tmp, file(key + ".ledger"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Chat.say("No pude guardar el registro de chunks: " + e);
        }
    }
}
