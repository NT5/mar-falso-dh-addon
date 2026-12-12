package marfalso.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import marfalso.core.AutoPolicy.Action;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AutoPolicyTest {
    @ParameterizedTest(name = "activo={0} corriendo={1} DH={2} ultima={3} avisado={4} espero={5} -> {6}")
    @CsvSource(nullValues = "null", value = {
        // enabled, running, dhReady, lastStop, notified, waited, esperado
        "true,  true,  true,  null,          false, false, NONE",             // ya corre
        "true,  false, true,  null,          false, false, START",            // activo y listo: arranca
        "true,  false, true,  WORLD_CHANGED, false, false, START",            // volvio de otra dimension
        "true,  false, true,  USER,          false, false, NONE",             // lo paro el jugador
        "true,  false, true,  CAP,           false, false, START",            // tope de pasada: sigue con otra
        "true,  false, true,  ERROR,         false, false, NONE",
        "false, false, true,  null,          false, false, NOTIFY_INACTIVE",  // inactivo al entrar: avisa
        "false, false, true,  null,          true,  false, NONE",             // ...una sola vez
        "false, false, true,  USER,          false, false, NONE",             // ya sabe que lo paro
        "true,  false, false, null,          false, false, NONE",             // DH aun no carga: espera
        "true,  false, false, null,          false, true,  NOTIFY_NO_DH",     // paso el plazo: avisa
        "true,  false, false, null,          true,  true,  NONE",             // ...una sola vez
        "false, false, false, null,          false, true,  NOTIFY_NO_DH",
    })
    void decide(boolean enabled, boolean running, boolean dhReady, StopReason lastStop, boolean notified,
                boolean waited, Action expected) {
        assertEquals(expected, AutoPolicy.decide(enabled, running, dhReady, lastStop, notified, waited));
    }
}
