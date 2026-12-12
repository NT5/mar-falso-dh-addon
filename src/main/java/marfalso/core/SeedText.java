package marfalso.core;

import java.util.OptionalLong;

/** Texto del jugador a semilla, como lo hace vanilla. */
public final class SeedText {
    private SeedText() {}

    public static OptionalLong parse(String text) {
        String s = text == null ? "" : text.trim();
        if (s.isEmpty()) return OptionalLong.empty();
        try {
            return OptionalLong.of(Long.parseLong(s));
        } catch (NumberFormatException e) {
            return OptionalLong.of(s.hashCode());
        }
    }
}
