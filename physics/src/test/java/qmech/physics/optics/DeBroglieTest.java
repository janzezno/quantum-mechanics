package qmech.physics.optics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DeBroglieTest {

    /** CODATA 2022, independent of the rest energy in eV the class uses. */
    private static final double ELECTRON_MASS = 9.1093837139e-31;

    @Test
    void slowElectronsFollowTheNonRelativisticFormula() {
        double energy = 1;
        double expected = DeBroglie.PLANCK_CONSTANT / Math.sqrt(2 * ELECTRON_MASS * energy * DeBroglie.ELEMENTARY_CHARGE);
        assertEquals(expected, DeBroglie.electronWavelength(energy), 1e-6 * expected);
    }

    @Test
    void hundredElectronVoltElectronsHaveTheTextbookWavelength() {
        assertEquals(1.2263659683e-10, DeBroglie.electronWavelength(100), 1e-19);
        assertEquals(1.7343858076e-10, DeBroglie.electronWavelength(50), 1e-19);
    }

    @Test
    void fastElectronsNeedTheRelativisticFormula() {
        double wavelength = DeBroglie.electronWavelength(100_000);
        assertEquals(3.7014366115e-12, wavelength, 1e-21);
        double nonRelativistic = DeBroglie.PLANCK_CONSTANT / Math.sqrt(2 * ELECTRON_MASS * 100_000 * DeBroglie.ELEMENTARY_CHARGE);
        assertTrue(nonRelativistic / wavelength > 1.04, "the relativistic correction is missing");
    }

    @Test
    void photonEnergyIsHcOverLambda() {
        assertEquals(1.9074492067, DeBroglie.photonEnergyEv(650e-9), 1e-9);
        assertEquals(650e-9, DeBroglie.photonWavelength(DeBroglie.photonEnergyEv(650e-9)), 1e-20);
    }

    @Test
    void rejectsEnergiesThatAreNotPositive() {
        assertThrows(IllegalArgumentException.class, () -> DeBroglie.electronWavelength(0));
        assertThrows(IllegalArgumentException.class, () -> DeBroglie.electronWavelength(-5));
        assertThrows(IllegalArgumentException.class, () -> DeBroglie.photonEnergyEv(Double.NaN));
    }
}
