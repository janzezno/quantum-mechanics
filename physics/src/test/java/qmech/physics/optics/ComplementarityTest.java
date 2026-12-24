package qmech.physics.optics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ComplementarityTest {

    private static final double EPS = 1e-15;

    @Test
    void withoutWhichPathInformationTheFringesAreFull() {
        assertEquals(1, Complementarity.visibility(0), EPS);
    }

    @Test
    void fullWhichPathInformationDestroysTheFringes() {
        assertEquals(0, Complementarity.visibility(1), EPS);
    }

    @Test
    void pureMarkersSaturateTheComplementarityBound() {
        for (int step = 0; step <= 20; step++) {
            double distinguishability = step / 20.0;
            double visibility = Complementarity.visibility(distinguishability);
            assertEquals(1, visibility * visibility + distinguishability * distinguishability, 1e-14, "D = " + distinguishability);
            assertEquals(distinguishability, Complementarity.distinguishability(visibility), 1e-7, "D back from V");
        }
        assertEquals(0.8, Complementarity.visibility(0.6), EPS);
    }

    @Test
    void detectorsCombineByMultiplyingTheirMarkerOverlaps() {
        double first = 0.6;
        double second = 0.8;
        double combined = Complementarity.combine(first, second);
        assertEquals(Complementarity.visibility(first) * Complementarity.visibility(second), Complementarity.visibility(combined), 1e-14);
        assertEquals(second, Complementarity.combine(0, second), EPS);
        assertEquals(1, Complementarity.combine(1, second), EPS);
        assertEquals(Complementarity.combine(first, second), Complementarity.combine(second, first), EPS);
    }

    @Test
    void rejectsValuesOutsideZeroToOne() {
        assertThrows(IllegalArgumentException.class, () -> Complementarity.visibility(-0.1));
        assertThrows(IllegalArgumentException.class, () -> Complementarity.visibility(1.1));
        assertThrows(IllegalArgumentException.class, () -> Complementarity.distinguishability(2));
        assertThrows(IllegalArgumentException.class, () -> Complementarity.combine(0.5, Double.NaN));
    }
}
