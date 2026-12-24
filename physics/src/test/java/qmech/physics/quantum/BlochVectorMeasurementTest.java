package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import qmech.physics.ChiSquared;

class BlochVectorMeasurementTest {

    private static final double EPS = 1e-12;
    private static final int SAMPLES = 20_000;

    @Test
    void probabilitiesAreTheTraceOfTheProjectorTimesRho() {
        // P(outcome) = tr(Π ρ), where Π = |e⟩⟨e| is the density matrix of the outcome's eigenstate.
        RandomGenerator random = new SplittableRandom(40);
        for (int trial = 0; trial < 100; trial++) {
            BlochVector state = BlochVectorTest.randomVectorInBall(random);
            for (MeasurementBasis basis : MeasurementBasis.values()) {
                for (int outcome = 0; outcome < 2; outcome++) {
                    double expected = basis.eigenstate(outcome).toDensityMatrix().multiply(state.toDensityMatrix()).trace().re();
                    assertEquals(expected, state.probability(basis, outcome), EPS, basis + " outcome " + outcome + " of " + state);
                }
            }
        }
        assertThrows(IllegalArgumentException.class, () -> BlochVector.MIXED.probability(MeasurementBasis.Z, -1));
    }

    @Test
    void probabilitiesAlongAnyAxisAreTheTraceOfTheProjectorTimesRho() {
        RandomGenerator random = new SplittableRandom(52);
        for (int trial = 0; trial < 100; trial++) {
            BlochVector state = BlochVectorTest.randomVectorInBall(random);
            BlochVector inBall = BlochVectorTest.randomVectorInBall(random);
            double length = inBall.length();
            BlochVector axis = new BlochVector(inBall.x() / length, inBall.y() / length, inBall.z() / length);
            BlochVector opposite = new BlochVector(-axis.x(), -axis.y(), -axis.z());
            double up = axis.toDensityMatrix().multiply(state.toDensityMatrix()).trace().re();
            double down = opposite.toDensityMatrix().multiply(state.toDensityMatrix()).trace().re();
            assertEquals(up, state.probabilityAlong(axis, 0), EPS, "outcome 0 along " + axis + " of " + state);
            assertEquals(down, state.probabilityAlong(axis, 1), EPS, "outcome 1 along " + axis + " of " + state);
        }
        for (MeasurementBasis basis : MeasurementBasis.values()) {
            BlochVector state = new BlochVector(0.3, -0.5, 0.6);
            assertEquals(state.probability(basis, 0), state.probabilityAlong(basis.eigenstate(0), 0), EPS, "outcome 0 along the " + basis + " axis");
            assertEquals(state.probability(basis, 1), state.probabilityAlong(basis.eigenstate(0), 1), EPS, "outcome 1 along the " + basis + " axis");
        }
        BlochVector z = MeasurementBasis.Z.eigenstate(0);
        assertThrows(IllegalArgumentException.class, () -> z.probabilityAlong(new BlochVector(0, 0, 0.5), 0), "an axis that is no unit vector");
        assertThrows(IllegalArgumentException.class, () -> z.probabilityAlong(z, 2), "outcome 2");
    }

    @Test
    void plusMeasuresFiftyFiftyInZAndAlwaysZeroInX() {
        BlochVector plus = MeasurementBasis.Z.eigenstate(0).apply(Gates.H);
        assertOutcomes(plus, MeasurementBasis.Z, 0.5, new SplittableRandom(41), "|+⟩ in Z");
        assertOutcomes(plus, MeasurementBasis.X, 0, new SplittableRandom(42), "|+⟩ in X");
    }

    @Test
    void measurementsFollowTheBornRuleInEveryBasis() {
        // Ry(θ) then Rz(φ) on |0⟩ points along (sinθ·cosφ, sinθ·sinφ, cosθ); shrinking it by r mixes the state.
        // P(outcome 1) = (1 − r·component) / 2.
        double theta = 1.0;
        double phi = 0.8;
        double r = 0.6;
        BlochVector pure = MeasurementBasis.Z.eigenstate(0).apply(Gates.ry(theta)).apply(Gates.rz(phi));
        BlochVector mixed = new BlochVector(r * pure.x(), r * pure.y(), r * pure.z());
        double x = Math.sin(theta) * Math.cos(phi);
        double y = Math.sin(theta) * Math.sin(phi);
        double z = Math.cos(theta);
        assertOutcomes(pure, MeasurementBasis.X, (1 - x) / 2, new SplittableRandom(43), "pure state in X");
        assertOutcomes(pure, MeasurementBasis.Y, (1 - y) / 2, new SplittableRandom(44), "pure state in Y");
        assertOutcomes(pure, MeasurementBasis.Z, (1 - z) / 2, new SplittableRandom(45), "pure state in Z");
        assertOutcomes(mixed, MeasurementBasis.X, (1 - r * x) / 2, new SplittableRandom(46), "mixed state in X");
        assertOutcomes(mixed, MeasurementBasis.Y, (1 - r * y) / 2, new SplittableRandom(47), "mixed state in Y");
        assertOutcomes(mixed, MeasurementBasis.Z, (1 - r * z) / 2, new SplittableRandom(48), "mixed state in Z");
    }

    @Test
    void theMixedStateGivesFiftyFiftyInEveryBasis() {
        RandomGenerator random = new SplittableRandom(49);
        for (MeasurementBasis basis : MeasurementBasis.values()) {
            assertOutcomes(BlochVector.MIXED, basis, 0.5, random, "the mixed state in " + basis);
        }
    }

    @Test
    void aMeasurementCollapsesOntoTheEigenstateOfItsOutcome() {
        RandomGenerator random = new SplittableRandom(50);
        for (int trial = 0; trial < 300; trial++) {
            BlochVector state = BlochVectorTest.randomVectorInBall(random);
            MeasurementBasis basis = MeasurementBasis.values()[trial % 3];
            QubitMeasurement first = state.measure(basis, random);
            assertEquals(basis.eigenstate(first.outcome()), first.state(), basis + " measurement of " + state);
            for (int repeat = 0; repeat < 10; repeat++) {
                QubitMeasurement again = first.state().measure(basis, random);
                assertEquals(first.outcome(), again.outcome(), "measuring again in " + basis + " repeats the outcome");
                assertEquals(first.state(), again.state());
            }
        }
    }

    @Test
    void measuringXAfterZRandomizesZAgain() {
        RandomGenerator random = new SplittableRandom(51);
        long[] zThenZ = new long[2];
        long[] zThenXThenZ = new long[2];
        while (zThenXThenZ[0] + zThenXThenZ[1] < SAMPLES) {
            QubitMeasurement z = BlochVector.MIXED.measure(MeasurementBasis.Z, random);
            if (z.outcome() != 0) {
                continue;
            }
            zThenZ[z.state().measure(MeasurementBasis.Z, random).outcome()]++;
            QubitMeasurement x = z.state().measure(MeasurementBasis.X, random);
            if (x.outcome() != 0) {
                continue;
            }
            zThenXThenZ[x.state().measure(MeasurementBasis.Z, random).outcome()]++;
        }
        assertEquals(0, zThenZ[1], "z then z repeats spin-up");
        ChiSquared.assertFits(zThenXThenZ, new double[] {0.5, 0.5}, "z then x then z");
    }

    @Test
    void rejectsOutcomesOtherThanZeroAndOne() {
        assertThrows(IllegalArgumentException.class, () -> new QubitMeasurement(2, BlochVector.MIXED));
    }

    private static void assertOutcomes(BlochVector state, MeasurementBasis basis, double p1, RandomGenerator random, String what) {
        long[] counts = new long[2];
        for (int i = 0; i < SAMPLES; i++) {
            QubitMeasurement measurement = state.measure(basis, random);
            counts[measurement.outcome()]++;
        }
        if (p1 == 0 || p1 == 1) {
            assertEquals(Math.round(p1 * SAMPLES), counts[1], what + ": the outcome is certain");
        } else {
            ChiSquared.assertFits(counts, new double[] {1 - p1, p1}, what);
        }
    }
}
