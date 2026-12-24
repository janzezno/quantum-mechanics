package qmech.physics.electric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CableLineTest {

    private static final double COPPER = 0.001;

    @Test
    void oneBlockKeepsAllButItsLossShare() {
        assertEquals(0.999, CableLine.transmission(CableLine.attenuation(COPPER)), 1e-15);
    }

    @Test
    void lossCompoundsBlockByBlock() {
        double attenuation = 32 * CableLine.attenuation(COPPER);
        assertEquals(Math.pow(0.999, 32), CableLine.transmission(attenuation), 1e-12);
        assertEquals(0.96849, CableLine.transmission(attenuation), 1e-5);
    }

    @Test
    void attenuationsOfDifferentConductorsAddAlongAPath() {
        double path = CableLine.attenuation(0.001) * 10 + CableLine.attenuation(0.01) * 5;
        assertEquals(Math.pow(0.999, 10) * Math.pow(0.99, 5), CableLine.transmission(path), 1e-12);
    }

    @Test
    void aLosslessConductorHasNoAttenuation() {
        assertEquals(0, CableLine.attenuation(0));
        assertEquals(1, CableLine.transmission(0));
    }

    @Test
    void theShareLostDoesNotDependOnTheLoad() {
        double transmission = CableLine.transmission(64 * CableLine.attenuation(COPPER));
        assertEquals(1 - transmission, (4 - 4 * transmission) / 4, 1e-15);
        assertEquals(1 - transmission, (200 - 200 * transmission) / 200, 1e-15);
    }

    @Test
    void rejectsSharesOutsideZeroToBelowOne() {
        assertThrows(IllegalArgumentException.class, () -> CableLine.attenuation(-0.01));
        assertThrows(IllegalArgumentException.class, () -> CableLine.attenuation(1));
        assertThrows(IllegalArgumentException.class, () -> CableLine.attenuation(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> CableLine.transmission(-1));
        assertTrue(CableLine.transmission(1e6) >= 0);
    }
}
