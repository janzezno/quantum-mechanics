package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class BlochTomographyTest {

    @Test
    void eachAxisUsesItsOwnSampleSizeAndOutcomeSign() {
        assertEquals(new BlochVector(0.5, -0.25, 0), BlochVector.fromMeasurements(3, 1, 3, 5, 2, 2));
        assertEquals(new BlochVector(0, 0, -1), BlochVector.fromMeasurements(2, 2, 2, 2, 0, 3));
        assertEquals(BlochVector.MIXED, BlochVector.fromMeasurements(1, 1, 1, 1, 1, 1));
    }

    @Test
    void samplingNoiseOutsideTheBallProjectsToTheNearestPhysicalState() {
        BlochVector estimate = BlochVector.fromMeasurements(1, 0, 0, 1, 3, 1);
        assertEquals(2.0 / 3, estimate.x(), 1e-12);
        assertEquals(-2.0 / 3, estimate.y(), 1e-12);
        assertEquals(1.0 / 3, estimate.z(), 1e-12);
        assertEquals(1, estimate.length(), 1e-12);
    }

    @Test
    void requiresRealCountsOnAllThreeAxes() {
        assertThrows(IllegalArgumentException.class, () -> BlochVector.fromMeasurements(0, 0, 1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> BlochVector.fromMeasurements(1, 1, 0, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> BlochVector.fromMeasurements(1, 1, 1, 1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> BlochVector.fromMeasurements(-1, 2, 1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> BlochVector.fromMeasurements(1, 1, 2, -1, 1, 1));
    }

    @Test
    void repeatedMeasurementsRecoverBothPureAndMixedStates() {
        SplittableRandom random = new SplittableRandom(2026);
        for (BlochVector state : new BlochVector[]{MeasurementBasis.X.eigenstate(0), new BlochVector(-0.2, 0.6, -0.4), BlochVector.MIXED}) {
            int samples = 40_000;
            int x = 0;
            int y = 0;
            int z = 0;
            for (int i = 0; i < samples; i++) {
                x += state.measure(MeasurementBasis.X, random).outcome();
                y += state.measure(MeasurementBasis.Y, random).outcome();
                z += state.measure(MeasurementBasis.Z, random).outcome();
            }
            BlochVector estimate = BlochVector.fromMeasurements(samples - x, x, samples - y, y, samples - z, z);
            double tolerance = 4 / Math.sqrt(samples);
            assertEquals(state.x(), estimate.x(), tolerance);
            assertEquals(state.y(), estimate.y(), tolerance);
            assertEquals(state.z(), estimate.z(), tolerance);
        }
    }
}
