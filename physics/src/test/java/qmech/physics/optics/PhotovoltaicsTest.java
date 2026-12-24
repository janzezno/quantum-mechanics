package qmech.physics.optics;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PhotovoltaicsTest {

    private static final Blackbody SUN = Blackbody.SUN;
    private static final double SILICON = 1.12;
    private static final double SELENIUM = 1.95;

    @Test
    void theUltimateEfficiencyPeaksAt44PercentNearAGapOf2Point2KT() {
        // Shockley & Queisser (1961), J. Appl. Phys. 32, 510: the ultimate efficiency u(x_g) of one gap under a
        // blackbody has its maximum, 44 %, at x_g = E_g / kT ≈ 2.2.
        double kT = Blackbody.BOLTZMANN_EV_PER_K * SUN.temperature();
        double best = 0;
        double bestX = 0;
        for (double x = 1.0; x < 4.0; x += 0.001) {
            double efficiency = Photovoltaics.efficiency(SUN, x * kT);
            if (efficiency > best) {
                best = efficiency;
                bestX = x;
            }
        }
        assertEquals(0.44, best, 0.002);
        assertEquals(2.17, bestX, 0.03);
    }

    @Test
    void oneCellKeepsItsGapFromEveryPhotonAboveIt() {
        // η = E_g · N(E ≥ E_g) / (N · ⟨E⟩), checked against Planck's spectrum integrated directly.
        double expected = SILICON * BlackbodyTest.integratedFractionAbove(SUN.temperature(), SILICON) / SUN.meanPhotonEnergyEv();
        assertEquals(expected, Photovoltaics.efficiency(SUN, SILICON), 1e-9);
    }

    @Test
    void theShippedCellsUnderTheSun() {
        assertEquals(0.438, Photovoltaics.efficiency(SUN, SILICON), 0.001);
        assertEquals(0.304, Photovoltaics.efficiency(SUN, SELENIUM), 0.001);
        assertEquals(0.568, Photovoltaics.efficiency(SUN, SELENIUM, SILICON), 0.001);
    }

    @Test
    void aWideGapOverANarrowOneSharesTheSpectrum() {
        double[] cells = Photovoltaics.contributions(SUN, SELENIUM, SILICON);
        double top = SELENIUM * SUN.photonsAbove(SELENIUM) / SUN.meanPhotonEnergyEv();
        double bottom = SILICON * (SUN.photonsAbove(SILICON) - SUN.photonsAbove(SELENIUM)) / SUN.meanPhotonEnergyEv();
        assertArrayEquals(new double[] {top, bottom}, cells, 1e-12);
        assertTrue(Photovoltaics.efficiency(SUN, SELENIUM, SILICON) > Photovoltaics.efficiency(SUN, SILICON));
    }

    @Test
    void aNarrowGapOnTopLeavesTheCellBelowNothing() {
        double[] cells = Photovoltaics.contributions(SUN, SILICON, SELENIUM);
        assertEquals(Photovoltaics.efficiency(SUN, SILICON), cells[0], 0);
        assertEquals(0, cells[1], 0);
        assertEquals(Photovoltaics.efficiency(SUN, SILICON), Photovoltaics.efficiency(SUN, SILICON, SELENIUM), 0);
    }

    @Test
    void aSecondCellOfTheSameGapGetsNothing() {
        assertArrayEquals(new double[] {Photovoltaics.efficiency(SUN, SILICON), 0}, Photovoltaics.contributions(SUN, SILICON, SILICON), 0);
    }

    @Test
    void aCellBelowTwoOthersGetsOnlyWhatBothLetThrough() {
        double[] cells = Photovoltaics.contributions(SUN, 1.5, 2.0, 1.0);
        assertEquals(0, cells[1], 0);
        assertEquals(1.0 * (SUN.photonsAbove(1.0) - SUN.photonsAbove(1.5)) / SUN.meanPhotonEnergyEv(), cells[2], 1e-12);
    }

    @Test
    void tooNarrowOrTooWideAGapWastesTheLight() {
        assertTrue(Photovoltaics.efficiency(SUN, 0.01) < 0.01);
        assertTrue(Photovoltaics.efficiency(SUN, 10) < 1e-5);
    }

    @Test
    void noCellsMakeNothing() {
        assertEquals(0, Photovoltaics.efficiency(SUN), 0);
        assertEquals(0, Photovoltaics.contributions(SUN).length);
    }

    @Test
    void rejectsNonPhysicalGaps() {
        assertThrows(IllegalArgumentException.class, () -> Photovoltaics.efficiency(SUN, 0));
        assertThrows(IllegalArgumentException.class, () -> Photovoltaics.efficiency(SUN, -1));
        assertThrows(IllegalArgumentException.class, () -> Photovoltaics.efficiency(SUN, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> Photovoltaics.efficiency(SUN, Double.POSITIVE_INFINITY));
    }
}
