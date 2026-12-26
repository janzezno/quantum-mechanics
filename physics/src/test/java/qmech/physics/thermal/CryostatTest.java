package qmech.physics.thermal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CryostatTest {

    private static final double AMBIENT = 288;
    private static final Cryostat CRYOSTAT = new Cryostat(4, 30, 120);

    @Test
    void coolingClosesTheGapToTheBaseByEOverOneTimeConstant() {
        double after = CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 1, 30);
        assertEquals(4 + 284 * Math.exp(-1), after, 1e-9);
    }

    @Test
    void warmingClosesTheGapToTheSurroundingsByEOverItsOwnTimeConstant() {
        double after = CRYOSTAT.temperatureAfter(4, AMBIENT, 0, 120);
        assertEquals(AMBIENT - 284 * Math.exp(-1), after, 1e-9);
    }

    @Test
    void moreColdHeadsCoolFasterToTheSameBase() {
        assertEquals(CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 1, 30), CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 2, 15), 1e-9);
        assertEquals(CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 1, 30), CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 3, 10), 1e-9);
        assertEquals(4, CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 4, 1e9), 1e-12);
        assertTrue(CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 2, 30) < CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 1, 30));
    }

    @Test
    void aShippedCoolerReachesWithinOneKelvinOfItsBaseInAboutThreeMinutes() {
        // 284 K · e^(−t/30 s) = 1 K at t = 30 s · ln 284 ≈ 169 s.
        assertTrue(CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 1, 165) > 5);
        assertTrue(CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 1, 175) < 5);
    }

    @Test
    void stepsComposeToOneLongStep() {
        double stepped = AMBIENT;
        for (int i = 0; i < 400; i++) {
            stepped = CRYOSTAT.temperatureAfter(stepped, AMBIENT, 1, 0.5);
        }
        assertEquals(CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 1, 200), stepped, 1e-9);

        double warming = 4;
        for (int i = 0; i < 400; i++) {
            warming = CRYOSTAT.temperatureAfter(warming, AMBIENT, 0, 0.5);
        }
        assertEquals(CRYOSTAT.temperatureAfter(4, AMBIENT, 0, 200), warming, 1e-9);
    }

    @Test
    void aPartlyCooledStretchCoolsForItsHeadSecondsThenWarmsForTheRest() {
        double cooled = CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 1, 0.5);
        assertEquals(CRYOSTAT.temperatureAfter(cooled, AMBIENT, 0, 4.5), CRYOSTAT.temperatureAfterDuty(AMBIENT, AMBIENT, 0.5, 4.5), 1e-12);
        assertEquals(CRYOSTAT.temperatureAfter(100, AMBIENT, 2, 1), CRYOSTAT.temperatureAfterDuty(100, AMBIENT, 2, 0), 1e-12);
        assertEquals(CRYOSTAT.temperatureAfter(100, AMBIENT, 0, 3), CRYOSTAT.temperatureAfterDuty(100, AMBIENT, 0, 3), 1e-12);
        assertEquals(123.4, CRYOSTAT.temperatureAfterDuty(123.4, AMBIENT, 0, 0));
    }

    @Test
    void aHeadRunningOneTickInTwentyHoldsBetweenItsBaseAndTheSurroundings() {
        double held = AMBIENT;
        for (int i = 0; i < 20_000; i++) {
            held = CRYOSTAT.temperatureAfterDuty(held, AMBIENT, 0.05, 0.95);
        }
        // Fixed point of T → a(1 − w) + w·b(1 − c) + w·c·T, with c = e^(−0.05/30) and w = e^(−0.95/120).
        double c = Math.exp(-0.05 / 30);
        double w = Math.exp(-0.95 / 120);
        assertEquals((AMBIENT * (1 - w) + w * 4 * (1 - c)) / (1 - w * c), held, 1e-9);
        assertTrue(held > 230 && held < 250, "held at " + held);
    }

    @Test
    void theTemperatureNeverOvershoots() {
        for (double seconds = 0; seconds <= 10_000; seconds += 7.3) {
            double cooled = CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 1, seconds);
            double warmed = CRYOSTAT.temperatureAfter(4, AMBIENT, 0, seconds);
            assertTrue(cooled >= 4 && cooled <= AMBIENT, "cooled " + cooled);
            assertTrue(warmed >= 4 && warmed <= AMBIENT, "warmed " + warmed);
        }
        assertEquals(4, CRYOSTAT.temperatureAfter(AMBIENT, AMBIENT, 1, 1e9), 1e-12);
        assertEquals(AMBIENT, CRYOSTAT.temperatureAfter(4, AMBIENT, 0, 1e9), 1e-12);
    }

    @Test
    void anUnpoweredInteriorFollowsItsSurroundingsBothWays() {
        assertTrue(CRYOSTAT.temperatureAfter(250, 300, 0, 60) > 250);
        assertTrue(CRYOSTAT.temperatureAfter(330, 300, 0, 60) < 330);
    }

    @Test
    void noTimeChangesNothing() {
        assertEquals(123.4, CRYOSTAT.temperatureAfter(123.4, AMBIENT, 1, 0));
        assertEquals(123.4, CRYOSTAT.temperatureAfter(123.4, AMBIENT, 0, 0));
    }

    @Test
    void rejectsUnphysicalArguments() {
        assertThrows(IllegalArgumentException.class, () -> new Cryostat(-1, 30, 120));
        assertThrows(IllegalArgumentException.class, () -> new Cryostat(4, 0, 120));
        assertThrows(IllegalArgumentException.class, () -> new Cryostat(4, 30, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> CRYOSTAT.temperatureAfter(288, 288, 1, -1));
        assertThrows(IllegalArgumentException.class, () -> CRYOSTAT.temperatureAfter(-3, 288, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> CRYOSTAT.temperatureAfter(288, Double.NaN, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> CRYOSTAT.temperatureAfter(288, 288, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> CRYOSTAT.temperatureAfterDuty(288, 288, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> CRYOSTAT.temperatureAfterDuty(288, 288, 1, Double.NaN));
    }
}
