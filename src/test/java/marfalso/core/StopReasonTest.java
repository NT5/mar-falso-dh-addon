package marfalso.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** Solo reiniciar solo tras lo que no es culpa del jugador ni se va a repetir igual. */
class StopReasonTest {
    @ParameterizedTest(name = "{0} reinicia solo: {1}")
    @CsvSource({
        "USER, false",          // el jugador lo detuvo: no contradecirlo
        "CAP, true",            // el tope es por pasada: la siguiente empieza de cero y sigue donde quedo
        "WORLD_CHANGED, true",  // otro servidor o dimension: hay que volver a empezar
        "NO_PLAYER, true",      // salio del mundo
        "ERROR, false",         // reiniciar repetiria el mismo fallo en bucle
        "SETTINGS_CHANGED, true", // la siguiente pasada limpia lo viejo y sigue
    })
    void restartable(StopReason reason, boolean expected) {
        assertEquals(expected, reason.restartable());
    }

    @ParameterizedTest
    @EnumSource(StopReason.class)
    void everyReasonExplainsItself(StopReason reason) {
        assertFalse(reason.text().isBlank());
    }
}
