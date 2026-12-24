package qmech.physics.optics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;
import qmech.physics.ChiSquared;

class PhotoelectricCellTest {

    private static final double SODIUM = PhotoelectricEffect.SODIUM_WORK_FUNCTION_EV;
    private static final double EFFICIENCY = 0.1;
    private static final double STEP = 0.001;

    private static final double[] YELLOW = line(578);
    private static final double[] GREEN = line(546);
    private static final double[] BLUE = line(436);
    private static final double[] VIOLET = line(405);
    private static final double[] ULTRAVIOLET = line(365);
    private static final double[] MERCURY = {YELLOW[0], GREEN[0], BLUE[0], VIOLET[0], ULTRAVIOLET[0]};

    @Test
    void noPhotonBelowTheThresholdEjectsAnElectronHoweverManyArrive() {
        for (double[] light : new double[][] {YELLOW, GREEN}) {
            PhotoelectricCell cell = new PhotoelectricCell(SODIUM, EFFICIENCY, STEP);
            SplittableRandom random = new SplittableRandom(41);
            for (int tick = 0; tick < 10_000; tick++) {
                cell.illuminate(light, 100, random);
            }
            assertEquals(1_000_000, cell.photons());
            assertEquals(0, cell.electrons());
            assertEquals(0, cell.voltage());
        }
    }

    @Test
    void aboveTheThresholdEachPhotonEjectsAnElectronWithTheQuantumEfficiency() {
        for (double[] light : new double[][] {BLUE, ULTRAVIOLET}) {
            PhotoelectricCell cell = new PhotoelectricCell(SODIUM, EFFICIENCY, 0);
            cell.illuminate(light, 200_000, new SplittableRandom(42));
            ChiSquared.assertFits(new long[] {cell.photons() - cell.electrons(), cell.electrons()}, new double[] {1 - EFFICIENCY, EFFICIENCY},
                    "electrons per photon");
        }
    }

    @Test
    void electronsClimbAgainstARetardingVoltageInProportionToTheirSpareEnergy() {
        double maxEnergy = PhotoelectricEffect.maxKineticEnergyEv(BLUE[0], SODIUM);
        for (double fraction : new double[] {0, 0.25, 0.5, 0.75, 0.95}) {
            PhotoelectricCell cell = new PhotoelectricCell(SODIUM, EFFICIENCY, 0, 0, 0, fraction * maxEnergy);
            cell.illuminate(BLUE, 400_000, new SplittableRandom(43));
            double arrives = EFFICIENCY * (1 - fraction);
            ChiSquared.assertFits(new long[] {cell.photons() - cell.electrons(), cell.electrons()}, new double[] {1 - arrives, arrives},
                    "electrons against " + fraction + " of the stopping voltage");
        }
    }

    @Test
    void noElectronClimbsPastTheStoppingVoltage() {
        double maxEnergy = PhotoelectricEffect.maxKineticEnergyEv(VIOLET[0], SODIUM);
        PhotoelectricCell cell = new PhotoelectricCell(SODIUM, EFFICIENCY, 0, 0, 0, maxEnergy);
        cell.illuminate(VIOLET, 1_000_000, new SplittableRandom(44));
        assertEquals(0, cell.electrons());
    }

    @Test
    void theElectrometerSettlesJustAboveTheStoppingVoltage() {
        for (double[] light : new double[][] {BLUE, VIOLET, ULTRAVIOLET}) {
            double stopping = PhotoelectricEffect.maxKineticEnergyEv(light[0], SODIUM);
            PhotoelectricCell cell = new PhotoelectricCell(SODIUM, EFFICIENCY, STEP);
            cell.illuminate(light, 2_000_000, new SplittableRandom(45));
            assertTrue(cell.voltage() >= stopping && cell.voltage() < stopping + STEP,
                    () -> "settled at " + cell.voltage() + " V for a stopping voltage of " + stopping + " V");
        }
    }

    @Test
    void theElectrometerChargesExponentially() {
        // dV/dN = η·step·(1 − V/K_max): after N photons V = K_max·(1 − exp(−η·step·N/K_max)), up to the size of a step.
        double stopping = PhotoelectricEffect.maxKineticEnergyEv(VIOLET[0], SODIUM);
        double timeConstant = stopping / (EFFICIENCY * STEP);
        for (double constants : new double[] {0.5, 1, 2}) {
            int photons = (int) Math.round(constants * timeConstant);
            double total = 0;
            int runs = 20;
            for (int seed = 0; seed < runs; seed++) {
                PhotoelectricCell cell = new PhotoelectricCell(SODIUM, EFFICIENCY, STEP);
                cell.illuminate(VIOLET, photons, new SplittableRandom(460 + seed));
                total += cell.voltage();
            }
            double expected = stopping * (1 - Math.exp(-constants));
            assertEquals(expected, total / runs, 0.02 * expected, "mean reading after " + constants + " time constants");
        }
    }

    @Test
    void mixedLightChargesTheElectrometerToItsHighestFrequency() {
        double stopping = PhotoelectricEffect.maxKineticEnergyEv(ULTRAVIOLET[0], SODIUM);
        PhotoelectricCell cell = new PhotoelectricCell(SODIUM, EFFICIENCY, STEP);
        cell.illuminate(MERCURY, 5_000_000, new SplittableRandom(47));
        assertTrue(cell.voltage() >= stopping && cell.voltage() < stopping + STEP, () -> "settled at " + cell.voltage() + " V");
    }

    @Test
    void mixedLightPicksEachLineEquallyOften() {
        PhotoelectricCell cell = new PhotoelectricCell(SODIUM, EFFICIENCY, 0);
        cell.illuminate(MERCURY, 300_000, new SplittableRandom(48));
        double ejects = EFFICIENCY * 3 / 5;
        ChiSquared.assertFits(new long[] {cell.photons() - cell.electrons(), cell.electrons()}, new double[] {1 - ejects, ejects}, "mixed light");
    }

    @Test
    void brighterLightOnlyChargesItFaster() {
        PhotoelectricCell bright = new PhotoelectricCell(SODIUM, EFFICIENCY, STEP);
        SplittableRandom brightRandom = new SplittableRandom(49);
        for (int tick = 0; tick < 100; tick++) {
            bright.illuminate(BLUE, 100, brightRandom);
        }
        PhotoelectricCell dim = new PhotoelectricCell(SODIUM, EFFICIENCY, STEP);
        SplittableRandom dimRandom = new SplittableRandom(49);
        for (int tick = 0; tick < 1_000; tick++) {
            dim.illuminate(BLUE, 10, dimRandom);
        }
        assertEquals(bright.photons(), dim.photons());
        assertEquals(bright.electrons(), dim.electrons());
        assertEquals(bright.voltage(), dim.voltage());
    }

    @Test
    void aRestoredCellCarriesOnWhereItStopped() {
        PhotoelectricCell cell = new PhotoelectricCell(SODIUM, EFFICIENCY, STEP);
        cell.illuminate(BLUE, 3_000, new SplittableRandom(50));
        PhotoelectricCell restored = new PhotoelectricCell(SODIUM, EFFICIENCY, STEP, cell.photons(), cell.electrons(), cell.voltage());
        assertEquals(cell.photons(), restored.photons());
        assertEquals(cell.electrons(), restored.electrons());
        assertEquals(cell.voltage(), restored.voltage());
        cell.illuminate(BLUE, 1_000, new SplittableRandom(51));
        restored.illuminate(BLUE, 1_000, new SplittableRandom(51));
        assertEquals(cell.electrons(), restored.electrons());
        assertEquals(cell.voltage(), restored.voltage());
    }

    @Test
    void rejectsImpossibleCells() {
        assertThrows(IllegalArgumentException.class, () -> new PhotoelectricCell(0, EFFICIENCY, STEP));
        assertThrows(IllegalArgumentException.class, () -> new PhotoelectricCell(SODIUM, 1.5, STEP));
        assertThrows(IllegalArgumentException.class, () -> new PhotoelectricCell(SODIUM, EFFICIENCY, -STEP));
        assertThrows(IllegalArgumentException.class, () -> new PhotoelectricCell(SODIUM, EFFICIENCY, STEP, 10, 11, 0));
        assertThrows(IllegalArgumentException.class, () -> new PhotoelectricCell(SODIUM, EFFICIENCY, STEP, 0, 0, Double.NaN));
        PhotoelectricCell cell = new PhotoelectricCell(SODIUM, EFFICIENCY, STEP);
        assertThrows(IllegalArgumentException.class, () -> cell.illuminate(BLUE, -1, new SplittableRandom(52)));
        assertThrows(IllegalArgumentException.class, () -> cell.illuminate(new double[0], 1, new SplittableRandom(52)));
    }

    private static double[] line(int nanometres) {
        return new double[] {DeBroglie.photonEnergyEv(nanometres / 1e9)};
    }
}
