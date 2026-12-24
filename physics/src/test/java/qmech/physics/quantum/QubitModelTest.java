package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class QubitModelTest {

    private static final double PLANCK = 6.62607015e-34;
    private static final double BOLTZMANN = 1.380649e-23;
    private static final double FREQUENCY = 5e9;
    private static final double ROOM = 288;
    private static final QubitModel MODEL = QubitModel.calibrated(FREQUENCY, ROOM, 600, 1.0 / 1200, 1.0 / 600);

    @Test
    void aCalibratedModelHasItsT1AtItsTemperature() {
        Decoherence quiet = MODEL.decoherence(new Environment(ROOM, 0, 0));
        assertEquals(600, quiet.t1(), 1e-9);
        assertEquals(1200, quiet.t2(), 1e-9);
        assertEquals(Decoherence.thermalPolarization(FREQUENCY, ROOM), quiet.equilibriumZ(), 1e-15);
    }

    @Test
    void stretchingBothTimesSlowsEveryChannelWithoutChangingEquilibrium() {
        BlochVector initial = new BlochVector(0.6, 0, -0.8);
        for (Environment environment : new Environment[] {new Environment(ROOM, 0, 0), new Environment(4, 0.1, 0.02)}) {
            Decoherence base = MODEL.decoherence(environment);
            for (double factor : new double[] {0.1, 1, 2, 10}) {
                Decoherence scaled = MODEL.decoherence(environment, factor);
                assertEquals(base.t1() * factor, scaled.t1(), 1e-12 * scaled.t1());
                assertEquals(base.t2() * factor, scaled.t2(), 1e-12 * scaled.t2());
                assertEquals(base.equilibriumZ(), scaled.equilibriumZ());
                BlochVector expected = base.evolve(initial, 600);
                BlochVector actual = scaled.evolve(initial, 600 * factor);
                assertEquals(expected.x(), actual.x(), 1e-12);
                assertEquals(expected.z(), actual.z(), 1e-12);
            }
        }
    }

    @Test
    void timeMultiplierMustBePositiveAndFinite() {
        Environment quiet = new Environment(ROOM, 0, 0);
        for (double factor : new double[] {-1, 0, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> MODEL.decoherence(quiet, factor));
        }
    }

    @Test
    void relaxationFollowsTheBoseEinsteinRatesOfTheBath() {
        // Independent of the model's coth: a bath with n̄ = 1/(e^(hf/kT) − 1) photons per mode drives |1⟩ → |0⟩ at
        // γ(n̄ + 1) and |0⟩ → |1⟩ at γn̄. T₁ is the inverse of their sum; z_eq is their difference over their sum.
        double gamma = 1 / MODEL.t1AtZeroKelvin();
        for (double temperature : new double[] {0.01, 0.05, 0.3, 4, 77, 288, 1500}) {
            double photons = 1 / Math.expm1(PLANCK * FREQUENCY / (BOLTZMANN * temperature));
            double down = gamma * (photons + 1);
            double up = gamma * photons;
            Decoherence decoherence = MODEL.decoherence(new Environment(temperature, 0, 0));
            assertEquals(1 / (down + up), decoherence.t1(), 1e-9 / (down + up), "T₁ at " + temperature + " K");
            assertEquals((down - up) / (down + up), decoherence.equilibriumZ(), 1e-12, "z_eq at " + temperature + " K");
        }
    }

    @Test
    void absoluteZeroLeavesOnlySpontaneousEmission() {
        Decoherence cold = MODEL.decoherence(new Environment(0, 0, 0));
        assertEquals(MODEL.t1AtZeroKelvin(), cold.t1(), 1e-6);
        assertEquals(1, cold.equilibriumZ());
    }

    @Test
    void aWarmQubitsT1FallsAsOneOverTemperature() {
        double t300 = MODEL.decoherence(new Environment(300, 0, 0)).t1();
        double t600 = MODEL.decoherence(new Environment(600, 0, 0)).t1();
        assertEquals(0.5, t600 / t300, 1e-6);
    }

    @Test
    void coolingAlwaysLengthensT1() {
        double previous = 0;
        for (double temperature = 400; temperature >= 0.005; temperature *= 0.8) {
            double t1 = MODEL.decoherence(new Environment(temperature, 0, 0)).t1();
            assertTrue(t1 > previous, "T₁ at " + temperature + " K is " + t1 + " s, not above " + previous + " s");
            previous = t1;
        }
    }

    @Test
    void theShippedLadderSpansThreeOrdersOfMagnitude() {
        double helium = MODEL.decoherence(new Environment(4, 0, 0)).t1();
        double dilution = MODEL.decoherence(new Environment(0.01, 0, 0)).t1();
        assertEquals(600 * coth(ROOM) / coth(4), helium, 1e-6);
        assertTrue(helium > 11 * 3600 && helium < 13 * 3600, "4 K gives " + helium + " s");
        assertTrue(dilution > 399 * 3600 && dilution < 401 * 3600, "10 mK gives " + dilution + " s");
    }

    @Test
    void noiseShortensOnlyT2() {
        Environment quiet = new Environment(ROOM, 0, 0);
        Environment noisy = new Environment(ROOM, 3.5, 0);
        Decoherence before = MODEL.decoherence(quiet);
        Decoherence after = MODEL.decoherence(noisy);
        assertEquals(before.t1(), after.t1());
        assertEquals(before.equilibriumZ(), after.equilibriumZ());
        assertEquals(3.5 / 1200, 1 / after.t2() - 1 / before.t2(), 1e-15);
    }

    @Test
    void oneUnitOfNoiseHalvesTheQuietWarmT2() {
        Decoherence oneMachine = MODEL.decoherence(new Environment(ROOM, 1, 0));
        assertEquals(600, oneMachine.t2(), 1e-9);
    }

    @Test
    void radiationAddsRelaxationTowardTheCentre() {
        Decoherence cold = MODEL.decoherence(new Environment(0.01, 0, 0));
        Decoherence irradiated = MODEL.decoherence(new Environment(0.01, 0, 2));
        assertEquals(2.0 / 600, 1 / irradiated.t1() - 1 / cold.t1(), 1e-15);
        // The bath's net downward rate, Γ₁·z_eq, stays the same; the radiation channel adds rate toward z = 0 only.
        assertEquals(cold.equilibriumZ() / cold.t1(), irradiated.equilibriumZ() / irradiated.t1(), 1e-15);
        assertTrue(irradiated.equilibriumZ() < cold.equilibriumZ());
    }

    @Test
    void everyEnvironmentGivesAPhysicalChannel() {
        SplittableRandom random = new SplittableRandom(6);
        for (int i = 0; i < 10_000; i++) {
            Environment environment = new Environment(random.nextDouble() * 500, random.nextDouble() * 50, random.nextDouble() * 10);
            QubitModel model = new QubitModel(1e9 + random.nextDouble() * 1e10, 1 + random.nextDouble() * 1e7,
                    random.nextDouble(), random.nextDouble());
            Decoherence decoherence = assertDoesNotThrow(() -> model.decoherence(environment));
            assertTrue(decoherence.t2() <= 2 * decoherence.t1());
        }
    }

    @Test
    void aModelWithoutDecayKeepsEveryState() {
        QubitModel perfect = new QubitModel(FREQUENCY, Double.POSITIVE_INFINITY, 0, 0);
        Decoherence decoherence = perfect.decoherence(new Environment(ROOM, 5, 3));
        assertEquals(Double.POSITIVE_INFINITY, decoherence.t1());
        assertEquals(Double.POSITIVE_INFINITY, decoherence.t2());
        BlochVector state = new BlochVector(0.6, 0, -0.8);
        assertEquals(state, decoherence.evolve(state, 1e9));
    }

    @Test
    void rejectsUnphysicalSurroundings() {
        assertThrows(IllegalArgumentException.class, () -> new Environment(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Environment(Double.NaN, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Environment(Double.POSITIVE_INFINITY, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Environment(300, -0.1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Environment(300, Double.POSITIVE_INFINITY, 0));
        assertThrows(IllegalArgumentException.class, () -> new Environment(300, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new Environment(300, 0, Double.NaN));
    }

    @Test
    void rejectsUnphysicalModels() {
        assertThrows(IllegalArgumentException.class, () -> new QubitModel(0, 1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new QubitModel(Double.POSITIVE_INFINITY, 1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new QubitModel(FREQUENCY, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new QubitModel(FREQUENCY, Double.NaN, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new QubitModel(FREQUENCY, 1, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new QubitModel(FREQUENCY, 1, 0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> QubitModel.calibrated(FREQUENCY, 0, 600, 0, 0));
    }

    private static double coth(double temperature) {
        return 1 / Math.tanh(PLANCK * FREQUENCY / (2 * BOLTZMANN * temperature));
    }
}
