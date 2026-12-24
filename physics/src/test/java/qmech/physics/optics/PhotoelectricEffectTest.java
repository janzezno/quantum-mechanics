package qmech.physics.optics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PhotoelectricEffectTest {

    private static final double SODIUM = PhotoelectricEffect.SODIUM_WORK_FUNCTION_EV;

    @Test
    void electronsLeaveWithAtMostThePhotonEnergyLessTheWorkFunction() {
        // Mercury's blue line on sodium: hc/λ = 2.8437 eV, less 2.36 eV.
        assertEquals(0.4836742760, PhotoelectricEffect.maxKineticEnergyEv(DeBroglie.photonEnergyEv(436e-9), SODIUM), 1e-9);
        assertEquals(1.0368273543, PhotoelectricEffect.maxKineticEnergyEv(DeBroglie.photonEnergyEv(365e-9), SODIUM), 1e-9);
    }

    @Test
    void photonsBelowTheWorkFunctionGiveNoElectronsAnyEnergy() {
        assertEquals(0, PhotoelectricEffect.maxKineticEnergyEv(DeBroglie.photonEnergyEv(546e-9), SODIUM));
        assertEquals(0, PhotoelectricEffect.maxKineticEnergyEv(SODIUM, SODIUM));
    }

    @Test
    void theThresholdWavelengthIsHcOverTheWorkFunction() {
        assertEquals(525.356773e-9, PhotoelectricEffect.thresholdWavelength(SODIUM), 1e-15);
        assertEquals(SODIUM, DeBroglie.photonEnergyEv(PhotoelectricEffect.thresholdWavelength(SODIUM)), 1e-12);
    }

    @Test
    void rejectsImpossibleEnergies() {
        assertThrows(IllegalArgumentException.class, () -> PhotoelectricEffect.maxKineticEnergyEv(-1, SODIUM));
        assertThrows(IllegalArgumentException.class, () -> PhotoelectricEffect.maxKineticEnergyEv(3, 0));
        assertThrows(IllegalArgumentException.class, () -> PhotoelectricEffect.thresholdWavelength(Double.NaN));
    }
}
