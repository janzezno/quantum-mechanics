package qmech.physics.optics;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;
import qmech.physics.ChiSquared;

class OpticalModesTest {

    private static final double EPS = 1e-13;
    private static final double WAVELENGTH = 650e-9;
    private static final double QUARTER_TURN = Math.PI / 2;

    @Test
    void theSourceFeedsOnlyTheFirstPathAndASplitterConservesProbability() {
        OpticalModes modes = new OpticalModes(3, WAVELENGTH, 0.4);
        assertArrayEquals(new double[] {1, 0, 0, 0}, modes.probabilities(), EPS);
        modes.beamSplitter(0, 2, 0.3).beamSplitter(1, 2, 0.8);
        assertArrayEquals(new double[] {0.7, 0.24, 0.06, 0}, modes.probabilities(), EPS);
    }

    @Test
    void pathPowerIncludesBothPolarizationsAndLeavesInterferenceIntact() {
        OpticalModes modes = split().polarizer(1, Math.PI / 4);
        assertEquals(0.5, modes.power(0), EPS);
        assertEquals(0.25, modes.power(1), EPS);
        assertThrows(IndexOutOfBoundsException.class, () -> modes.power(2));
        recombine(modes);
        assertEquals(0.125, modes.power(0), EPS);
        assertEquals(0.625, modes.power(1), EPS);
    }

    @Test
    void equalArmsGiveADarkPortAndHalfAWaveSwapsThePorts() {
        OpticalModes modes = split().propagate(0, 7).mirror(0).propagate(1, 7).mirror(1);
        HitDistribution hits = HitDistribution.of(recombine(modes).probabilities());
        assertEquals(0, hits.probability(0));
        assertEquals(1, hits.probability(1));
        assertArrayEquals(new double[] {1, 0, 0}, recombine(split().propagate(1, WAVELENGTH / 2)).probabilities(), EPS);
    }

    @Test
    void phaseSweepFollowsTheMachZehnderFringes() {
        for (int step = -24; step <= 24; step++) {
            double phase = step * Math.PI / 12;
            double first = (1 - Math.cos(phase)) / 2;
            OpticalModes modes = split().phaseShift(0, phase).mirror(0).mirror(1);
            assertArrayEquals(new double[] {first, 1 - first, 0}, recombine(modes).probabilities(), EPS);
        }
    }

    @Test
    void propagationAndReflectionAdvancePhaseInTheSameSenseAsTheShifter() {
        // At 640 nm, 1 m is exactly 1,562,500 wavelengths. A quarter wave more cancels the opposite arm's mirror phase.
        OpticalModes modes = new OpticalModes(2, 640e-9, 0.6).beamSplitter(0, 1, 0.5);
        modes.propagate(0, 1 + 160e-9).mirror(1);
        assertEquals(0, recombine(modes).probabilities()[0], EPS);
        assertEquals(1, recombine(split().mirror(0).phaseShift(0, QUARTER_TURN)).probabilities()[0], EPS);
    }

    @Test
    void aThirdPathCanInterfereAfterTwoOthersHaveRecombined() {
        OpticalModes modes = new OpticalModes(3, WAVELENGTH, 0).beamSplitter(0, 1, 0.5).beamSplitter(1, 2, 0.5);
        recombine(modes).phaseShift(2, QUARTER_TURN).beamSplitter(0, 2, 0.5);
        double residual = (1 - Math.sqrt(0.5)) / 2;
        double bright = (1 + Math.sqrt(0.5)) / 2;
        assertArrayEquals(new double[] {0.5 * (residual + 0.5) * (residual + 0.5), bright * bright,
                0.5 * (residual - 0.5) * (residual - 0.5), 0}, modes.probabilities(), EPS);
    }

    @Test
    void polarizersProjectOntoTheirOwnAxesAndKeepAllLosses() {
        OpticalModes modes = new OpticalModes(1, WAVELENGTH, Math.PI / 6);
        modes.polarizer(0, Math.PI / 3).polarizer(0, 0);
        // Malus's law twice, at 30° and then 60°.
        assertArrayEquals(new double[] {0.75 * 0.25, 1 - 0.75 * 0.25}, modes.probabilities(), EPS);
        modes.polarizer(0, QUARTER_TURN);
        assertArrayEquals(new double[] {0, 1}, modes.probabilities(), EPS);
    }

    @Test
    void aFilterInOneArmLeavesTheSurvivingAmplitudeCoherent() {
        OpticalModes modes = split().polarizer(1, Math.PI / 4);
        // The surviving fields recombine into (V − H)/4 and i(3V + H)/4.
        assertArrayEquals(new double[] {0.125, 0.625, 0.25}, recombine(modes).probabilities(), EPS);
    }

    @Test
    void aQuarterWavePlateMakesCircularLightAndTheSlowAxisLagsByAQuarterWave() {
        for (int step = 0; step < 12; step++) {
            OpticalModes modes = new OpticalModes(1, WAVELENGTH, Math.PI / 4).wavePlate(0, 0, QUARTER_TURN);
            assertEquals(0.5, modes.polarizer(0, step * Math.PI / 12).probabilities()[0], EPS);
        }
        OpticalModes modes = split().wavePlate(0, QUARTER_TURN, QUARTER_TURN).phaseShift(1, QUARTER_TURN);
        assertEquals(0, recombine(modes).probabilities()[0], EPS);
    }

    @Test
    void pathMarkersReduceVisibilityByTheirPolarizationOverlap() {
        for (int step = 0; step <= 12; step++) {
            double angle = step * Math.PI / 24;
            double min = recombine(marked(angle)).probabilities()[0];
            double max = recombine(marked(angle).phaseShift(0, Math.PI)).probabilities()[0];
            double visibility = (max - min) / (max + min);
            assertEquals(Complementarity.visibility(Math.sin(angle)), visibility, EPS);
        }
    }

    @Test
    void visibilityOfMeetingBeamsPredictsTheFringesARecombiningSplitterShows() {
        SplittableRandom random = new SplittableRandom(407);
        for (int trial = 0; trial < 200; trial++) {
            OpticalModes arms = new OpticalModes(2, WAVELENGTH, random.nextDouble(Math.PI)).beamSplitter(0, 1, random.nextDouble())
                    .wavePlate(0, random.nextDouble(Math.PI), random.nextDouble(Math.TAU)).polarizer(1, random.nextDouble(Math.PI))
                    .phaseShift(1, random.nextDouble(Math.TAU));
            double visibility = arms.visibility(0, 1);
            double min = Double.POSITIVE_INFINITY;
            double max = 0;
            for (int step = 0; step < 360; step++) {
                double port = arms.copy().phaseShift(0, Math.toRadians(step)).beamSplitter(0, 1, 0.5).probabilities()[0];
                min = Math.min(min, port);
                max = Math.max(max, port);
            }
            // A one-degree sweep finds the extremes to within 1 − cos(0.5°) of the fringe amplitude.
            assertEquals((max - min) / (max + min), visibility, 1e-4);
        }
    }

    @Test
    void markedArmsAreFullyDistinguishableAndUnmarkedArmsFullyVisible() {
        assertEquals(1, split().visibility(0, 1), EPS);
        assertEquals(0, marked(QUARTER_TURN).visibility(0, 1), EPS);
        for (int step = 0; step <= 12; step++) {
            double angle = step * Math.PI / 24;
            assertEquals(Math.abs(Math.cos(angle)), marked(angle).visibility(0, 1), EPS);
        }
        assertEquals(0, new OpticalModes(2, WAVELENGTH, 0).visibility(0, 1));
        assertEquals(0, new OpticalModes(3, WAVELENGTH, 0).visibility(1, 2));
        // A polarizer at 60° in one arm keeps a quarter of its power and turns it: |⟨a|b⟩| = 1/8 against |a|² + |b|² = 5/8.
        assertEquals(0.4, split().polarizer(0, Math.PI / 3).visibility(0, 1), EPS);
        assertThrows(IllegalArgumentException.class, () -> split().visibility(0, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> split().visibility(0, 2));
    }

    @Test
    void aCopyEvolvesIndependently() {
        OpticalModes modes = split().polarizer(0, Math.PI / 4);
        OpticalModes copy = modes.copy();
        copy.polarizer(1, QUARTER_TURN);
        assertArrayEquals(new double[] {0.25, 0.5, 0.25}, modes.probabilities(), EPS);
        assertArrayEquals(new double[] {0.25, 0, 0.75}, copy.probabilities(), EPS);
    }

    @Test
    void erasingTheMarkRestoresOppositeFringesAtOrthogonalAnalyzerAngles() {
        for (int step = 0; step <= 12; step++) {
            double phase = step * Math.PI / 6;
            OpticalModes modes = recombine(marked(QUARTER_TURN).phaseShift(0, phase));
            assertArrayEquals(new double[] {0.5, 0.5, 0}, modes.probabilities(), EPS);
            double first = (1 - Math.cos(phase)) / 4;
            assertArrayEquals(new double[] {first, 0.5 - first, 0.5}, analyze(modes, Math.PI / 4).probabilities(), EPS);
            OpticalModes other = recombine(marked(QUARTER_TURN).phaseShift(0, phase));
            assertArrayEquals(new double[] {0.5 - first, first, 0.5}, analyze(other, -Math.PI / 4).probabilities(), EPS);
        }
    }

    @Test
    void oneDrawPerEmittedPhotonIncludesAbsorption() {
        OpticalModes modes = recombine(marked(QUARTER_TURN).phaseShift(0, Math.PI / 3));
        HitDistribution hits = HitDistribution.of(analyze(modes, Math.PI / 4).probabilities());
        SplittableRandom random = new SplittableRandom(405);
        long[] counts = new long[3];
        for (int i = 0; i < 100_000; i++) {
            counts[hits.sample(random)]++;
        }
        ChiSquared.assertFits(counts, new double[] {0.125, 0.375, 0.5}, "quantum eraser");
    }

    @Test
    void randomLosslessNetworksConserveNormOnBothPolarizations() {
        SplittableRandom random = new SplittableRandom(406);
        OpticalModes modes = new OpticalModes(7, WAVELENGTH, 1.2);
        for (int i = 0; i < 1_000; i++) {
            int path = random.nextInt(7);
            int other = (path + 1 + random.nextInt(6)) % 7;
            modes.beamSplitter(path, other, random.nextDouble()).wavePlate(other, random.nextDouble(Math.PI), random.nextDouble(Math.TAU))
                    .propagate(path, random.nextDouble(32));
            double[] probabilities = modes.probabilities();
            double total = 0;
            for (int p = 0; p < 7; p++) {
                total += probabilities[p];
            }
            assertEquals(1, total, EPS);
            assertEquals(0, probabilities[7]);
        }
    }

    @Test
    void rejectsInvalidSourcesPathsAndSettings() {
        assertThrows(IllegalArgumentException.class, () -> new OpticalModes(0, WAVELENGTH, 0));
        assertThrows(IllegalArgumentException.class, () -> new OpticalModes(2, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new OpticalModes(2, Double.POSITIVE_INFINITY, 0));
        assertThrows(IllegalArgumentException.class, () -> new OpticalModes(2, WAVELENGTH, Double.NaN));
        OpticalModes modes = split();
        assertThrows(IndexOutOfBoundsException.class, () -> modes.mirror(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> modes.beamSplitter(0, 2, 0.5));
        assertThrows(IllegalArgumentException.class, () -> modes.beamSplitter(0, 0, 0.5));
        assertThrows(IllegalArgumentException.class, () -> modes.beamSplitter(0, 1, 1.1));
        assertThrows(IllegalArgumentException.class, () -> modes.beamSplitter(0, 1, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> modes.propagate(0, -1));
        assertThrows(IllegalArgumentException.class, () -> modes.propagate(0, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> modes.phaseShift(0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> modes.wavePlate(0, 0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> modes.polarizer(0, Double.NEGATIVE_INFINITY));
        assertArrayEquals(new double[] {0, 1, 0}, recombine(modes).probabilities(), EPS);
    }

    private static OpticalModes split() {
        return new OpticalModes(2, WAVELENGTH, 0).beamSplitter(0, 1, 0.5);
    }

    private static OpticalModes recombine(OpticalModes modes) {
        return modes.beamSplitter(0, 1, 0.5);
    }

    private static OpticalModes marked(double angle) {
        return split().wavePlate(0, angle / 2, Math.PI);
    }

    private static OpticalModes analyze(OpticalModes modes, double angle) {
        return modes.polarizer(0, angle).polarizer(1, angle);
    }
}
