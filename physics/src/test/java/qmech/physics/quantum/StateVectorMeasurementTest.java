package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import qmech.physics.ChiSquared;
import qmech.physics.math.Complex;

class StateVectorMeasurementTest {

    private static final double EPS = 1e-12;
    private static final int SAMPLES = 20_000;

    @Test
    void zMeasurementFollowsTheBornRule() {
        double theta = 1.2;
        StateVector state = StateVector.zero(1).apply(Gates.ry(theta), 0);
        double p1 = Math.pow(Math.sin(theta / 2), 2);
        assertEquals(p1, state.probabilityOfOne(0), EPS);
        assertOutcomes(state, 0, MeasurementBasis.Z, p1, new SplittableRandom(10));
    }

    @Test
    void xAndYMeasurementsFollowTheBornRule() {
        // Bloch vector (sinθ·cosφ, sinθ·sinφ, cosθ). P(outcome 0) = (1 + component) / 2.
        double theta = 1.0;
        double phi = 0.8;
        StateVector state = StateVector.zero(1).apply(Gates.ry(theta), 0).apply(Gates.rz(phi), 0);
        double x = Math.sin(theta) * Math.cos(phi);
        double y = Math.sin(theta) * Math.sin(phi);
        assertOutcomes(state, 0, MeasurementBasis.X, (1 - x) / 2, new SplittableRandom(11));
        assertOutcomes(state, 0, MeasurementBasis.Y, (1 - y) / 2, new SplittableRandom(12));
    }

    @Test
    void measurementCollapsesToTheEigenstateOfTheOutcome() {
        RandomGenerator random = new SplittableRandom(13);
        StateVector plus = StateVector.of(Complex.ONE, Complex.ONE);
        StateVector minus = StateVector.of(Complex.ONE, Complex.real(-1));
        StateVector plusI = StateVector.of(Complex.ONE, Complex.I);
        StateVector minusI = StateVector.of(Complex.ONE, new Complex(0, -1));
        for (int trial = 0; trial < 50; trial++) {
            StateVector state = StateVector.zero(1).apply(Gates.ry(0.7), 0);
            int xOutcome = state.measure(0, MeasurementBasis.X, random);
            assertEquals(1, fidelity(xOutcome == 0 ? plus : minus, state), EPS);
            int yOutcome = state.measure(0, MeasurementBasis.Y, random);
            assertEquals(1, fidelity(yOutcome == 0 ? plusI : minusI, state), EPS);
            int zOutcome = state.measure(0, MeasurementBasis.Z, random);
            assertEquals(1, state.probability(zOutcome), EPS);
        }
    }

    @Test
    void repeatingAMeasurementRepeatsTheOutcome() {
        RandomGenerator random = new SplittableRandom(14);
        for (MeasurementBasis basis : MeasurementBasis.values()) {
            for (int trial = 0; trial < 50; trial++) {
                StateVector state = StateVector.zero(1).apply(Gates.rx(2.0), 0).apply(Gates.T, 0);
                int first = state.measure(0, basis, random);
                for (int repeat = 0; repeat < 5; repeat++) {
                    assertEquals(first, state.measure(0, basis, random), basis + " measurement changed on repeat");
                }
            }
        }
    }

    @Test
    void measuringXAfterZRandomizesZAgain() {
        RandomGenerator random = new SplittableRandom(15);
        long[] counts = new long[2];
        for (int trial = 0; trial < SAMPLES; trial++) {
            StateVector state = StateVector.zero(1);
            assertEquals(0, state.measure(0, MeasurementBasis.Z, random));
            state.measure(0, MeasurementBasis.X, random);
            counts[state.measure(0, MeasurementBasis.Z, random)]++;
        }
        ChiSquared.assertFits(counts, new double[] {0.5, 0.5}, "z after x");
    }

    @Test
    void entangledQubitsGiveCorrelatedOutcomes() {
        RandomGenerator random = new SplittableRandom(16);
        long[] counts = new long[2];
        for (int trial = 0; trial < SAMPLES; trial++) {
            StateVector bell = StateVector.zero(2).apply(Gates.H, 0).cnot(0, 1);
            int first = bell.measure(0, MeasurementBasis.Z, random);
            assertEquals(first, bell.measure(1, MeasurementBasis.Z, random));
            counts[first]++;
        }
        ChiSquared.assertFits(counts, new double[] {0.5, 0.5}, "Bell pair, qubit 0");
    }

    @Test
    void measuringOneQubitLeavesAnUnentangledNeighbourAlone() {
        RandomGenerator random = new SplittableRandom(17);
        StateVector state = StateVector.zero(2).apply(Gates.H, 0).apply(Gates.ry(0.9), 1);
        BlochVector before = state.blochVector(1);
        state.measure(0, MeasurementBasis.Z, random);
        BlochVector after = state.blochVector(1);
        assertEquals(before.x(), after.x(), EPS);
        assertEquals(before.z(), after.z(), EPS);
    }

    @Test
    void fullRegisterMeasurementFollowsTheBornRule() {
        StateVector prepared = StateVector.zero(3).apply(Gates.ry(0.6), 0).apply(Gates.ry(1.9), 1).apply(Gates.ry(2.4), 2)
                .cnot(0, 2).apply(Gates.T, 1);
        double[] expected = prepared.probabilities();
        RandomGenerator random = new SplittableRandom(18);
        long[] counts = new long[8];
        for (int trial = 0; trial < 2 * SAMPLES; trial++) {
            StateVector state = prepared.copy();
            int outcome = state.measureAll(random);
            assertEquals(1, state.probability(outcome), EPS);
            counts[outcome]++;
        }
        ChiSquared.assertFits(counts, expected, "3-qubit register");
    }

    @Test
    void fullRegisterMeasurementNeverPicksAnImpossibleOutcome() {
        RandomGenerator random = new SplittableRandom(19);
        long[] counts = new long[8];
        for (int trial = 0; trial < SAMPLES; trial++) {
            StateVector ghz = StateVector.zero(3).apply(Gates.H, 0).cnot(0, 1).cnot(1, 2);
            counts[ghz.measureAll(random)]++;
        }
        ChiSquared.assertFits(counts, new double[] {0.5, 0, 0, 0, 0, 0, 0, 0.5}, "GHZ state");
    }

    @Test
    void theSameSeedGivesTheSameOutcomes() {
        assertArrayEquals(outcomeSequence(new SplittableRandom(42)), outcomeSequence(new SplittableRandom(42)));
    }

    @Test
    void rejectsInvalidQubits() {
        StateVector state = StateVector.zero(2);
        RandomGenerator random = new SplittableRandom(20);
        assertThrows(IndexOutOfBoundsException.class, () -> state.measure(2, MeasurementBasis.Z, random));
        assertThrows(IndexOutOfBoundsException.class, () -> state.probabilityOfOne(-1));
    }

    private static int[] outcomeSequence(RandomGenerator random) {
        int[] outcomes = new int[200];
        for (int i = 0; i < outcomes.length; i++) {
            StateVector state = StateVector.zero(2).apply(Gates.H, 0).apply(Gates.rx(1.1), 1);
            outcomes[i] = i % 2 == 0 ? state.measure(i % 4 / 2, MeasurementBasis.X, random) : state.measureAll(random);
        }
        return outcomes;
    }

    private static void assertOutcomes(StateVector state, int qubit, MeasurementBasis basis, double p1, RandomGenerator random) {
        long[] counts = new long[2];
        for (int trial = 0; trial < SAMPLES; trial++) {
            counts[state.copy().measure(qubit, basis, random)]++;
        }
        ChiSquared.assertFits(counts, new double[] {1 - p1, p1}, basis + " measurement");
    }

    private static double fidelity(StateVector a, StateVector b) {
        return a.innerProduct(b).abs2();
    }
}
