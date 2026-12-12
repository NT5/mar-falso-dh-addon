package marfalso.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import marfalso.core.AutoPolicy.Action;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AutoPolicyTest {
    @ParameterizedTest(name = "activo={0} corriendo={1} DH={2} sinSemilla={3} ultima={4} avisado={5} espero={6} -> {7}")
    @CsvSource(nullValues = "null", value = {
        // enabled, running, dhReady, seedMissing, lastStop, notified, waited, esperado
        "true,  true,  true, false,  null,          false, false, NONE",             // ya corre
        "true,  false, true, false,  null,          false, false, START",            // activo y listo: arranca
        "true,  false, true, false,  WORLD_CHANGED, false, false, START",            // volvio de otra dimension
        "true,  false, true, false,  USER,          false, false, NONE",             // lo paro el jugador
        "true,  false, true, false,  CAP,           false, false, START",            // tope de pasada: sigue con otra
        "true,  false, true, false,  ERROR,         false, false, NONE",
        "false, false, true, false,  null,          false, false, NOTIFY_INACTIVE",  // inactivo al entrar: avisa
        "false, false, true, false,  null,          true,  false, NONE",             // ...una sola vez
        "false, false, true, false,  USER,          false, false, NONE",             // ya sabe que lo paro
        "true,  false, false, false, null,          false, false, NONE",             // DH aun no carga: espera
        "true,  false, false, false, null,          false, true,  NOTIFY_NO_DH",     // paso el plazo: avisa
        "true,  false, false, false, null,          true,  true,  NONE",             // ...una sola vez
        "false, false, false, false, null,          false, true,  NOTIFY_NO_DH",
        "true,  false, true,  true,  null,          false, false, NOTIFY_NO_SEED",
        "true,  false, true,  true,  null,          true,  false, NONE",       // ...una sola vez
        "false, false, true,  true,  null,          false, false, NOTIFY_INACTIVE", // manda el aviso de inactivo
        "true,  false, false, true,  null,          false, false, NONE",       // DH primero
    })
    void decide(boolean enabled, boolean running, boolean dhReady, boolean seedMissing, StopReason lastStop, boolean notified,
                boolean waited, Action expected) {
        assertEquals(expected, AutoPolicy.decide(enabled, running, dhReady, seedMissing, lastStop, notified, waited));
    }
}
