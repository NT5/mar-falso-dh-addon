package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ServerKeyTest {
    @Test
    @DisplayName("la direccion queda en minusculas y sin caracteres raros")
    void safeName() {
        assertEquals("play.example.com_25565", ServerKey.of("Play.Example.com:25565"));
        assertEquals("a_b_c", ServerKey.of("a/b\\c"));
    }

    @Test
    @DisplayName("vacio, null o que empiece por punto: sin-nombre")
    void unsafe() {
        assertEquals("sin-nombre", ServerKey.of("../../x"));
        assertEquals("sin-nombre", ServerKey.of(""));
        assertEquals("sin-nombre", ServerKey.of(null));
    }
}
