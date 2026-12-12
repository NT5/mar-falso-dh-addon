package marfalso.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ExpiryTest {
    @Test
    @DisplayName("vence cuando pasa el plazo, y no antes")
    void dueAfterTheDelay() {
        Expiry expiry = new Expiry(100);
        expiry.renew(1000);
        assertFalse(expiry.due(1000));
        assertFalse(expiry.due(1099));
        assertTrue(expiry.due(1100));
    }

    @Test
    @DisplayName("renovar empieza el plazo otra vez, aunque el reloj de nanos de la vuelta")
    void renewRestartsTheDelay() {
        Expiry expiry = new Expiry(100);
        expiry.renew(Long.MAX_VALUE - 10);
        assertFalse(expiry.due(Long.MAX_VALUE));
        assertTrue(expiry.due(Long.MIN_VALUE + 89));
    }
}
