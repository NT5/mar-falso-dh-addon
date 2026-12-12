package marfalso;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import marfalso.core.StopReason;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorkerStopTest {
    @Test
    @DisplayName("/marfalso parar queda registrado como USER aunque no haya pasada en curso")
    void stopIsRecordedEvenWhenNothingRuns() {
        Worker worker = new Worker();
        assertNull(worker.lastStop());
        worker.stop();
        // sin esto el supervisor ve lastStop == null y arranca solo otra vez, contra lo que pidio el jugador
        assertEquals(StopReason.USER, worker.lastStop());
    }
}
