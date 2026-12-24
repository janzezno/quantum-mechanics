package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import qmech.physics.ChiSquared;
import qmech.physics.quantum.SternGerlachSequence.Magnet;
import qmech.physics.quantum.SternGerlachSequence.Outcome;
import qmech.physics.quantum.SternGerlachSequence.Port;

class SternGerlachSequenceTest {

    private static final double EPS = 1e-12;
    private static final int ATOMS = 40_000;
    private static final int RARE_LIMIT = 20;

    @Test
    void transmissionTracksTheSurvivingFractionAfterEachMagnet() {
        assertArrayEquals(new double[] {1}, sequence().transmission(), EPS);
        SternGerlachSequence magnets = sequence(filter(0, Port.UP), both(90), filter(0, Port.DOWN), filter(0, Port.UP));
        assertArrayEquals(new double[] {1, 0.5, 0.5, 0.25, 0}, magnets.transmission(), EPS);
    }

    @Test
    void anUnpolarizedBeamSplitsFiftyFiftyAtAnyAngle() {
        RandomGenerator random = new SplittableRandom(60);
        for (double degrees : new double[] {0, 37, 90, 165}) {
            SternGerlachSequence magnet = sequence(both(degrees));
            assertEquals(0.5, magnet.probability(Outcome.UP), EPS, "up at " + degrees + "°");
            assertEquals(0.5, magnet.probability(Outcome.DOWN), EPS, "down at " + degrees + "°");
            assertSamples(magnet, random, "an unpolarized beam at " + degrees + "°");
        }
    }

    @Test
    void withoutAMagnetTheAtomsLandInOneSpot() {
        SternGerlachSequence none = sequence();
        assertEquals(1, none.probability(Outcome.UNSPLIT), EPS);
        RandomGenerator random = new SplittableRandom(61);
        for (int atom = 0; atom < 1_000; atom++) {
            assertEquals(Outcome.UNSPLIT, none.sendAtom(random));
        }
    }

    @Test
    void aRepeatedMeasurementRepeats() {
        SternGerlachSequence up = sequence(filter(0, Port.UP), both(0));
        assertDistribution(up, 0.5, 0.5, 0, 0);
        assertSamples(up, new SplittableRandom(62), "z up then z");
        SternGerlachSequence down = sequence(filter(0, Port.DOWN), both(0));
        assertDistribution(down, 0.5, 0, 0.5, 0);
        assertSamples(down, new SplittableRandom(63), "z down then z");
    }

    @Test
    void measuringXAfterZRandomizesZAgain() {
        SternGerlachSequence sequence = sequence(filter(0, Port.UP), filter(90, Port.UP), both(0));
        assertDistribution(sequence, 0.75, 0.125, 0.125, 0);
        assertSamples(sequence, new SplittableRandom(64), "z then x then z");
    }

    @Test
    void oppositeFiltersPassNothing() {
        RandomGenerator random = new SplittableRandom(65);
        for (SternGerlachSequence sequence : List.of(
                sequence(filter(0, Port.UP), filter(0, Port.DOWN)),
                sequence(filter(90, Port.DOWN), filter(90, Port.UP), both(0)),
                sequence(filter(0, Port.UP), filter(180, Port.UP)))) {
            assertEquals(1, sequence.probability(Outcome.ABSORBED), EPS, "atoms lost in " + sequence);
            for (int atom = 0; atom < 1_000; atom++) {
                assertEquals(Outcome.ABSORBED, sequence.sendAtom(random), "an atom through " + sequence);
            }
        }
    }

    @Test
    void spinFollowsTheHalfAngleLaw() {
        // Up with probability cos²(θ/2): a spin-½ state turns by half the angle.
        RandomGenerator random = new SplittableRandom(66);
        for (int degrees = 0; degrees <= 180; degrees += 15) {
            double half = Math.toRadians(degrees) / 2;
            SternGerlachSequence sequence = sequence(filter(0, Port.UP), both(degrees));
            assertDistribution(sequence, 0.5, 0.5 * Math.cos(half) * Math.cos(half), 0.5 * Math.sin(half) * Math.sin(half), 0);
            if (degrees % 45 == 0) {
                assertSamples(sequence, random, "z up split at " + degrees + "°");
            }
        }
    }

    @Test
    void aMagnetPassingBothBeamsStillMeasures() {
        SternGerlachSequence direct = sequence(filter(90, Port.UP), both(90));
        assertDistribution(direct, 0.5, 0.5, 0, 0);
        SternGerlachSequence measured = sequence(filter(90, Port.UP), both(0), both(90));
        assertDistribution(measured, 0.5, 0.25, 0.25, 0);
        assertSamples(measured, new SplittableRandom(67), "x up, both z beams, then x");
    }

    @Test
    void theLastFilterDecidesTheSpot() {
        SternGerlachSequence sequence = sequence(filter(0, Port.UP), filter(90, Port.DOWN));
        assertDistribution(sequence, 0.75, 0, 0.25, 0);
        assertSamples(sequence, new SplittableRandom(68), "z up then x down");
    }

    @Test
    void sampledAtomsFollowTheExactDistribution() {
        // The sampler collapses each atom; the exact distribution follows the density matrix of the whole beam. They must agree.
        RandomGenerator random = new SplittableRandom(69);
        Port[] ports = Port.values();
        for (int trial = 0; trial < 30; trial++) {
            List<Magnet> magnets = new ArrayList<>();
            int count = random.nextInt(1, 6);
            for (int i = 0; i < count; i++) {
                magnets.add(new Magnet(random.nextDouble(-Math.PI, Math.PI), ports[random.nextInt(ports.length)]));
            }
            SternGerlachSequence sequence = new SternGerlachSequence(magnets);
            double total = 0;
            for (Outcome outcome : Outcome.values()) {
                total += sequence.probability(outcome);
            }
            assertEquals(1, total, EPS, "probabilities of " + sequence);
            assertSamples(sequence, random, "random sequence " + sequence);
        }
    }

    @Test
    void theSameSeedSendsTheSameAtoms() {
        SternGerlachSequence sequence = sequence(filter(0, Port.UP), filter(45, Port.UP), both(90));
        RandomGenerator first = new SplittableRandom(70);
        RandomGenerator second = new SplittableRandom(70);
        for (int atom = 0; atom < 1_000; atom++) {
            assertEquals(sequence.sendAtom(first), sequence.sendAtom(second));
        }
    }

    @Test
    void axesLieAcrossTheBeam() {
        // z is up, x to the right seen from the oven, y along the beam: a magnet never measures along the beam.
        assertVector(0, 0, 1, SternGerlachSequence.axis(0));
        assertVector(1, 0, 0, SternGerlachSequence.axis(Math.PI / 2));
        assertVector(Math.sqrt(0.5), 0, Math.sqrt(0.5), SternGerlachSequence.axis(Math.PI / 4));
        assertVector(0, 0, -1, SternGerlachSequence.axis(Math.PI));
    }

    @Test
    void rejectsImpossibleMagnets() {
        assertThrows(IllegalArgumentException.class, () -> new Magnet(Double.NaN, Port.UP));
        assertThrows(IllegalArgumentException.class, () -> new Magnet(Double.POSITIVE_INFINITY, Port.BOTH));
        assertThrows(NullPointerException.class, () -> new Magnet(0, null));
        assertThrows(NullPointerException.class, () -> new SternGerlachSequence(null));
    }

    private static SternGerlachSequence sequence(Magnet... magnets) {
        return new SternGerlachSequence(List.of(magnets));
    }

    private static Magnet filter(double degrees, Port port) {
        return new Magnet(Math.toRadians(degrees), port);
    }

    private static Magnet both(double degrees) {
        return new Magnet(Math.toRadians(degrees), Port.BOTH);
    }

    private static void assertDistribution(SternGerlachSequence sequence, double absorbed, double up, double down, double unsplit) {
        assertEquals(absorbed, sequence.probability(Outcome.ABSORBED), EPS, "absorbed by " + sequence);
        assertEquals(up, sequence.probability(Outcome.UP), EPS, "up after " + sequence);
        assertEquals(down, sequence.probability(Outcome.DOWN), EPS, "down after " + sequence);
        assertEquals(unsplit, sequence.probability(Outcome.UNSPLIT), EPS, "unsplit after " + sequence);
    }

    /**
     * A certain outcome must always happen; outcomes that together expect fewer than five atoms may take at most
     * {@link #RARE_LIMIT} (Poisson of mean 5 exceeds 20 with probability 2·10⁻⁷); otherwise a pooled χ² test.
     */
    private static void assertSamples(SternGerlachSequence sequence, RandomGenerator random, String what) {
        Outcome[] outcomes = Outcome.values();
        long[] counts = new long[outcomes.length];
        double[] expected = new double[outcomes.length];
        for (int atom = 0; atom < ATOMS; atom++) {
            counts[sequence.sendAtom(random).ordinal()]++;
        }
        int likeliest = 0;
        for (Outcome outcome : outcomes) {
            expected[outcome.ordinal()] = sequence.probability(outcome);
            if (expected[outcome.ordinal()] > expected[likeliest]) {
                likeliest = outcome.ordinal();
            }
        }
        if (expected[likeliest] > 1 - 1e-12) {
            assertEquals(ATOMS, counts[likeliest], what + ": " + outcomes[likeliest] + " is certain");
            return;
        }
        if ((1 - expected[likeliest]) * ATOMS < 5) {
            long rare = ATOMS - counts[likeliest];
            assertTrue(rare <= RARE_LIMIT, what + ": " + rare + " atoms outside " + outcomes[likeliest] + ", expected " + (1 - expected[likeliest]) * ATOMS);
            return;
        }
        ChiSquared.assertFitsPooled(counts, expected, what);
    }

    private static void assertVector(double x, double y, double z, BlochVector actual) {
        assertEquals(x, actual.x(), EPS, "x of " + actual);
        assertEquals(y, actual.y(), EPS, "y of " + actual);
        assertEquals(z, actual.z(), EPS, "z of " + actual);
    }
}
