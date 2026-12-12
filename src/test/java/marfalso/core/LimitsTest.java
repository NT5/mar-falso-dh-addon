package marfalso.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Las opciones de Fzzy usan estos rangos: fuera de ellos el modo automatico no avanza o falla. */
class LimitsTest {
    @Test
    @DisplayName("con el radio minimo aun queda un anillo que rellenar fuera de la zona del servidor (188 chunks)")
    void minimumRadiusStillLeavesWork() {
        assertEquals(188, Ring.offsets(Limits.SAFE_RADIUS, Limits.RADIUS_MIN).size());
    }

    @Test
    @DisplayName("con poca distancia de vision se rellena desde donde termina la vision, sin dejar un anillo vacio")
    void innerRadiusFollowsTheView() {
        assertEquals(12, Limits.innerRadius(12));
        assertEquals(8, Limits.innerRadius(8));
    }

    @Test
    @DisplayName("con mucha distancia de vision el hueco interior no pasa de 14")
    void innerRadiusIsCapped() {
        assertEquals(14, Limits.innerRadius(14));
        assertEquals(14, Limits.innerRadius(32));
    }

    @Test
    @DisplayName("por defecto el alcance es el maximo: todo")
    void defaultReachIsTheMaximum() {
        assertEquals(256, Limits.RADIUS_MAX);
        assertEquals(Limits.RADIUS_MAX, Limits.RADIUS_DEFAULT);
    }

    @Test
    @DisplayName("Thread.sleep(negativo) lanza: la pausa minima no puede ser negativa")
    void pauseCanNotBeNegative() {
        assertTrue(Limits.PAUSE_MIN >= 0);
    }

    @Test
    @DisplayName("un lote de 0 chunks no avanza nunca: el minimo es 1 o mas")
    void batchCanNotBeEmpty() {
        assertTrue(Limits.BATCH_MIN >= 1);
    }

    @Test
    @DisplayName("los valores por defecto caen dentro de su rango")
    void defaultsAreInsideTheirRange() {
        assertTrue(inRange(Limits.RADIUS_DEFAULT, Limits.RADIUS_MIN, Limits.RADIUS_MAX), "radio");
        assertTrue(inRange(Limits.PAUSE_DEFAULT, Limits.PAUSE_MIN, Limits.PAUSE_MAX), "pausa");
        assertTrue(inRange(Limits.BATCH_DEFAULT, Limits.BATCH_MIN, Limits.BATCH_MAX), "lote");
    }


    @Test
    @DisplayName("los hilos van de 1 a 8: con 0 no habria quien trabaje")
    void threadsNeedAtLeastOne() {
        assertTrue(Limits.THREADS_MIN >= 1);
        assertTrue(inRange(Limits.THREADS_DEFAULT, Limits.THREADS_MIN, Limits.THREADS_MAX), "hilos por defecto");
        assertEquals(1, Limits.THREADS_DEFAULT, "por defecto se comporta como antes: un hilo");
    }

    private static boolean inRange(int value, int min, int max) {
        return min <= value && value <= max;
    }
}
