package marfalso.core;

import java.util.Locale;

/** Direccion del servidor convertida en un nombre de archivo seguro. */
public final class ServerKey {
    private ServerKey() {}

    public static String of(String address) {
        String key = address == null ? "" : address.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9.-]", "_");
        return key.isEmpty() || key.startsWith(".") ? "sin-nombre" : key;
    }
}
