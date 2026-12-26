package qmech.physics.thermal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DilutionCryostatTest {

    private static final double AMBIENT = 288;
    private static final Cryostat PRECOOLER = new Cryostat(4, 30, 120);
    private static final DilutionCryostat FRIDGE = new DilutionCryostat(PRECOOLER, 4.2, 0.01, 20);
    // 284 K · e^(−t/30 s) = 0.2 K.
    private static final double CONDENSING_TIME = 30 * Math.log(284 / 0.2);

    @Test
    void aboveTheCondensingPointItPrecoolsAlongTheCryocoolerCurve() {
        for (double seconds : new double[] {0, 10, 60, 200}) {
            assertEquals(PRECOOLER.temperatureAfter(AMBIENT, AMBIENT, 1, seconds), FRIDGE.temperatureAfter(AMBIENT, AMBIENT, true, seconds), 1e-12);
        }
    }

    @Test
    void aPartlyPoweredStretchRunsForItsRunningSecondsThenWarms() {
        double ran = FRIDGE.temperatureAfter(1, AMBIENT, true, 0.25);
        assertEquals(FRIDGE.temperatureAfter(ran, AMBIENT, false, 0.25), FRIDGE.temperatureAfterDuty(1, AMBIENT, 0.25, 0.25), 1e-12);
        assertEquals(FRIDGE.temperatureAfter(AMBIENT, AMBIENT, true, 7), FRIDGE.temperatureAfterDuty(AMBIENT, AMBIENT, 7, 0), 1e-12);
        assertEquals(FRIDGE.temperatureAfter(0.5, AMBIENT, false, 7), FRIDGE.temperatureAfterDuty(0.5, AMBIENT, 0, 7), 1e-12);
        assertThrows(IllegalArgumentException.class, () -> FRIDGE.temperatureAfterDuty(1, AMBIENT, 1, -1));
    }

    @Test
    void itReachesTheCondensingPointWhenThePrecoolerDoes() {
        assertEquals(4.2, FRIDGE.temperatureAfter(AMBIENT, AMBIENT, true, CONDENSING_TIME), 1e-9);
        assertEquals(CONDENSING_TIME, FRIDGE.secondsToCondense(AMBIENT), 1e-9);
        assertEquals(0, FRIDGE.secondsToCondense(4.2), 1e-12);
        assertEquals(0, FRIDGE.secondsToCondense(1), 1e-12);
    }

    @Test
    void belowItTheSquareOfTheTemperatureClosesItsGapToTheBaseByEOverOneTimeConstant() {
        // Cooling power ∝ T² against a heat capacity ∝ T: d(T²)/dt = −(T² − T_base²)/τ.
        double after = FRIDGE.temperatureAfter(4.2, AMBIENT, true, 20);
        assertEquals(Math.sqrt(1e-4 + (4.2 * 4.2 - 1e-4) * Math.exp(-1)), after, 1e-12);
        double twice = FRIDGE.temperatureAfter(1, AMBIENT, true, 40);
        assertEquals(Math.sqrt(1e-4 + (1 - 1e-4) * Math.exp(-2)), twice, 1e-12);
    }

    @Test
    void anIntervalAcrossTheCondensingPointPrecoolsThenDilutes() {
        double after = FRIDGE.temperatureAfter(AMBIENT, AMBIENT, true, CONDENSING_TIME + 20);
        assertEquals(FRIDGE.temperatureAfter(4.2, AMBIENT, true, 20), after, 1e-9);
    }

    @Test
    void stepsComposeToOneLongStepAcrossBothStages() {
        double stepped = AMBIENT;
        for (int i = 0; i < 1000; i++) {
            stepped = FRIDGE.temperatureAfter(stepped, AMBIENT, true, 0.5);
        }
        assertEquals(FRIDGE.temperatureAfter(AMBIENT, AMBIENT, true, 500), stepped, 1e-9);

        double warming = 0.01;
        for (int i = 0; i < 400; i++) {
            warming = FRIDGE.temperatureAfter(warming, AMBIENT, false, 0.5);
        }
        assertEquals(FRIDGE.temperatureAfter(0.01, AMBIENT, false, 200), warming, 1e-9);
    }

    @Test
    void withoutPowerItWarmsAlongTheCryostatCurve() {
        for (double seconds : new double[] {0, 1, 120, 1000}) {
            assertEquals(PRECOOLER.temperatureAfter(0.01, AMBIENT, 0, seconds), FRIDGE.temperatureAfter(0.01, AMBIENT, false, seconds), 1e-12);
        }
    }

    @Test
    void runningItSettlesAtTheBaseAndNeverBelow() {
        assertEquals(0.01, FRIDGE.temperatureAfter(AMBIENT, AMBIENT, true, 1e6), 1e-12);
        double previous = AMBIENT;
        for (double seconds = 0; seconds <= 2000; seconds += 3.7) {
            double temperature = FRIDGE.temperatureAfter(AMBIENT, AMBIENT, true, seconds);
            assertTrue(temperature <= previous + 1e-12, "cools monotonically");
            assertTrue(temperature >= 0.01, "never below its base");
            previous = temperature;
        }
        assertEquals(0.01, FRIDGE.temperatureAfter(0.005, AMBIENT, true, 1e6), 1e-12);
    }

    @Test
    void theShapeOfTheDilutionStageSetsWhenItGetsColdEnough() {
        // T² = T_base² + (T_c² − T_base²)·e^(−t/τ) falls to 0.13² K² at t = τ·ln((17.64 − 1e-4) / (0.0169 − 1e-4)).
        double seconds = 20 * Math.log((17.64 - 1e-4) / (0.0169 - 1e-4));
        assertEquals(0.13, FRIDGE.temperatureAfter(4.2, AMBIENT, true, seconds), 1e-9);
        assertEquals(seconds, FRIDGE.secondsToReach(4.2, 0.13), 1e-9);
        assertEquals(CONDENSING_TIME + seconds, FRIDGE.secondsToReach(AMBIENT, 0.13), 1e-9);
        assertEquals(Double.POSITIVE_INFINITY, FRIDGE.secondsToReach(AMBIENT, 0.01));
        assertEquals(0, FRIDGE.secondsToReach(0.05, 0.13), 1e-12);
    }

    @Test
    void invalidArgumentsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new DilutionCryostat(PRECOOLER, 4, 0.01, 20));
        assertThrows(IllegalArgumentException.class, () -> new DilutionCryostat(PRECOOLER, 4.2, 4.2, 20));
        assertThrows(IllegalArgumentException.class, () -> new DilutionCryostat(PRECOOLER, 4.2, -1, 20));
        assertThrows(IllegalArgumentException.class, () -> new DilutionCryostat(PRECOOLER, 4.2, 0.01, 0));
        assertThrows(IllegalArgumentException.class, () -> new DilutionCryostat(PRECOOLER, 4.2, 0.01, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> new DilutionCryostat(PRECOOLER, Double.NaN, 0.01, 20));
        assertThrows(IllegalArgumentException.class, () -> FRIDGE.temperatureAfter(-1, AMBIENT, true, 1));
        assertThrows(IllegalArgumentException.class, () -> FRIDGE.temperatureAfter(AMBIENT, AMBIENT, true, -1));
        assertThrows(IllegalArgumentException.class, () -> FRIDGE.secondsToReach(AMBIENT, Double.NaN));
    }
}
