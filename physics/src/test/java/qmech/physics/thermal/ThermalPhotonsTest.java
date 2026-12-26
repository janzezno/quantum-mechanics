package qmech.physics.thermal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import qmech.physics.quantum.Decoherence;

class ThermalPhotonsTest {

    private static final double FREQUENCY = 5e9;
    // hf/k for 5 GHz, in K.
    private static final double QUANTUM_TEMPERATURE = 6.62607015e-34 * FREQUENCY / 1.380649e-23;

    @Test
    void theOccupationIsBoseEinsteins() {
        for (double temperature : new double[] {0.01, 0.1, 1, 4, 288}) {
            double expected = 1 / (Math.exp(QUANTUM_TEMPERATURE / temperature) - 1);
            assertEquals(expected, ThermalPhotons.occupation(FREQUENCY, temperature), expected * 1e-12);
        }
    }

    @Test
    void theShippedLadderAtFiveGigahertz() {
        assertEquals(16.2, ThermalPhotons.occupation(FREQUENCY, 4), 0.05);
        assertEquals(0.100, ThermalPhotons.occupation(FREQUENCY, 0.1), 0.002);
        assertTrue(ThermalPhotons.occupation(FREQUENCY, 0.01) < 1e-10);
        assertEquals(1200, ThermalPhotons.occupation(FREQUENCY, 288), 1);
    }

    @Test
    void itIsZeroAtAbsoluteZeroAndClassicalWhenHot() {
        assertEquals(0, ThermalPhotons.occupation(FREQUENCY, 0));
        // kT ≫ hf: n̄ → kT/hf − 1/2.
        double hot = 1e4;
        assertEquals(hot / QUANTUM_TEMPERATURE - 0.5, ThermalPhotons.occupation(FREQUENCY, hot), 1e-3);
    }

    @Test
    void itAgreesWithAQubitsThermalPolarization() {
        // A two-level system in the same bath has z = tanh(hf/2kT) = 1 / (2n̄ + 1).
        for (double temperature : new double[] {0.02, 0.3, 4, 77, 288}) {
            double photons = ThermalPhotons.occupation(FREQUENCY, temperature);
            assertEquals(Decoherence.thermalPolarization(FREQUENCY, temperature), 1 / (2 * photons + 1), 1e-12);
        }
    }

    @Test
    void invalidArgumentsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> ThermalPhotons.occupation(0, 4));
        assertThrows(IllegalArgumentException.class, () -> ThermalPhotons.occupation(FREQUENCY, -1));
        assertThrows(IllegalArgumentException.class, () -> ThermalPhotons.occupation(FREQUENCY, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> ThermalPhotons.occupation(Double.POSITIVE_INFINITY, 4));
    }
}
