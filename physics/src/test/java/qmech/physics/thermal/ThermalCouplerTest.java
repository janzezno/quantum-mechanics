package qmech.physics.thermal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import qmech.physics.quantum.BellState;
import qmech.physics.quantum.Chsh;
import qmech.physics.quantum.Concurrence;
import qmech.physics.quantum.DensityMatrix;

class ThermalCouplerTest {

    private static final double FREQUENCY = 5e9;
    private static final double EPS = 1e-12;
    private static final Chsh STANDARD = new Chsh(0, Math.PI / 2, Math.PI / 4, -Math.PI / 4);

    @Test
    void theVisibilityIsTheChanceBothModesAreEmpty() {
        // A thermal mode is empty with probability 1 / (1 + n̄).
        for (double photons : new double[] {0, 0.01, 0.1, 0.5, 2, 16}) {
            double empty = 1 / (1 + photons);
            assertEquals(empty * empty, ThermalCoupler.visibility(photons), EPS);
        }
        assertEquals(0, ThermalCoupler.visibility(Double.POSITIVE_INFINITY));
    }

    @Test
    void theShippedLadderAtFiveGigahertz() {
        assertTrue(ThermalCoupler.visibility(FREQUENCY, 0.01) > 1 - 1e-9);
        assertEquals(0.826, ThermalCoupler.visibility(FREQUENCY, 0.1), 0.001);
        assertEquals(0.709, ThermalCoupler.visibility(FREQUENCY, 0.13), 0.001);
        assertTrue(ThermalCoupler.visibility(FREQUENCY, 4) < 0.004);
        assertEquals(1, ThermalCoupler.visibility(FREQUENCY, 0));
    }

    @Test
    void pairsWarmerThanAbout130MillikelvinCannotBeatTheBellLimit() {
        // 2√2 v = 2 at n̄ = 2^¼ − 1, which is T = (hf/k) / ln(1 + 1/n̄) = 0.1305 K at 5 GHz.
        double limit = ThermalCoupler.bellLimitTemperature(FREQUENCY);
        assertEquals(0.1305, limit, 0.0001);
        assertEquals(1 / Math.sqrt(2), ThermalCoupler.visibility(FREQUENCY, limit), 1e-9);
        assertTrue(STANDARD.expected(ThermalCoupler.pair(BellState.PHI_PLUS, FREQUENCY, 0.125)).s() > 2);
        assertTrue(STANDARD.expected(ThermalCoupler.pair(BellState.PHI_PLUS, FREQUENCY, 0.135)).s() < 2);
    }

    @Test
    void colderIsNeverWorse() {
        double previous = 1;
        for (double temperature = 0.001; temperature < 300; temperature *= 1.1) {
            double visibility = ThermalCoupler.visibility(FREQUENCY, temperature);
            assertTrue(visibility <= previous, "Visibility rose at " + temperature + " K");
            previous = visibility;
        }
    }

    @Test
    void thePairIsAWernerStateOfThatVisibility() {
        for (double temperature : new double[] {0.01, 0.08, 0.13, 0.4, 4}) {
            double visibility = ThermalCoupler.visibility(FREQUENCY, temperature);
            DensityMatrix pair = ThermalCoupler.pair(BellState.PHI_PLUS, FREQUENCY, temperature);
            DensityMatrix werner = BellState.PHI_PLUS.werner(visibility);
            for (int row = 0; row < 4; row++) {
                for (int col = 0; col < 4; col++) {
                    assertEquals(werner.get(row, col).re(), pair.get(row, col).re(), EPS);
                    assertEquals(werner.get(row, col).im(), pair.get(row, col).im(), EPS);
                }
            }
            assertEquals(2 * Math.sqrt(2) * visibility, STANDARD.expected(pair).s(), 1e-9);
            assertEquals(Math.max(0, (3 * visibility - 1) / 2), Concurrence.of(pair), 1e-9);
        }
    }

    @Test
    void invalidArgumentsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> ThermalCoupler.visibility(-0.1));
        assertThrows(IllegalArgumentException.class, () -> ThermalCoupler.visibility(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> ThermalCoupler.visibility(FREQUENCY, -1));
        assertThrows(IllegalArgumentException.class, () -> ThermalCoupler.bellLimitTemperature(0));
    }
}
