package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import qmech.physics.math.Complex;

class StateVectorTest {

    private static final double EPS = 1e-12;
    private static final double INV_SQRT2 = Math.sqrt(0.5);

    @Test
    void zeroStateHasAllQubitsInZero() {
        StateVector state = StateVector.zero(3);
        assertEquals(3, state.qubitCount());
        assertEquals(8, state.dimension());
        assertEquals(Complex.ONE, state.amplitude(0));
        for (int i = 1; i < 8; i++) {
            assertEquals(0, state.probability(i));
        }
    }

    @Test
    void basisStateHasASingleAmplitude() {
        StateVector state = StateVector.basis(3, 5);
        assertEquals(1, state.probability(5));
        assertEquals(1, state.normSquared(), EPS);
    }

    @Test
    void factoryNormalizesAmplitudes() {
        StateVector state = StateVector.of(Complex.real(3), new Complex(0, 4));
        assertApprox(new Complex(0.6, 0), state.amplitude(0));
        assertApprox(new Complex(0, 0.8), state.amplitude(1));
        assertEquals(1, state.normSquared(), EPS);
    }

    @Test
    void probabilitiesSumToOne() {
        StateVector state = randomState(4, new SplittableRandom(1));
        double sum = 0;
        for (double p : state.probabilities()) {
            sum += p;
        }
        assertEquals(1, sum, EPS);
    }

    @Test
    void innerProductIsConjugateLinearInTheFirstArgument() {
        StateVector plusI = StateVector.of(Complex.ONE, Complex.I);
        assertApprox(Complex.real(INV_SQRT2), plusI.innerProduct(StateVector.basis(1, 0)));
        assertApprox(new Complex(0, -INV_SQRT2), plusI.innerProduct(StateVector.basis(1, 1)));
        assertApprox(new Complex(0, INV_SQRT2), StateVector.basis(1, 1).innerProduct(plusI));
        assertApprox(Complex.ONE, plusI.innerProduct(plusI));
    }

    @Test
    void qubitKIsBitKOfTheBasisIndex() {
        assertEquals(1, StateVector.zero(3).apply(Gates.X, 0).probability(0b001));
        assertEquals(1, StateVector.zero(3).apply(Gates.X, 2).probability(0b100));
    }

    @Test
    void singleQubitGatesMatchTheDenseOperator() {
        RandomGenerator random = new SplittableRandom(2);
        List<Gate> gates = List.of(Gates.H, Gates.Y, Gates.T, Gates.rx(0.9), Gates.ry(2.1), Gates.rz(-0.4));
        for (Gate gate : gates) {
            for (int target = 0; target < 3; target++) {
                StateVector state = randomState(3, random);
                StateVector expected = DenseReference.applyControlled(state, gate, new int[0], target);
                assertState(expected, state.copy().apply(gate, target), gate + " on " + target);
            }
        }
    }

    @Test
    void controlledGatesMatchTheDenseOperator() {
        RandomGenerator random = new SplittableRandom(3);
        int[][] wirings = {{0, 1}, {1, 0}, {2, 0}, {0, 2}, {1, 3}};
        for (int[] wiring : wirings) {
            StateVector state = randomState(4, random);
            Gate gate = Gates.ry(1.3);
            StateVector expected = DenseReference.applyControlled(state, gate, new int[] {wiring[0]}, wiring[1]);
            assertState(expected, state.copy().applyControlled(gate, wiring[0], wiring[1]), "C-" + gate + " " + wiring[0] + "→" + wiring[1]);
        }
        StateVector state = randomState(4, random);
        StateVector expected = DenseReference.applyControlled(state, Gates.H, new int[] {3, 0}, 2);
        assertState(expected, state.copy().applyControlled(Gates.H, new int[] {3, 0}, 2), "CC-H");
    }

    @Test
    void printsNonZeroAmplitudesAsKetsWithTheHighestQubitFirst() {
        String text = StateVector.basis(3, 0b110).toString();
        assertEquals("(1.0 + 0.0i)|110⟩", text);
    }

    @Test
    void bellStateFromHadamardAndCnot() {
        StateVector bell = StateVector.zero(2).apply(Gates.H, 0).cnot(0, 1);
        assertState(StateVector.of(Complex.ONE, Complex.ZERO, Complex.ZERO, Complex.ONE), bell, "Bell state");
    }

    @Test
    void cnotFlipsTheTargetWhenTheControlIsOne() {
        // Control qubit 1, target qubit 0. Index = 2·q1 + q0.
        int[] expected = {0b00, 0b01, 0b11, 0b10};
        for (int input = 0; input < 4; input++) {
            assertEquals(1, StateVector.basis(2, input).cnot(1, 0).probability(expected[input]), EPS, "CNOT on " + input);
        }
    }

    @Test
    void toffoliFlipsTheTargetOnlyWhenBothControlsAreOne() {
        for (int input = 0; input < 8; input++) {
            int expected = (input & 0b011) == 0b011 ? input ^ 0b100 : input;
            assertEquals(1, StateVector.basis(3, input).toffoli(0, 1, 2).probability(expected), EPS, "Toffoli on " + input);
        }
    }

    @Test
    void czFlipsTheSignOfOneOneOnlyAndIsSymmetric() {
        StateVector plusPlus = StateVector.zero(2).apply(Gates.H, 0).apply(Gates.H, 1);
        StateVector expected = StateVector.of(Complex.ONE, Complex.ONE, Complex.ONE, Complex.real(-1));
        assertState(expected, plusPlus.copy().cz(0, 1), "CZ(0, 1)");
        assertState(expected, plusPlus.copy().cz(1, 0), "CZ(1, 0)");
    }

    @Test
    void swapExchangesQubitsAndEqualsThreeCnots() {
        assertEquals(1, StateVector.basis(3, 0b001).swap(0, 2).probability(0b100), EPS);
        StateVector state = randomState(3, new SplittableRandom(4));
        StateVector threeCnots = state.copy().cnot(0, 2).cnot(2, 0).cnot(0, 2);
        assertState(threeCnots, state.copy().swap(0, 2), "SWAP");
        assertState(threeCnots, state.copy().swap(2, 0), "SWAP reversed");
    }

    @Test
    void gateThenAdjointRestoresTheState() {
        StateVector state = randomState(3, new SplittableRandom(5));
        StateVector roundTrip = state.copy().apply(Gates.T, 1).applyControlled(Gates.rx(0.7), 2, 0)
                .applyControlled(Gates.rx(0.7).adjoint(), 2, 0).apply(Gates.T.adjoint(), 1);
        assertState(state, roundTrip, "U then U†");
    }

    @Test
    void longRandomCircuitConservesTheNorm() {
        RandomGenerator random = new SplittableRandom(6);
        StateVector state = randomState(6, random);
        for (int step = 0; step < 500; step++) {
            int a = random.nextInt(6);
            int b = (a + 1 + random.nextInt(5)) % 6;
            int c = random.nextInt(6);
            switch (random.nextInt(6)) {
                case 0 -> state.apply(Gates.H, a);
                case 1 -> state.apply(Gates.rx(random.nextDouble(0, 2 * Math.PI)), a);
                case 2 -> state.applyControlled(Gates.rz(random.nextDouble(0, 2 * Math.PI)), b, a);
                case 3 -> state.cz(a, b);
                case 4 -> state.swap(a, b);
                default -> {
                    if (c != a && c != b) {
                        state.toffoli(a, b, c);
                    } else {
                        state.cnot(a, b);
                    }
                }
            }
        }
        assertEquals(1, state.normSquared(), EPS);
    }

    @Test
    void rejectsInvalidQubits() {
        StateVector state = StateVector.zero(3);
        assertThrows(IndexOutOfBoundsException.class, () -> state.apply(Gates.X, 3));
        assertThrows(IndexOutOfBoundsException.class, () -> state.apply(Gates.X, -1));
        assertThrows(IllegalArgumentException.class, () -> state.cnot(1, 1));
        assertThrows(IllegalArgumentException.class, () -> state.swap(2, 2));
        assertThrows(IllegalArgumentException.class, () -> state.toffoli(0, 0, 2));
        assertThrows(IllegalArgumentException.class, () -> state.innerProduct(StateVector.zero(2)));
    }

    @Test
    void rejectsInvalidStates() {
        assertThrows(IllegalArgumentException.class, () -> StateVector.zero(0));
        assertThrows(IllegalArgumentException.class, () -> StateVector.zero(StateVector.MAX_QUBITS + 1));
        assertThrows(IndexOutOfBoundsException.class, () -> StateVector.basis(2, 4));
        assertThrows(IllegalArgumentException.class, () -> StateVector.of(Complex.ONE, Complex.ONE, Complex.ONE));
        assertThrows(IllegalArgumentException.class, () -> StateVector.of(Complex.ZERO, Complex.ZERO));
    }

    @Test
    void hadamardLayerOn16QubitsRunsWithinBudget() {
        // Best of N after a warm-up, so JIT compilation and a noisy machine don't make the test flaky.
        StateVector state = StateVector.zero(16);
        long best = Long.MAX_VALUE;
        for (int run = 0; run < 60; run++) {
            long start = System.nanoTime();
            for (int qubit = 0; qubit < 16; qubit++) {
                state.apply(Gates.H, qubit);
            }
            best = Math.min(best, System.nanoTime() - start);
        }
        double bestMillis = best / 1e6;
        assertTrue(bestMillis < 5, () -> "A 16-qubit Hadamard layer took " + bestMillis + " ms");
        assertEquals(1, state.normSquared(), 1e-9);
    }

    static StateVector randomState(int qubits, RandomGenerator random) {
        Complex[] amplitudes = new Complex[1 << qubits];
        for (int i = 0; i < amplitudes.length; i++) {
            amplitudes[i] = new Complex(random.nextGaussian(), random.nextGaussian());
        }
        return StateVector.of(amplitudes);
    }

    static void assertState(StateVector expected, StateVector actual, String what) {
        assertTrue(expected.approxEquals(actual, EPS), () -> what + ": expected " + expected + " but was " + actual);
    }

    private static void assertApprox(Complex expected, Complex actual) {
        assertTrue(expected.approxEquals(actual, EPS), () -> "expected " + expected + " but was " + actual);
    }
}
