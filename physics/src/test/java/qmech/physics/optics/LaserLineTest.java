package qmech.physics.optics;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LaserLineTest {

    private static final double SILICON = 1.12;
    private static final double SELENIUM = 1.95;

    @Test
    void everyPhotonOfALineCarriesTheSameEnergy() {
        LaserLine line = LaserLine.ofWavelength(630e-9);
        assertEquals(DeBroglie.photonEnergyEv(630e-9), line.photonEnergyEv(), 1e-15);
        assertEquals(line.photonEnergyEv(), line.meanPhotonEnergyEv(), 0);
        assertEquals(1, line.photonsAbove(0), 0);
        assertEquals(1, line.photonsAbove(line.photonEnergyEv()), 0);
        assertEquals(0, line.photonsAbove(Math.nextUp(line.photonEnergyEv())), 0);
    }

    @Test
    void aCellKeepsItsGapOverThePhotonEnergyOfALineAboveIt() {
        LaserLine red = LaserLine.ofWavelength(630e-9);
        assertEquals(SELENIUM / red.photonEnergyEv(), Photovoltaics.efficiency(red, SELENIUM), 1e-12);
        assertEquals(0.991, Photovoltaics.efficiency(red, SELENIUM), 0.001);
        assertEquals(0.569, Photovoltaics.efficiency(red, SILICON), 0.001);
    }

    @Test
    void aLineBelowTheGapGivesNothing() {
        assertEquals(0, Photovoltaics.efficiency(LaserLine.ofWavelength(640e-9), SELENIUM), 0);
    }

    @Test
    void aLineGoesWhollyToTheFirstCellWhoseGapItClears() {
        LaserLine red = LaserLine.ofWavelength(630e-9);
        assertArrayEquals(new double[] {SELENIUM / red.photonEnergyEv(), 0}, Photovoltaics.contributions(red, SELENIUM, SILICON), 1e-12);
        LaserLine deepRed = LaserLine.ofWavelength(640e-9);
        assertArrayEquals(new double[] {0, SILICON / deepRed.photonEnergyEv()}, Photovoltaics.contributions(deepRed, SELENIUM, SILICON), 1e-12);
    }

    @Test
    void noLineGivesMoreThanItsPower() {
        double[] gaps = {SILICON, SELENIUM, 0.5, 3.0};
        for (int nm = 300; nm <= 1200; nm++) {
            LaserLine line = LaserLine.ofWavelength(nm / 1e9);
            for (double top : gaps) {
                for (double bottom : gaps) {
                    double efficiency = Photovoltaics.efficiency(line, top, bottom);
                    assertTrue(efficiency >= 0 && efficiency <= 1, nm + " nm on " + top + "/" + bottom + " gave " + efficiency);
                }
            }
        }
    }

    @Test
    void aLineHasAPositiveFiniteEnergy() {
        assertThrows(IllegalArgumentException.class, () -> new LaserLine(0));
        assertThrows(IllegalArgumentException.class, () -> new LaserLine(-1));
        assertThrows(IllegalArgumentException.class, () -> new LaserLine(Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> new LaserLine(Double.NaN));
    }
}
