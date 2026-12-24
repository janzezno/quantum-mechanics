package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import qmech.physics.math.Complex;
import qmech.physics.math.ComplexMatrix;

class BlochVectorTest {

    private static final double EPS = 1e-12;
    private static final List<Gate> SAMPLE_GATES = List.of(Gates.I, Gates.X, Gates.Y, Gates.Z, Gates.H, Gates.S, Gates.T, Gates.S.adjoint(),
            Gates.T.adjoint(), Gates.rx(0.7), Gates.ry(-1.3), Gates.rz(2.1), Gates.phase(0.4),
            new Gate("H·T", Gates.H.matrix().multiply(Gates.T.matrix())), MeasurementBasis.Y.toZ());

    @Test
    void cardinalStatesPointAlongTheAxes() {
        assertBloch(0, 0, 1, StateVector.zero(1));
        assertBloch(0, 0, -1, StateVector.basis(1, 1));
        assertBloch(1, 0, 0, StateVector.of(Complex.ONE, Complex.ONE));
        assertBloch(-1, 0, 0, StateVector.of(Complex.ONE, Complex.real(-1)));
        assertBloch(0, 1, 0, StateVector.of(Complex.ONE, Complex.I));
        assertBloch(0, -1, 0, StateVector.of(Complex.ONE, new Complex(0, -1)));
    }

    @Test
    void rotationsMoveTheVectorOverTheSphere() {
        double theta = 1.1;
        double phi = -2.3;
        StateVector state = StateVector.zero(1).apply(Gates.ry(theta), 0).apply(Gates.rz(phi), 0);
        assertBloch(Math.sin(theta) * Math.cos(phi), Math.sin(theta) * Math.sin(phi), Math.cos(theta), state);
    }

    @Test
    void reducedDensityMatrixOfAPureQubitIsItsOuterProduct() {
        Complex a = new Complex(0.6, 0);
        Complex b = Complex.polar(0.8, 0.5);
        StateVector state = StateVector.of(a, b);
        // |ψ⟩⟨ψ| = [[|a|², a·b̄], [b·ā, |b|²]]
        ComplexMatrix expected = ComplexMatrix.of(2, 2, Complex.real(a.abs2()), a.multiply(b.conjugate()), b.multiply(a.conjugate()),
                Complex.real(b.abs2()));
        assertTrue(expected.approxEquals(state.reducedDensityMatrix(0), EPS));
        assertEquals(1, state.blochVector(0).length(), EPS);
    }

    @Test
    void qubitsOfAProductStateStayPure() {
        StateVector state = StateVector.zero(3).apply(Gates.H, 0).apply(Gates.rx(0.4), 1).apply(Gates.ry(2.0), 2);
        assertBloch(1, 0, 0, state, 0);
        assertBloch(0, -Math.sin(0.4), Math.cos(0.4), state, 1);
        assertBloch(Math.sin(2.0), 0, Math.cos(2.0), state, 2);
    }

    @Test
    void entangledQubitsAreMaximallyMixed() {
        StateVector bell = StateVector.zero(2).apply(Gates.H, 0).cnot(0, 1);
        assertBloch(0, 0, 0, bell, 0);
        assertBloch(0, 0, 0, bell, 1);
        assertTrue(ComplexMatrix.identity(2).scale(Complex.real(0.5)).approxEquals(bell.reducedDensityMatrix(1), EPS));
    }

    @Test
    void zComponentGivesTheMeasurementProbability() {
        StateVector state = StateVectorTest.randomState(3, new SplittableRandom(30));
        for (int qubit = 0; qubit < 3; qubit++) {
            assertEquals((1 - state.blochVector(qubit).z()) / 2, state.probabilityOfOne(qubit), EPS);
        }
    }

    @Test
    void densityMatrixRoundTrip() {
        RandomGenerator random = new SplittableRandom(31);
        for (int trial = 0; trial < 100; trial++) {
            BlochVector vector = randomVectorInBall(random);
            ComplexMatrix rho = vector.toDensityMatrix();
            assertTrue(rho.isHermitian(EPS));
            assertEquals(1, rho.trace().re(), EPS);
            BlochVector back = BlochVector.fromDensityMatrix(rho);
            assertEquals(vector.x(), back.x(), EPS);
            assertEquals(vector.y(), back.y(), EPS);
            assertEquals(vector.z(), back.z(), EPS);
        }
    }

    @Test
    void centreOfTheBallIsTheMaximallyMixedState() {
        ComplexMatrix halfIdentity = ComplexMatrix.identity(2).scale(Complex.real(0.5));
        assertTrue(halfIdentity.approxEquals(new BlochVector(0, 0, 0).toDensityMatrix(), EPS));
    }

    @Test
    void rejectsVectorsOutsideTheBall() {
        assertThrows(IllegalArgumentException.class, () -> new BlochVector(0.8, 0.8, 0));
        assertThrows(IllegalArgumentException.class, () -> new BlochVector(Double.NaN, 0, 0));
    }

    @Test
    void rejectsMatricesThatAreNotDensityMatrices() {
        ComplexMatrix traceTwo = ComplexMatrix.identity(2);
        ComplexMatrix notHermitian = ComplexMatrix.of(2, 2, Complex.real(0.5), Complex.real(0.1), Complex.real(0.2), Complex.real(0.5));
        ComplexMatrix negativeEigenvalue = ComplexMatrix.of(2, 2, Complex.real(1.5), Complex.ZERO, Complex.ZERO, Complex.real(-0.5));
        assertThrows(IllegalArgumentException.class, () -> BlochVector.fromDensityMatrix(traceTwo));
        assertThrows(IllegalArgumentException.class, () -> BlochVector.fromDensityMatrix(notHermitian));
        assertThrows(IllegalArgumentException.class, () -> BlochVector.fromDensityMatrix(negativeEigenvalue));
        assertThrows(IllegalArgumentException.class, () -> BlochVector.fromDensityMatrix(ComplexMatrix.identity(3)));
    }

    @Test
    void eigenstatesAreTheStatesAMeasurementLeaves() {
        RandomGenerator random = new SplittableRandom(32);
        for (MeasurementBasis basis : MeasurementBasis.values()) {
            boolean[] seen = new boolean[2];
            for (int trial = 0; trial < 20; trial++) {
                StateVector state = StateVectorTest.randomState(1, random);
                int outcome = state.measure(0, basis, random);
                seen[outcome] = true;
                assertVector(state.blochVector(0), basis.eigenstate(outcome), basis + " outcome " + outcome);
            }
            assertTrue(seen[0] && seen[1], basis + ": twenty random states should give both outcomes");
        }
        assertThrows(IllegalArgumentException.class, () -> MeasurementBasis.Z.eigenstate(2));
    }

    @Test
    void gatesActOnTheBlochVectorAsOnTheStateVector() {
        RandomGenerator random = new SplittableRandom(33);
        for (Gate gate : SAMPLE_GATES) {
            for (int trial = 0; trial < 50; trial++) {
                StateVector state = StateVectorTest.randomState(1, random);
                BlochVector expected = state.copy().apply(gate, 0).blochVector(0);
                assertVector(expected, state.blochVector(0).apply(gate), gate + " on " + state);
            }
        }
    }

    @Test
    void gatesMoveTheCardinalStatesAsExpected() {
        BlochVector zero = MeasurementBasis.Z.eigenstate(0);
        BlochVector plus = MeasurementBasis.X.eigenstate(0);
        assertVector(plus, zero.apply(Gates.H), "H|0⟩ = |+⟩");
        assertVector(MeasurementBasis.Z.eigenstate(1), zero.apply(Gates.X), "X|0⟩ = |1⟩");
        assertVector(MeasurementBasis.Y.eigenstate(0), plus.apply(Gates.S), "S|+⟩ = |+i⟩");
        assertVector(new BlochVector(Math.sqrt(0.5), Math.sqrt(0.5), 0), plus.apply(Gates.T), "T|+⟩ lies at 45° in the equator");
    }

    @Test
    void gatesKeepTheLengthOfMixedStates() {
        RandomGenerator random = new SplittableRandom(34);
        for (int trial = 0; trial < 200; trial++) {
            BlochVector vector = randomVectorInBall(random);
            Gate gate = SAMPLE_GATES.get(random.nextInt(SAMPLE_GATES.size()));
            BlochVector after = vector.apply(gate);
            assertEquals(vector.length(), after.length(), EPS, gate + " on " + vector);
            assertVector(vector, after.apply(gate.adjoint()), gate + " then its inverse on " + vector);
        }
        assertVector(BlochVector.MIXED, BlochVector.MIXED.apply(Gates.ry(0.9)), "the mixed state has no direction to rotate");
    }

    @Test
    void slightlyNonUnitaryGatesNeitherStretchNorShrinkStates() {
        // Within Gate's unitarity tolerance, yet each pass would scale ρ by 1 + 2·10⁻¹¹ without renormalizing: a pure
        // state would leave the ball within a hundred passes, and a mixed one would drift toward purity.
        Gate stretched = new Gate("H·(1 + 1e-11)", Gates.H.matrix().scale(Complex.real(1 + 1e-11)));
        BlochVector pure = MeasurementBasis.Z.eigenstate(0);
        BlochVector mixed = new BlochVector(0, 0, 0.5);
        for (int pass = 0; pass < 1000; pass++) {
            pure = pure.apply(stretched);
            mixed = mixed.apply(stretched);
        }
        assertVector(MeasurementBasis.Z.eigenstate(0), pure, "an even number of H passes returns |0⟩");
        assertVector(new BlochVector(0, 0, 0.5), mixed, "and keeps a mixed state's length");
    }

    private static void assertVector(BlochVector expected, BlochVector actual, String what) {
        String message = what + ": expected " + expected + " but was " + actual;
        assertEquals(expected.x(), actual.x(), EPS, message);
        assertEquals(expected.y(), actual.y(), EPS, message);
        assertEquals(expected.z(), actual.z(), EPS, message);
    }

    static BlochVector randomVectorInBall(RandomGenerator random) {
        double x;
        double y;
        double z;
        do {
            x = random.nextDouble(-1, 1);
            y = random.nextDouble(-1, 1);
            z = random.nextDouble(-1, 1);
        } while (x * x + y * y + z * z > 1);
        return new BlochVector(x, y, z);
    }

    private static void assertBloch(double x, double y, double z, StateVector state) {
        assertBloch(x, y, z, state, 0);
    }

    private static void assertBloch(double x, double y, double z, StateVector state, int qubit) {
        BlochVector vector = state.blochVector(qubit);
        String message = "qubit " + qubit + " of " + state + " has Bloch vector " + vector;
        assertEquals(x, vector.x(), EPS, message);
        assertEquals(y, vector.y(), EPS, message);
        assertEquals(z, vector.z(), EPS, message);
    }
}
