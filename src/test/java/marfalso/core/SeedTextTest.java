package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.OptionalLong;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SeedTextTest {
    private static void seed(long expected, String text) {
        assertEquals(OptionalLong.of(expected), SeedText.parse(text));
    }

    @Test
    @DisplayName("un numero es la semilla tal cual, con o sin signo y espacios")
    void numbers() {
        seed(12345, "12345");
        seed(-7, "-7");
        seed(42, "  42 ");
        seed(Long.MAX_VALUE, "9223372036854775807");
    }

    @Test
    @DisplayName("cualquier otro texto, incluido un numero que no cabe en long, da su hashCode")
    void text() {
        seed(3208380, "hola");
        seed("9223372036854775808".hashCode(), "9223372036854775808");
    }

    @Test
    @DisplayName("vacio, espacios o null: no hay semilla")
    void blank() {
        assertEquals(OptionalLong.empty(), SeedText.parse(""));
        assertEquals(OptionalLong.empty(), SeedText.parse("   "));
        assertEquals(OptionalLong.empty(), SeedText.parse(null));
    }
}
