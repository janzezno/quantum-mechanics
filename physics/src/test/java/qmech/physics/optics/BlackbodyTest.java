package qmech.physics.optics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BlackbodyTest {

    private static final Blackbody SUN = Blackbody.SUN;

    @Test
    void everyPhotonHasAtLeastNoEnergy() {
        assertEquals(1, SUN.photonsAbove(0), 0);
    }

    @Test
    void theMeanPhotonEnergyIsAbout2Point70KT() {
        // ⟨E⟩ = kT · Γ(4)ζ(4) / (Γ(3)ζ(3)) = kT · π⁴ / (30 ζ(3)) ≈ 2.7012 kT.
        double kT = Blackbody.BOLTZMANN_EV_PER_K * 5772;
        assertEquals(2.701178 * kT, SUN.meanPhotonEnergyEv(), 1e-6 * kT);
    }

    @Test
    void theSeriesMatchesPlancksSpectrumIntegratedDirectly() {
        for (double energy : new double[] {0.05, 0.3, 0.67, 1.12, 1.95, 3.1, 6.0}) {
            assertEquals(integratedFractionAbove(5772, energy), SUN.photonsAbove(energy), 1e-9, "above " + energy + " eV");
        }
        Blackbody cool = new Blackbody(300);
        assertEquals(integratedFractionAbove(300, 0.1), cool.photonsAbove(0.1), 1e-9);
    }

    @Test
    void fewerPhotonsLieAboveAHigherEnergy() {
        double previous = 1;
        for (double energy = 0.01; energy < 10; energy += 0.01) {
            double above = SUN.photonsAbove(energy);
            assertTrue(above < previous, "at " + energy + " eV");
            previous = above;
        }
        assertTrue(SUN.photonsAbove(100) < 1e-80);
    }

    @Test
    void aHotterBodyHasMorePhotonsAboveAGivenEnergy() {
        assertTrue(new Blackbody(6000).photonsAbove(2) > new Blackbody(5000).photonsAbove(2));
    }

    @Test
    void rejectsNonPhysicalInput() {
        assertThrows(IllegalArgumentException.class, () -> new Blackbody(0));
        assertThrows(IllegalArgumentException.class, () -> new Blackbody(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new Blackbody(Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> SUN.photonsAbove(-1));
        assertThrows(IllegalArgumentException.class, () -> SUN.photonsAbove(Double.NaN));
    }

    /** Planck's photon spectrum integrated with Simpson's rule, as a fraction of all photons. */
    static double integratedFractionAbove(double temperature, double energy) {
        double kT = Blackbody.BOLTZMANN_EV_PER_K * temperature;
        double all = simpson(1e-9, 60 * kT, kT);
        double above = simpson(energy, 60 * kT, kT);
        return above / all;
    }

    private static double simpson(double from, double to, double kT) {
        int steps = 400_000;
        double h = (to - from) / steps;
        double sum = density(from, kT) + density(to, kT);
        for (int i = 1; i < steps; i++) {
            sum += density(from + i * h, kT) * (i % 2 == 0 ? 2 : 4);
        }
        return sum * h / 3;
    }

    private static double density(double energy, double kT) {
        return energy * energy / Math.expm1(energy / kT);
    }
}
