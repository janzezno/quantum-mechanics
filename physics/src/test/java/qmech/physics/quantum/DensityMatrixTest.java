package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;
import java.util.function.UnaryOperator;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import qmech.physics.ChiSquared;
import qmech.physics.math.Complex;
import qmech.physics.math.ComplexMatrix;

class DensityMatrixTest {

    private static final double EPS = 1e-12;
    private static final int SAMPLES = 20_000;
    private static final List<Decoherence> CHANNELS = List.of(
            new Decoherence(30, 45, 0.3),
            new Decoherence(10, 20, 1),
            new Decoherence(Double.POSITIVE_INFINITY, 8, 0),
            new Decoherence(5, 1, -0.6));

    @Test
    void restoringAPairPreservesEveryEntryIncludingComplexCoherences() {
        SplittableRandom random = new SplittableRandom(209);
        for (int i = 0; i < 100; i++) {
            DensityMatrix pair = DensityMatrix.of(StateVectorTest.randomState(2, random));
            for (Decoherence channel : CHANNELS) {
                ComplexMatrix saved = pair.toMatrix();
                DensityMatrix restored = DensityMatrix.fromPairMatrix(saved);
                assertEquals(saved, restored.toMatrix());
                restored.apply(Gates.X, 0);
                assertEquals(saved, pair.toMatrix());
                pair.decohere(i % 2, channel, 0.5);
            }
        }
        for (BellState bell : BellState.values()) {
            ComplexMatrix saved = bell.werner(1).toMatrix();
            assertEquals(saved, DensityMatrix.fromPairMatrix(saved).toMatrix());
        }
    }

    @Test
    void restoringAPairRejectsInvalidMatrices() {
        assertThrows(IllegalArgumentException.class, () -> DensityMatrix.fromPairMatrix(ComplexMatrix.identity(2)));
        assertThrows(IllegalArgumentException.class, () -> DensityMatrix.fromPairMatrix(ComplexMatrix.identity(4)));
        assertThrows(IllegalArgumentException.class, () -> DensityMatrix.fromPairMatrix(pairMatrix(Complex.I, Complex.I)));
        for (double invalid : new double[]{Double.POSITIVE_INFINITY, Double.NaN, 0.26}) {
            Complex entry = new Complex(0, invalid);
            assertThrows(IllegalArgumentException.class, () -> DensityMatrix.fromPairMatrix(pairMatrix(entry, entry.conjugate())));
        }
    }

    private static ComplexMatrix pairMatrix(Complex upper, Complex lower) {
        Complex d = Complex.real(0.25);
        Complex z = Complex.ZERO;
        return ComplexMatrix.of(4, 4,
                d, z, z, upper,
                z, d, z, z,
                z, z, d, z,
                lower, z, z, d);
    }

    @Test
    void keepingOneQubitMatchesTheSingleQubitReduction() {
        StateVector pure = StateVectorTest.randomState(6, new SplittableRandom(312));
        DensityMatrix rho = DensityMatrix.of(pure);
        for (int q = 0; q < pure.qubitCount(); q++) {
            assertTrue(rho.reducedState(q).toMatrix().approxEquals(pure.reducedDensityMatrix(q), EPS));
        }
    }

    @Test
    void aTensorProductNumbersTheLowRegisterFirst() {
        BlochVector a = new BlochVector(0, 1, 0);
        BlochVector b = new BlochVector(0.3, -0.5, 0.6);
        BlochVector c = new BlochVector(-0.2, 0.7, 0.1);
        DensityMatrix joined = DensityMatrix.tensor(DensityMatrix.product(a), DensityMatrix.product(b, c));
        assertTrue(joined.approxEquals(DensityMatrix.product(a, b, c), EPS));

        DensityMatrix low = DensityMatrix.of(StateVectorTest.randomState(2, new SplittableRandom(71)));
        DensityMatrix high = DensityMatrix.of(StateVectorTest.randomState(3, new SplittableRandom(72)));
        DensityMatrix entangled = DensityMatrix.tensor(low, high);
        assertTrue(entangled.reducedState(0, 1).approxEquals(low, EPS));
        assertTrue(entangled.reducedState(2, 3, 4).approxEquals(high, EPS));
        assertEquals(1, entangled.purity(), EPS);
        assertThrows(IllegalArgumentException.class, () -> DensityMatrix.tensor(entangled, low));
    }

    @Test
    void aPartialTraceKeepsTheRequestedOrderAndComplexCoherences() {
        BlochVector a = new BlochVector(0, 1, 0);
        BlochVector b = new BlochVector(0.3, -0.5, 0.6);
        BlochVector c = new BlochVector(0, 0, -1);
        DensityMatrix rho = DensityMatrix.product(a, BlochVector.MIXED, b, c);
        assertTrue(rho.reducedState(2, 3, 0).approxEquals(DensityMatrix.product(b, c, a), EPS));
        assertTrue(rho.reducedState(3, 1, 2, 0).approxEquals(rho.copy().swap(0, 3), EPS));
        rho.reducedState(0, 1, 2, 3).apply(Gates.X, 3);
        assertEquals(1, rho.probabilityOfOne(3), EPS);
    }

    @Test
    void tracingOutTheThirdGhzQubitLeavesClassicalCorrelations() {
        DensityMatrix ghz = DensityMatrix.of(StateVector.zero(3).apply(Gates.H, 0).cnot(0, 1).cnot(0, 2));
        DensityMatrix expected = DensityMatrix.mixture(0.5, DensityMatrix.of(StateVector.zero(2)), DensityMatrix.of(StateVector.basis(2, 3)));
        assertTrue(ghz.reducedState(0, 2).approxEquals(expected, EPS));
        ghz.apply(Gates.H, 1).apply(Gates.S, 1);
        assertTrue(ghz.reducedState(0, 2).approxEquals(expected, EPS));
    }

    @Test
    void aReductionNeedsDistinctQubitsFromTheRegister() {
        DensityMatrix rho = DensityMatrix.of(StateVector.zero(3));
        assertThrows(IllegalArgumentException.class, rho::reducedState);
        assertThrows(IllegalArgumentException.class, () -> rho.reducedState(0, 1, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> rho.reducedState(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> rho.reducedState(1, 3));
    }

    @Test
    void aPureStateGivesItsOuterProduct() {
        StateVector psi = StateVectorTest.randomState(3, new SplittableRandom(1));
        DensityMatrix rho = DensityMatrix.of(psi);
        for (int r = 0; r < rho.dimension(); r++) {
            for (int c = 0; c < rho.dimension(); c++) {
                assertTrue(psi.amplitude(r).multiply(psi.amplitude(c).conjugate()).approxEquals(rho.get(r, c), EPS), "ρ" + r + c);
            }
        }
        assertEquals(1, rho.trace(), EPS);
        assertEquals(1, rho.purity(), EPS);
        assertEquals(1, rho.fidelity(psi), EPS);
        assertEquals(3, rho.qubitCount());
    }

    @Test
    void gatesMatchTheStateVector() {
        List<UnaryOperator<StateVector>> onVector = List.of(
                v -> v.apply(Gates.H, 0), v -> v.apply(Gates.T, 2), v -> v.apply(Gates.ry(1.3), 1), v -> v.apply(Gates.Y, 1),
                v -> v.applyControlled(Gates.rx(0.7), 2, 0), v -> v.applyControlled(Gates.H, new int[] {2, 0}, 1),
                v -> v.cnot(1, 2), v -> v.cz(0, 2), v -> v.toffoli(2, 1, 0), v -> v.swap(0, 2));
        List<UnaryOperator<DensityMatrix>> onMatrix = List.of(
                m -> m.apply(Gates.H, 0), m -> m.apply(Gates.T, 2), m -> m.apply(Gates.ry(1.3), 1), m -> m.apply(Gates.Y, 1),
                m -> m.applyControlled(Gates.rx(0.7), 2, 0), m -> m.applyControlled(Gates.H, new int[] {2, 0}, 1),
                m -> m.cnot(1, 2), m -> m.cz(0, 2), m -> m.toffoli(2, 1, 0), m -> m.swap(0, 2));
        RandomGenerator random = new SplittableRandom(2);
        for (int i = 0; i < onVector.size(); i++) {
            StateVector psi = StateVectorTest.randomState(3, random);
            DensityMatrix expected = DensityMatrix.of(onVector.get(i).apply(psi.copy()));
            assertMatrix(expected, onMatrix.get(i).apply(DensityMatrix.of(psi)), "gate " + i);
        }
    }

    @Test
    void aProductOfBlochVectorsHasThemAsItsReducedStates() {
        BlochVector[] qubits = {new BlochVector(0.3, -0.2, 0.5), new BlochVector(0, 0, 1), BlochVector.MIXED};
        DensityMatrix rho = DensityMatrix.product(qubits);
        double purity = 1;
        for (int k = 0; k < qubits.length; k++) {
            assertBloch(qubits[k], rho.blochVector(k), "qubit " + k);
            purity *= (1 + qubits[k].length() * qubits[k].length()) / 2;
        }
        assertEquals(1, rho.trace(), EPS);
        assertEquals(purity, rho.purity(), EPS, "Tr ρ² of a product is the product of (1 + |r|²)/2");
    }

    @Test
    void aChannelOnOneQubitMatchesTheBlochEquations() {
        RandomGenerator random = new SplittableRandom(3);
        for (Decoherence channel : CHANNELS) {
            for (double seconds : new double[] {0, 0.5, 7, 40}) {
                BlochVector[] qubits = {randomBloch(random), randomBloch(random), randomBloch(random)};
                DensityMatrix rho = DensityMatrix.product(qubits).decohere(1, channel, seconds);
                BlochVector[] expected = {qubits[0], channel.evolve(qubits[1], seconds), qubits[2]};
                assertMatrix(DensityMatrix.product(expected), rho, channel + " for " + seconds + " s");
            }
        }
    }

    @Test
    void noTimeAndNoDecayLeaveTheStateUnchangedBitForBit() {
        DensityMatrix rho = DensityMatrix.of(StateVectorTest.randomState(2, new SplittableRandom(4)));
        DensityMatrix untouched = rho.copy();
        rho.decohere(0, CHANNELS.get(0), 0).decohere(1, Decoherence.NONE, 1e6);
        for (int r = 0; r < rho.dimension(); r++) {
            for (int c = 0; c < rho.dimension(); c++) {
                assertEquals(untouched.get(r, c), rho.get(r, c), "ρ" + r + c);
            }
        }
    }

    @Test
    void aMixtureWeighsItsStates() {
        DensityMatrix ground = DensityMatrix.of(StateVector.zero(1));
        DensityMatrix excited = DensityMatrix.of(StateVector.basis(1, 1));
        assertBloch(new BlochVector(0, 0, 0.4), DensityMatrix.mixture(0.7, ground, excited).blochVector(0), "0.7·|0⟩⟨0| + 0.3·|1⟩⟨1|");
        assertThrows(IllegalArgumentException.class, () -> DensityMatrix.mixture(1.1, ground, excited));
        assertThrows(IllegalArgumentException.class, () -> DensityMatrix.mixture(0.5, ground, DensityMatrix.of(StateVector.zero(2))));
    }

    @Test
    void decayingOneHalfOfAPairLeavesTheOtherHalfAlone() {
        RandomGenerator random = new SplittableRandom(5);
        for (int trial = 0; trial < 20; trial++) {
            StateVector psi = StateVectorTest.randomState(2, random);
            DensityMatrix rho = DensityMatrix.of(psi).decohere(1, CHANNELS.get(trial % CHANNELS.size()), random.nextDouble() * 30);
            assertBloch(psi.blochVector(0), rho.blochVector(0), "qubit 0 after its partner decayed");
        }
    }

    @Test
    void aDephasedBellPairIsAClassicalMixture() {
        DensityMatrix rho = DensityMatrix.of(BellState.PHI_PLUS.vector()).decohere(1, new Decoherence(Double.POSITIVE_INFINITY, 1, 0), 1000);
        // (|00⟩⟨00| + |11⟩⟨11|)/2: the coherence e^(−1000) is gone, the correlations stay.
        DensityMatrix mixture = DensityMatrix.mixture(0.5, DensityMatrix.of(StateVector.basis(2, 0b00)), DensityMatrix.of(StateVector.basis(2, 0b11)));
        assertMatrix(mixture, rho, "dephased Φ+");
    }

    @Test
    void aRelaxedBellHalfFallsToTheGroundStateAndTheOtherStaysMixed() {
        DensityMatrix rho = DensityMatrix.of(BellState.PSI_MINUS.vector()).decohere(0, new Decoherence(1, 2, 1), 1000);
        assertMatrix(DensityMatrix.product(new BlochVector(0, 0, 1), BlochVector.MIXED), rho, "relaxed singlet");
    }

    @Test
    void decayComposesOverTime() {
        RandomGenerator random = new SplittableRandom(6);
        for (Decoherence channel : CHANNELS) {
            DensityMatrix rho = DensityMatrix.of(StateVectorTest.randomState(2, random));
            DensityMatrix twoSteps = rho.copy().decohere(0, channel, 3).decohere(0, channel, 4.5);
            assertMatrix(rho.decohere(0, channel, 7.5), twoSteps, channel.toString());
        }
    }

    @Test
    void decayKeepsTheStatePhysical() {
        RandomGenerator random = new SplittableRandom(7);
        for (int trial = 0; trial < 20; trial++) {
            DensityMatrix rho = DensityMatrix.of(StateVectorTest.randomState(3, random));
            for (int qubit = 0; qubit < 3; qubit++) {
                rho.decohere(qubit, CHANNELS.get(random.nextInt(CHANNELS.size())), random.nextDouble() * 20);
            }
            assertEquals(1, rho.trace(), EPS, "trace");
            assertTrue(rho.toMatrix().isHermitian(EPS), "Hermitian");
            for (int probe = 0; probe < 50; probe++) {
                assertTrue(rho.fidelity(StateVectorTest.randomState(3, random)) > -EPS, "⟨v|ρ|v⟩ ≥ 0");
            }
            assertTrue(rho.purity() <= 1 + EPS, "Tr ρ² ≤ 1");
        }
    }

    @Test
    void measurementFollowsTheBornRuleForAMixedQubit() {
        BlochVector qubit = new BlochVector(0.5, -0.1, 0.4);
        // P(1) = (1 − component) / 2 along the measured axis.
        assertOutcomes(DensityMatrix.product(BlochVector.MIXED, qubit), 1, MeasurementBasis.Z, 0.3, new SplittableRandom(8));
        assertOutcomes(DensityMatrix.product(qubit, BlochVector.MIXED), 0, MeasurementBasis.X, 0.25, new SplittableRandom(9));
        assertOutcomes(DensityMatrix.product(qubit), 0, MeasurementBasis.Y, 0.55, new SplittableRandom(10));
        assertEquals(0.3, DensityMatrix.product(BlochVector.MIXED, qubit).probabilityOfOne(1), EPS);
    }

    @Test
    void measuringOneHalfCollapsesThePartner() {
        RandomGenerator random = new SplittableRandom(11);
        for (MeasurementBasis basis : MeasurementBasis.values()) {
            for (int trial = 0; trial < 20; trial++) {
                DensityMatrix singlet = DensityMatrix.of(BellState.PSI_MINUS.vector());
                int outcome = singlet.measure(0, basis, random);
                assertBloch(basis.eigenstate(outcome), singlet.blochVector(0), "measured half in " + basis);
                assertBloch(basis.eigenstate(1 - outcome), singlet.blochVector(1), "singlet partner in " + basis);
            }
        }
    }

    @Test
    void measuringADephasedPairStillCorrelatesInZButNotInX() {
        RandomGenerator random = new SplittableRandom(12);
        Decoherence dephasing = new Decoherence(Double.POSITIVE_INFINITY, 1, 0);
        long xAgreements = 0;
        for (int trial = 0; trial < SAMPLES; trial++) {
            DensityMatrix z = DensityMatrix.of(BellState.PHI_PLUS.vector()).decohere(0, dephasing, 1000);
            assertEquals(z.measure(0, MeasurementBasis.Z, random), z.measure(1, MeasurementBasis.Z, random), "Z outcomes of a dephased Φ+");
            DensityMatrix x = DensityMatrix.of(BellState.PHI_PLUS.vector()).decohere(0, dephasing, 1000);
            if (x.measure(0, MeasurementBasis.X, random) == x.measure(1, MeasurementBasis.X, random)) {
                xAgreements++;
            }
        }
        ChiSquared.assertFits(new long[] {xAgreements, SAMPLES - xAgreements}, new double[] {0.5, 0.5}, "X agreements");
    }

    @Test
    void aPureStateGivesTheSameOutcomesAsTheStateVectorForOneSeed() {
        RandomGenerator states = new SplittableRandom(13);
        RandomGenerator forVector = new SplittableRandom(14);
        RandomGenerator forMatrix = new SplittableRandom(14);
        int[] vectorOutcomes = new int[300];
        int[] matrixOutcomes = new int[300];
        for (int i = 0; i < vectorOutcomes.length; i++) {
            StateVector psi = StateVectorTest.randomState(2, states);
            DensityMatrix rho = DensityMatrix.of(psi);
            MeasurementBasis basis = MeasurementBasis.values()[i % 3];
            vectorOutcomes[i] = psi.measure(i % 2, basis, forVector);
            matrixOutcomes[i] = rho.measure(i % 2, basis, forMatrix);
            assertMatrix(DensityMatrix.of(psi), rho, "state after measurement " + i);
        }
        assertArrayEquals(vectorOutcomes, matrixOutcomes);
    }

    @Test
    void rejectsInvalidArguments() {
        DensityMatrix rho = DensityMatrix.of(StateVector.zero(2));
        RandomGenerator random = new SplittableRandom(15);
        assertThrows(IllegalArgumentException.class, () -> DensityMatrix.of(StateVector.zero(DensityMatrix.MAX_QUBITS + 1)));
        assertThrows(IllegalArgumentException.class, () -> DensityMatrix.product());
        assertThrows(IndexOutOfBoundsException.class, () -> rho.apply(Gates.X, 2));
        assertThrows(IndexOutOfBoundsException.class, () -> rho.blochVector(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> rho.measure(2, MeasurementBasis.Z, random));
        assertThrows(IndexOutOfBoundsException.class, () -> rho.decohere(5, CHANNELS.get(0), 1));
        assertThrows(IllegalArgumentException.class, () -> rho.cnot(1, 1));
        assertThrows(IllegalArgumentException.class, () -> rho.swap(0, 0));
        assertThrows(IllegalArgumentException.class, () -> rho.decohere(0, CHANNELS.get(0), -1));
        assertThrows(IllegalArgumentException.class, () -> rho.decohere(0, CHANNELS.get(0), Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> rho.fidelity(StateVector.zero(3)));
    }

    private static void assertOutcomes(DensityMatrix rho, int qubit, MeasurementBasis basis, double p1, RandomGenerator random) {
        long[] counts = new long[2];
        for (int trial = 0; trial < SAMPLES; trial++) {
            counts[rho.copy().measure(qubit, basis, random)]++;
        }
        ChiSquared.assertFits(counts, new double[] {1 - p1, p1}, basis + " measurement");
    }

    private static BlochVector randomBloch(RandomGenerator random) {
        double x = random.nextGaussian();
        double y = random.nextGaussian();
        double z = random.nextGaussian();
        double scale = random.nextDouble() / Math.sqrt(x * x + y * y + z * z);
        return new BlochVector(x * scale, y * scale, z * scale);
    }

    private static void assertMatrix(DensityMatrix expected, DensityMatrix actual, String what) {
        assertTrue(expected.approxEquals(actual, EPS), () -> what + ": expected " + expected.toMatrix() + " but was " + actual.toMatrix());
    }

    private static void assertBloch(BlochVector expected, BlochVector actual, String what) {
        assertEquals(expected.x(), actual.x(), EPS, what + " x");
        assertEquals(expected.y(), actual.y(), EPS, what + " y");
        assertEquals(expected.z(), actual.z(), EPS, what + " z");
    }
}
