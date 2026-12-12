package marfalso.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** yaw 0 mira a +Z y yaw 90 a -X (convencion de Minecraft). */
class ViewConeTest {
    @Test
    @DisplayName("lo de enfrente se ve")
    void aheadIsVisible() {
        assertTrue(ViewCone.visible(0, 10, 0));
    }

    @Test
    @DisplayName("lo de atras y lo de lado no")
    void behindAndSideAreHidden() {
        assertFalse(ViewCone.visible(0, -10, 0), "detras");
        assertFalse(ViewCone.visible(10, 0, 0), "de lado");
    }

    @Test
    @DisplayName("yaw 90 mira hacia -X")
    void yawNinetyLooksTowardsMinusX() {
        assertTrue(ViewCone.visible(-10, 0, 90));
    }

    @Test
    @DisplayName("el propio chunk siempre se ve")
    void ownChunkIsVisible() {
        assertTrue(ViewCone.visible(0, 0, 0));
    }

    @Test
    @DisplayName("yaw 60 mira hacia (-0.87, 0.5): (8, 10) queda a un lado y (-10, 5) dentro")
    void obliqueYaw() {
        assertFalse(ViewCone.visible(8, 10, 60), "fuera del cono");
        assertTrue(ViewCone.visible(-10, 5, 60), "dentro del cono");
    }
}
