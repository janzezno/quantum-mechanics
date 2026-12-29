package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import qmech.physics.ChiSquared;

class TeleportationTest {

    private static final double EPS = 1e-12;
    private static final int SOURCE = 0;
    private static final int NEAR = 1;
    private static final int FAR = 2;
    private static final int SAMPLES = 20_000;
    private static final List<BlochVector> AXES = List.of(
            new BlochVector(1, 0, 0), new BlochVector(-1, 0, 0),
            new BlochVector(0, 1, 0), new BlochVector(0, -1, 0),
            new BlochVector(0, 0, 1), new BlochVector(0, 0, -1));

    @Test
    void everyResultDeliversAnyStateExactly() {
        var random = new SplittableRandom(131);
        for (int i = 0; i < 50; i++) {
            BlochVector pure = StateVectorTest.randomState(1, random).blochVector(0);
            BlochVector mixed = new BlochVector(0.4 * pure.x(), 0.4 * pure.y(), 0.4 * pure.z());
            for (BlochVector sent : List.of(pure, mixed)) {
                for (BellState result : BellState.values()) {
                    DensityMatrix register = register(sent, BellState.PHI_PLUS.werner(1));
                    measureAs(result, register);
                    register.apply(Teleportation.correction(result), FAR);
                    assertVector(sent, register.blochVector(FAR), result.name());
                }
            }
        }
    }

    @Test
    void theSourceAndTheNearHalfKeepOnlyTheClassicalBits() {
        for (BlochVector sent : AXES) {
            for (BellState result : BellState.values()) {
                DensityMatrix register = register(sent, BellState.PHI_PLUS.werner(1));
                measureAs(result, register);
                DensityMatrix spent = register.reducedState(SOURCE, NEAR);
                assertEquals(1, spent.probability(result.basisIndex()), EPS, sent + " " + result);
            }
        }
    }

    @Test
    void theResultsAreUniformWhateverIsSent() {
        var random = new SplittableRandom(132);
        for (BlochVector sent : List.of(AXES.get(0), AXES.get(4), new BlochVector(0.48, -0.6, 0.64))) {
            long[] counts = new long[4];
            for (int i = 0; i < SAMPLES; i++) {
                DensityMatrix register = register(sent, BellState.PHI_PLUS.werner(1));
                counts[Teleportation.measure(register, SOURCE, NEAR, random).basisIndex()]++;
            }
            double[] expected = new double[4];
            Arrays.fill(expected, 0.25);
            ChiSquared.assertFits(counts, expected, "Bell results for " + sent);
        }
    }

    @Test
    void withoutTheBitsTheFarHalfIsUnchanged() {
        DensityMatrix pair = decayedPair();
        BlochVector before = pair.blochVector(1);
        for (BlochVector sent : AXES) {
            assertVector(before, averageReceived(sent, pair, false), "far half when sending " + sent);
        }
    }

    @Test
    void aWernerPairShrinksTheStateByItsVisibility() {
        BlochVector sent = new BlochVector(0.48, -0.6, 0.64);
        for (double v : new double[]{0, 1.0 / 3, 0.8}) {
            for (BellState result : BellState.values()) {
                DensityMatrix register = register(sent, BellState.PHI_PLUS.werner(v));
                measureAs(result, register);
                register.apply(Teleportation.correction(result), FAR);
                assertVector(new BlochVector(0.48 * v, -0.6 * v, 0.64 * v), register.blochVector(FAR), "v = " + v + " " + result);
            }
        }
    }

    @Test
    void meanFidelityFollowsTheFidelityOfADecayedPair() {
        DensityMatrix pair = decayedPair();
        double sum = 0;
        // The six axis states average like all pure states: they form a 2-design.
        for (BlochVector sent : AXES) {
            BlochVector received = averageReceived(sent, pair, true);
            sum += (1 + sent.x() * received.x() + sent.y() * received.y() + sent.z() * received.z()) / 2;
        }
        double pairFidelity = pair.fidelity(BellState.PHI_PLUS.vector());
        assertEquals((2 * pairFidelity + 1) / 3, sum / AXES.size(), EPS);
    }

    @Test
    void sendingHalfOfAPairEntanglesQubitsThatNeverMet() {
        // Qubits 0 and 1 are the first pair, 2 and 3 the second; 1 is teleported onto 3.
        for (BellState result : BellState.values()) {
            DensityMatrix register = DensityMatrix.tensor(BellState.PSI_MINUS.werner(0.9), BellState.PHI_PLUS.werner(0.8));
            assertEquals(result, Teleportation.measure(register, 1, 2, drawing(result)));
            register.apply(Teleportation.correction(result), 3);
            assertTrue(register.reducedState(0, 3).approxEquals(BellState.PSI_MINUS.werner(0.72), EPS), result.name());
        }
    }

    @Test
    void theSourceAndTheNearHalfAreDifferentQubits() {
        DensityMatrix register = register(BlochVector.MIXED, BellState.PHI_PLUS.werner(1));
        assertThrows(IllegalArgumentException.class, () -> Teleportation.measure(register, NEAR, NEAR, new SplittableRandom(1)));
    }

    private static DensityMatrix register(BlochVector source, DensityMatrix pair) {
        return DensityMatrix.tensor(DensityMatrix.product(source), pair);
    }

    /** Halves kept in different places, one relaxing toward |0⟩ and one mostly dephasing. */
    private static DensityMatrix decayedPair() {
        return BellState.PHI_PLUS.werner(0.95)
                .decohere(0, new Decoherence(10, 12, 0.8), 3)
                .decohere(1, new Decoherence(40, 9, 0.3), 2);
    }

    private static BlochVector averageReceived(BlochVector sent, DensityMatrix pair, boolean corrected) {
        double x = 0;
        double y = 0;
        double z = 0;
        for (BellState result : BellState.values()) {
            DensityMatrix register = register(sent, pair);
            double probability = register.reducedState(SOURCE, NEAR).fidelity(result.vector());
            measureAs(result, register);
            if (corrected) {
                register.apply(Teleportation.correction(result), FAR);
            }
            BlochVector far = register.blochVector(FAR);
            x += probability * far.x();
            y += probability * far.y();
            z += probability * far.z();
        }
        return new BlochVector(x, y, z);
    }

    private static void measureAs(BellState result, DensityMatrix register) {
        assertEquals(result, Teleportation.measure(register, SOURCE, NEAR, drawing(result)));
    }

    /** Draws that pick this result's bits, source first, wherever both outcomes are possible. */
    private static RandomGenerator drawing(BellState result) {
        return new RandomGenerator() {
            private int bits = result.basisIndex();

            @Override
            public long nextLong() {
                throw new UnsupportedOperationException();
            }

            @Override
            public double nextDouble() {
                double draw = (bits & 1) == 0 ? 0 : Math.nextDown(1.0);
                bits >>= 1;
                return draw;
            }
        };
    }

    private static void assertVector(BlochVector expected, BlochVector actual, String what) {
        assertEquals(expected.x(), actual.x(), EPS, what + " x");
        assertEquals(expected.y(), actual.y(), EPS, what + " y");
        assertEquals(expected.z(), actual.z(), EPS, what + " z");
    }
}
