package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CavePauseTest {
    @Test
    @DisplayName("sin nada de luz del cielo se pausa; con cualquier poca, sigue")
    void pausesOnlyInTotalDarkness() {
        assertTrue(CavePause.pause(true, 0));
        assertFalse(CavePause.pause(true, 1));
        assertFalse(CavePause.pause(true, 15));
    }

    @Test
    @DisplayName("apagada la opcion no se pausa nunca")
    void disabled() {
        assertFalse(CavePause.pause(false, 0));
    }
}
