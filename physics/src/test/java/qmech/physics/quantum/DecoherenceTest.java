package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;
import qmech.physics.math.Complex;
import qmech.physics.math.ComplexMatrix;

class DecoherenceTest {

    private static final double EPS = 1e-12;
    private static final double PLANCK = 6.62607015e-34;
    private static final double BOLTZMANN = 1.380649e-23;
    private static final BlochVector PLUS = new BlochVector(1, 0, 0);
    private static final BlochVector ONE = new BlochVector(0, 0, -1);
    private static final List<BlochVector> SAMPLE_STATES = List.of(PLUS, ONE, new BlochVector(0, 0, 1), new BlochVector(0, -1, 0),
            new BlochVector(0.48, -0.6, 0.64), new BlochVector(-0.3, 0.2, -0.1), BlochVector.MIXED);
    private static final List<Decoherence> SAMPLE_ENVIRONMENTS = List.of(new Decoherence(10, 20, 0), new Decoherence(10, 3, 0),
            new Decoherence(4, 7.5, 1), new Decoherence(2.5, 0.4, 0.73), new Decoherence(30, 12, -0.4),
            new Decoherence(Double.POSITIVE_INFINITY, 5, 0.2));

    @Test
    void noElapsedTimeLeavesTheStateAlone() {
        for (Decoherence environment : SAMPLE_ENVIRONMENTS) {
            for (BlochVector state : SAMPLE_STATES) {
                assertBloch(state, environment.evolve(state, 0));
            }
        }
    }

    @Test
    void coherenceFallsToOneOverEAfterT2() {
        Decoherence environment = new Decoherence(50, 8, 0.3);
        BlochVector after = environment.evolve(new BlochVector(0.6, 0.8, 0), 8);
        assertEquals(0.6 / Math.E, after.x(), EPS);
        assertEquals(0.8 / Math.E, after.y(), EPS);
    }

    @Test
    void anExcitedQubitDecaysWithLifetimeT1() {
        // At zero temperature the population of |1⟩, (1 − z)/2, falls as e^(−t/T₁).
        Decoherence environment = new Decoherence(6, 12, 1);
        for (double t : new double[] {0.5, 6, 13.7}) {
            BlochVector after = environment.evolve(ONE, t);
            assertEquals(Math.exp(-t / 6), (1 - after.z()) / 2, EPS);
        }
    }

    @Test
    void populationRelaxesTowardEquilibriumWithLifetimeT1() {
        Decoherence environment = new Decoherence(6, 4, 0.25);
        BlochVector after = environment.evolve(new BlochVector(0, 0, -0.75), 6);
        assertEquals(0.25 - 1 / Math.E, after.z(), EPS);
    }

    @Test
    void agreesWithTheKrausOperatorsOfAmplitudeDampingAndDephasing() {
        for (Decoherence environment : SAMPLE_ENVIRONMENTS) {
            for (BlochVector state : SAMPLE_STATES) {
                for (double t : new double[] {0.1, 1.7, 9, 40}) {
                    assertBloch(krausReference(environment, state, t), environment.evolve(state, t));
                }
            }
        }
    }

    @Test
    void decayingOnceEqualsDecayingTickByTick() {
        Decoherence environment = new Decoherence(25, 9, 0.1);
        BlochVector state = new BlochVector(0.48, -0.6, 0.64);
        BlochVector stepped = state;
        for (int tick = 0; tick < 1200; tick++) {
            stepped = environment.evolve(stepped, 1.0 / 20);
        }
        assertBloch(environment.evolve(state, 60), stepped, 1e-10);
        assertBloch(environment.evolve(state, 7.25), environment.evolve(environment.evolve(state, 3), 4.25));
    }

    @Test
    void aWarmQubitShrinksTowardTheCentreAndNeverLeavesTheBall() {
        Decoherence warm = new Decoherence(10, 6, 0);
        SplittableRandom random = new SplittableRandom(6);
        for (BlochVector state : SAMPLE_STATES) {
            double previous = state.length();
            for (int step = 0; step < 200; step++) {
                state = warm.evolve(state, random.nextDouble(0.5));
                assertTrue(state.length() <= previous + EPS, "a warm qubit grew from " + previous + " to " + state.length());
                previous = state.length();
            }
        }
        for (Decoherence environment : SAMPLE_ENVIRONMENTS) {
            for (BlochVector state : SAMPLE_STATES) {
                for (double t : new double[] {0.01, 0.3, 2, 11, 500}) {
                    assertTrue(environment.evolve(state, t).length() <= 1 + BlochVector.TOLERANCE);
                }
            }
        }
    }

    @Test
    void aLongWaitLeavesOnlyTheEquilibrium() {
        Decoherence environment = new Decoherence(3, 2, 0.6);
        for (BlochVector state : SAMPLE_STATES) {
            assertBloch(new BlochVector(0, 0, 0.6), environment.evolve(state, 1e4));
        }
    }

    @Test
    void infiniteCoherenceTimesKeepTheStateForever() {
        BlochVector state = new BlochVector(0.48, -0.6, 0.64);
        assertBloch(state, Decoherence.NONE.evolve(state, 1e12));
        BlochVector dephased = new Decoherence(Double.POSITIVE_INFINITY, 5, 0).evolve(state, 5);
        assertEquals(0.64, dephased.z(), EPS);
        assertEquals(0.48 / Math.E, dephased.x(), EPS);
    }

    @Test
    void rejectsUnphysicalEnvironmentsAndTimes() {
        // T₂ > 2T₁ would make the channel not completely positive.
        assertThrows(IllegalArgumentException.class, () -> new Decoherence(4, 8.000001, 0));
        new Decoherence(4, 8, 0);
        assertThrows(IllegalArgumentException.class, () -> new Decoherence(0, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Decoherence(1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Decoherence(-1, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Decoherence(Double.NaN, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Decoherence(1, Double.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> new Decoherence(1, 1, 1.0001));
        assertThrows(IllegalArgumentException.class, () -> new Decoherence(1, 1, Double.NaN));
        Decoherence environment = new Decoherence(1, 1, 0);
        assertThrows(IllegalArgumentException.class, () -> environment.evolve(PLUS, -0.001));
        assertThrows(IllegalArgumentException.class, () -> environment.evolve(PLUS, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> environment.evolve(PLUS, Double.NaN));
    }

    @Test
    void thermalPolarizationObeysDetailedBalance() {
        // In equilibrium the populations follow the Boltzmann factor: p₁ / p₀ = e^(−hf/kT).
        double frequency = 5e9;
        for (double temperature : new double[] {0.01, 0.05, 0.3, 4.2, 77, 300}) {
            double z = Decoherence.thermalPolarization(frequency, temperature);
            double ratio = (1 - z) / (1 + z);
            assertEquals(Math.exp(-PLANCK * frequency / (BOLTZMANN * temperature)), ratio, 1e-9);
        }
    }

    @Test
    void thermalPolarizationLimits() {
        assertEquals(1, Decoherence.thermalPolarization(5e9, 0), 0);
        assertEquals(1, Decoherence.thermalPolarization(5e9, 0.01), 1e-9);
        // At room temperature hf ≪ kT and z ≈ hf/2kT.
        assertEquals(4.0e-4, Decoherence.thermalPolarization(5e9, 300), 0.05e-4);
        assertThrows(IllegalArgumentException.class, () -> Decoherence.thermalPolarization(0, 300));
        assertThrows(IllegalArgumentException.class, () -> Decoherence.thermalPolarization(5e9, -1));
        assertThrows(IllegalArgumentException.class, () -> Decoherence.thermalPolarization(Double.NaN, 300));
    }

    /**
     * An independent route to the same channel: generalized amplitude damping with {@code γ = 1 − e^(−t/T₁)} and
     * ground-state weight {@code p = (1 + z_eq)/2}, then phase damping for whatever T₂ leaves beyond {@code 2T₁},
     * applied to the density matrix as {@code Σ EρE†}.
     */
    private static BlochVector krausReference(Decoherence environment, BlochVector state, double t) {
        double gamma = 1 - Math.exp(-t / environment.t1());
        double p = (1 + environment.equilibriumZ()) / 2;
        double keep = Math.sqrt(1 - gamma);
        double dephase = Math.exp(-t * (1 / environment.t2() - 1 / (2 * environment.t1())));
        List<ComplexMatrix> damping = List.of(
                matrix(Math.sqrt(p), 0, 0, Math.sqrt(p) * keep),
                matrix(0, Math.sqrt(p * gamma), 0, 0),
                matrix(Math.sqrt(1 - p) * keep, 0, 0, Math.sqrt(1 - p)),
                matrix(0, 0, Math.sqrt((1 - p) * gamma), 0));
        List<ComplexMatrix> dephasing = List.of(
                matrix(1, 0, 0, dephase),
                matrix(0, 0, 0, Math.sqrt(1 - dephase * dephase)));
        return BlochVector.fromDensityMatrix(applyKraus(dephasing, applyKraus(damping, state.toDensityMatrix())));
    }

    private static ComplexMatrix applyKraus(List<ComplexMatrix> operators, ComplexMatrix rho) {
        Complex[] sum = {Complex.ZERO, Complex.ZERO, Complex.ZERO, Complex.ZERO};
        for (ComplexMatrix e : operators) {
            ComplexMatrix term = e.multiply(rho).multiply(e.adjoint());
            for (int i = 0; i < 4; i++) {
                sum[i] = sum[i].add(term.get(i / 2, i % 2));
            }
        }
        return ComplexMatrix.of(2, 2, sum);
    }

    private static ComplexMatrix matrix(double a, double b, double c, double d) {
        return ComplexMatrix.of(2, 2, Complex.real(a), Complex.real(b), Complex.real(c), Complex.real(d));
    }

    private static void assertBloch(BlochVector expected, BlochVector actual) {
        assertBloch(expected, actual, EPS);
    }

    private static void assertBloch(BlochVector expected, BlochVector actual, double tolerance) {
        assertEquals(expected.x(), actual.x(), tolerance, () -> "x of " + actual);
        assertEquals(expected.y(), actual.y(), tolerance, () -> "y of " + actual);
        assertEquals(expected.z(), actual.z(), tolerance, () -> "z of " + actual);
    }
}
