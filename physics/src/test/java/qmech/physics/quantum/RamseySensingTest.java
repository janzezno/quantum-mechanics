package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class RamseySensingTest {

    private static final double EPS = 1e-12;
    private static final RamseySensing SENSOR = new RamseySensing(4, 0.025, 1.5, 20);
    private static final int SHOTS = 36;
    private static final double FIVE_MINUTES_WARM = Math.exp(-0.25);
    private static final double TEN_MINUTES_WARM = Math.exp(-0.5);
    private static final double TWENTY_MINUTES_WARM = Math.exp(-1);
    /** A 5-block vein of strength 1 at the edge of the range: what a "nothing" rules out. */
    private static final double REFERENCE = SENSOR.phase(5 * SENSOR.field(1, 20));
    /** A single block of strength 1 at the edge of the range: the weakest find the scanner promises. */
    private static final double ONE_BLOCK = SENSOR.phase(SENSOR.field(1, 20));

    @Test
    void aBlockWithinTheNearRangeGivesItsFullFieldAndFartherOnesFallAsTheInverseSquareUpToTheRange() {
        assertEquals(1, SENSOR.field(1, 0.5), EPS);
        assertEquals(1, SENSOR.field(1, 4), EPS);
        assertEquals(0.25, SENSOR.field(1, 8), EPS);
        assertEquals(1 / 16.0, SENSOR.field(1, 16), EPS);
        assertEquals(0.5, SENSOR.field(2, 8), EPS);
        assertEquals(0, SENSOR.field(0, 3), EPS);
        assertEquals(16 / 400.0, SENSOR.field(1, 20), EPS);
        assertEquals(0, SENSOR.field(1, 20.01), EPS);
        assertEquals(20, SENSOR.fieldRange(), EPS);
        assertThrows(IllegalArgumentException.class, () -> SENSOR.field(-1, 5));
        assertThrows(IllegalArgumentException.class, () -> new RamseySensing(4, 0.1, Math.PI / 2, 48));
        assertThrows(IllegalArgumentException.class, () -> new RamseySensing(4, 0.1, 1.5, 3));
    }

    @Test
    void probesTurnAlongTheFieldByAPhaseThatStaysBelowItsMaximum() {
        assertEquals(RamseySensing.Turns.NONE, SENSOR.turns(0, 0, 0));
        double size = SENSOR.phase(0.5);
        assertEquals(1.5 * Math.tanh(20), size, EPS);
        assertTurns(new RamseySensing.Turns(0.6 * size, 0, -0.8 * size, size), SENSOR.turns(0.3, 0, -0.4));
        double last = 0;
        for (double field = 0.001; field < 10; field *= 1.5) {
            double phase = SENSOR.phase(field);
            assertTrue((field > 0.2 ? phase >= last : phase > last) && phase <= 1.5, "φ(" + field + ") = " + phase);
            last = phase;
        }
        assertEquals(1.383, ONE_BLOCK, 0.001);
        assertEquals(1.500, REFERENCE, 0.001);
    }

    @Test
    void theHorizontalProbesSplitTheWholePhaseByTheFieldsBearingAndTheVerticalOnesTakeTheirShare() {
        double size = SENSOR.phase(0.5);
        assertTurns(new RamseySensing.Turns(size, -0.8 * size, 0, size), SENSOR.turns(0.3, -0.4, 0));
        double[] field = {-0.3, 0.2, 0.4};
        double length = Math.sqrt(0.29);
        assertTurns(new RamseySensing.Turns(-0.6 * SENSOR.phase(length), 0.2 / length * SENSOR.phase(length), 0.8 * SENSOR.phase(length),
                SENSOR.phase(length)), SENSOR.turns(field[0], field[1], field[2]));
        assertTurns(new RamseySensing.Turns(0, -size, 0, size), SENSOR.turns(0, -0.5, 0));
        assertTurns(new RamseySensing.Turns(0, 0, 0, 0.7), RamseySensing.Turns.along(0.7, 0, 0, 0));
        assertTurns(new RamseySensing.Turns(0.7 * Math.sqrt(0.5), 0.7 * Math.sqrt(1 / 3.0), 0.7 * Math.sqrt(0.5), 0.7),
                RamseySensing.Turns.along(0.7, 2, 2, 2));
    }

    @Test
    void aPlusProbeReadsCosineAlongXAndSineAlongY() {
        for (double contrast : new double[] {1, 0.61, 0.37, 0}) {
            for (double phase : new double[] {0, 0.3, -0.7, 1.4}) {
                BlochVector probe = new BlochVector(contrast, 0, 0.2 * (1 - contrast));
                assertEquals((1 + contrast * Math.cos(phase)) / 2, RamseySensing.plusProbability(probe, phase, MeasurementBasis.X), 1e-9);
                assertEquals((1 + contrast * Math.sin(phase)) / 2, RamseySensing.plusProbability(probe, phase, MeasurementBasis.Y), 1e-9);
            }
        }
    }

    @Test
    void aBatchIsDealtInBlocksOfSixRoundStrengthAxisAndContrastProbes() {
        int[] groups = new int[RamseySensing.GROUPS];
        for (int index = 0; index < SHOTS; index++) {
            RamseySensing.Probe probe = RamseySensing.probe(index);
            groups[probe.group()]++;
            assertEquals(probe.group() == RamseySensing.CONTRAST_GROUP ? MeasurementBasis.X : MeasurementBasis.Y, probe.basis(), "shot " + index);
        }
        assertArrayEquals(new int[] {4, 4, 4, 18, 6}, groups);
        for (int group = 0; group < RamseySensing.GROUPS; group++) {
            assertEquals(groups[group], RamseySensing.groupShots(SHOTS, group));
        }
        for (int block = 0; block < SHOTS / 6; block++) {
            int[] inBlock = new int[RamseySensing.GROUPS];
            for (int index = 6 * block; index < 6 * block + 6; index++) {
                inBlock[RamseySensing.probe(index).group()]++;
            }
            assertEquals(3, inBlock[RamseySensing.STRENGTH_GROUP]);
            assertEquals(1, inBlock[RamseySensing.CONTRAST_GROUP]);
            assertEquals(2, inBlock[0] + inBlock[1] + inBlock[2]);
        }
        assertArrayEquals(new int[] {2, 1, 1, 5, 1}, new int[] {RamseySensing.groupShots(10, 0), RamseySensing.groupShots(10, 1),
                RamseySensing.groupShots(10, 2), RamseySensing.groupShots(10, 3), RamseySensing.groupShots(10, 4)});
        for (int group = 0; group < RamseySensing.GROUPS; group++) {
            assertTrue(RamseySensing.groupShots(RamseySensing.MIN_SHOTS, group) >= 1, "group " + group);
        }
        assertEquals(0, RamseySensing.groupShots(RamseySensing.MIN_SHOTS - 1, 2));
    }

    @Test
    void strengthAndContrastProbesTurnByTheFieldsSizeAndAxisProbesByTheirAxissTurn() {
        double[] axes = {0.3, -1.2, 0.4};
        double size = 1.3;
        RamseySensing.Turns turns = new RamseySensing.Turns(axes[0], axes[1], axes[2], size);
        for (int index = 0; index < 12; index++) {
            RamseySensing.Probe probe = RamseySensing.probe(index);
            double expected = probe.group() < 3 ? axes[probe.group()] : size;
            assertEquals(expected, probe.turn(turns), EPS, "shot " + index);
        }
        assertEquals(0, RamseySensing.probe(0).turn(RamseySensing.Turns.NONE), EPS);
    }

    @Test
    void theDetectionThresholdIsTheLowestCountThatKeepsFalseFindsAtOneInTwoHundred() {
        for (int n : new int[] {6, 18, 24, 50}) {
            int threshold = RamseySensing.detectionThreshold(n);
            double[] coin = RamseySensing.fairCoin(n);
            double atOrAbove = 0;
            for (int k = threshold; k <= n; k++) {
                atOrAbove += coin[k];
            }
            assertTrue(atOrAbove <= RamseySensing.FALSE_ALARM, n + " shots: " + atOrAbove);
            assertTrue(atOrAbove + coin[threshold - 1] > RamseySensing.FALSE_ALARM, n + " shots: not the lowest");
        }
        assertEquals(15, RamseySensing.detectionThreshold(18));
        assertThrows(IllegalArgumentException.class, () -> RamseySensing.detectionThreshold(0));
    }

    @Test
    void freshCellsFindAnyBlockWithinTheRangeAndSayNothingOverBareRock() {
        for (double size : new double[] {ONE_BLOCK, REFERENCE, 1.5}) {
            double found = ScanOdds.verdict(SHOTS, 1, size, REFERENCE, RamseySensing.Verdict.DETECTED);
            assertTrue(found >= 0.99998, "found " + found + " at a turn of " + size);
        }
        assertEquals(0.99623, ScanOdds.verdict(SHOTS, 1, 0, REFERENCE, RamseySensing.Verdict.NOTHING), 0.00001);
        assertEquals(0.00377, ScanOdds.verdict(SHOTS, 1, 0, REFERENCE, RamseySensing.Verdict.DETECTED), 0.00001);
    }

    @Test
    void withoutAFieldAtMostOneScanInTwoHundredClaimsATargetWhateverTheCells() {
        for (double contrast : new double[] {1, TWENTY_MINUTES_WARM, 0, -1}) {
            double falseFind = ScanOdds.verdict(SHOTS, contrast, 0, REFERENCE, RamseySensing.Verdict.DETECTED);
            assertTrue(falseFind <= RamseySensing.FALSE_ALARM, "C = " + contrast + ": " + falseFind);
        }
    }

    @Test
    void warmCellsFindLessOftenAndOnceStaleBlameTheirCoherence() {
        assertEquals(0.512, ScanOdds.verdict(SHOTS, TEN_MINUTES_WARM, REFERENCE, REFERENCE, RamseySensing.Verdict.DETECTED), 0.0005);
        assertEquals(0.131, ScanOdds.verdict(SHOTS, TWENTY_MINUTES_WARM, REFERENCE, REFERENCE, RamseySensing.Verdict.DETECTED), 0.0005);
        assertTrue(ScanOdds.verdict(SHOTS, TWENTY_MINUTES_WARM, 0, REFERENCE, RamseySensing.Verdict.LOW_COHERENCE) > 0.7);
    }

    @Test
    void slightlyWarmCellsStillRuleOreOutWithoutMissingMore() {
        assertEquals(0.711, ScanOdds.verdict(SHOTS, FIVE_MINUTES_WARM, 0, REFERENCE, RamseySensing.Verdict.NOTHING), 0.0005);
        assertEquals(0.500, ScanOdds.verdict(SHOTS, TEN_MINUTES_WARM, 0, REFERENCE, RamseySensing.Verdict.NOTHING), 0.0005);
        double[][] limits = {{1, 0.0001}, {FIVE_MINUTES_WARM, 0.006}, {TEN_MINUTES_WARM, 0.016}, {TWENTY_MINUTES_WARM, 0.031}, {0, 0.071}};
        for (double[] limit : limits) {
            for (double size : new double[] {ONE_BLOCK, REFERENCE}) {
                double falseNothing = ScanOdds.verdict(SHOTS, limit[0], size, REFERENCE, RamseySensing.Verdict.NOTHING);
                assertTrue(falseNothing <= limit[1], "C = " + limit[0] + ": nothing " + falseNothing + " with the vein there");
            }
        }
    }

    @Test
    void halfTheContrastCostsAboutFourTimesTheShots() {
        double phase = 0.5;
        double fresh = ScanOdds.verdict(72, 1, phase, 0, RamseySensing.Verdict.DETECTED);
        double halfTwice = ScanOdds.verdict(144, 0.5, phase, 0, RamseySensing.Verdict.DETECTED);
        double halfFourTimes = ScanOdds.verdict(288, 0.5, phase, 0, RamseySensing.Verdict.DETECTED);
        assertTrue(halfTwice < fresh && fresh < halfFourTimes, "72 fresh " + fresh + ", 144 half " + halfTwice + ", 288 half " + halfFourTimes);
    }

    @Test
    void minusProbesAreAProbeFaultAndDeadProbesBlameTheCells() {
        // A |−⟩ probe is a |+⟩ probe of contrast −1: it turns the strength readout below zero near a target, and the
        // contrast readout below zero without one.
        assertTrue(ScanOdds.verdict(SHOTS, -1, REFERENCE, REFERENCE, RamseySensing.Verdict.PROBE_FAULT) > 0.98);
        assertTrue(ScanOdds.verdict(SHOTS, -1, 0, REFERENCE, RamseySensing.Verdict.PROBE_FAULT) > 0.99);
        assertTrue(ScanOdds.verdict(SHOTS, 0, REFERENCE, REFERENCE, RamseySensing.Verdict.LOW_COHERENCE)
                + ScanOdds.verdict(SHOTS, 0, REFERENCE, REFERENCE, RamseySensing.Verdict.PROBE_FAULT) > 0.92);
        assertTrue(ScanOdds.verdict(SHOTS, 1, 1.5, REFERENCE, RamseySensing.Verdict.PROBE_FAULT) < 1e-6);
        assertTrue(ScanOdds.verdict(SHOTS, TEN_MINUTES_WARM, 1.5, REFERENCE, RamseySensing.Verdict.PROBE_FAULT) < 0.01);
    }

    @Test
    void aTargetTooFaintToFindIsNeverRuledOut() {
        // A target of strength 0.05: its 5-block vein at the range turns fresh probes by only 0.57 rad.
        double faint = SENSOR.phase(5 * SENSOR.field(0.05, 20));
        assertEquals(0, ScanOdds.verdict(SHOTS, 1, 0, faint, RamseySensing.Verdict.NOTHING), EPS);
        assertTrue(ScanOdds.verdict(SHOTS, 1, 0, faint, RamseySensing.Verdict.TOO_FAINT) > 0.99);
        assertEquals(0, ScanOdds.verdict(SHOTS, 1, 0, REFERENCE, RamseySensing.Verdict.TOO_FAINT), EPS);
    }

    @Test
    void aProbeInPlusIReadsAsATargetAlongTheDiagonal() {
        // The scanner never looks at a probe's state, so a probe already on +y reads as the strongest signal on every
        // axis: what a real magnetometer with misprepared probes would report too. The guide asks for |+⟩.
        RamseySensing.Reading reading = scan(new BlochVector(0, 1, 0), RamseySensing.Turns.NONE, new SplittableRandom(4));
        assertEquals(RamseySensing.Verdict.DETECTED, reading.verdict(REFERENCE));
        for (int axis = 0; axis < 3; axis++) {
            assertEquals(1, reading.sine(axis), EPS);
        }
        assertEquals(Math.atan(Math.sqrt(0.5)), reading.lean(), EPS);
    }

    @Test
    void theBearingPointsAtTheTargetWithinTwiceItsStatedError() {
        SplittableRandom random = new SplittableRandom(11);
        int scans = 1000;
        for (double[] unit : ScanOdds.DIRECTIONS) {
            RamseySensing.Turns turns = RamseySensing.Turns.along(REFERENCE, unit[0], unit[1], unit[2]);
            int within = 0;
            double total = 0;
            for (int i = 0; i < scans; i++) {
                RamseySensing.Reading reading = scan(new BlochVector(1, 0, 0), turns, random);
                double miss = bearingMiss(reading, Math.atan2(unit[0], unit[2]));
                total += miss;
                if (miss <= 2 * reading.bearingError()) {
                    within++;
                }
            }
            double meanMiss = Math.toDegrees(total / scans);
            assertTrue(meanMiss < 25, "mean miss " + meanMiss + "° towards " + unit[0] + ", " + unit[1] + ", " + unit[2]);
            assertTrue(within >= 0.96 * scans, within + " of " + scans + " within twice the stated error");
        }
        assertEquals(Math.PI, new RamseySensing.Reading(SHOTS, 18, 6, 2, 2, 2).bearingError(), EPS);
        assertEquals(Math.PI, new RamseySensing.Reading(SHOTS, 18, 6, 2, 0, 2).bearingError(), EPS);
    }

    @Test
    void theLeanTellsALevelTargetFromOneAboveOrBelow() {
        // How often the lean passes 30°, where the scanner says "above you" or "below you".
        SplittableRandom random = new SplittableRandom(7);
        int scans = 2000;
        double round = Math.toRadians(30);
        double field = SENSOR.field(1, 12);
        double[][] limits = {{0, 0, 0.08}, {15, 0, 0.30}, {60, 0.85, 1}, {90, 0.99, 1}};
        for (double[] limit : limits) {
            double dip = Math.toRadians(limit[0]);
            RamseySensing.Turns turns = SENSOR.turns(field * Math.cos(dip) * Math.sin(round), -field * Math.sin(dip),
                    field * Math.cos(dip) * Math.cos(round));
            int steep = 0;
            for (int i = 0; i < scans; i++) {
                if (scan(new BlochVector(1, 0, 0), turns, random).lean() <= -Math.toRadians(30)) {
                    steep++;
                }
            }
            double share = (double) steep / scans;
            assertTrue(share >= limit[1] && share <= limit[2], "a target " + limit[0] + "° below reads steeply below " + share + " of the time");
        }
    }

    @Test
    void aSteepTargetsBearingIsAsGoodAsALevelOnes() {
        SplittableRandom random = new SplittableRandom(5);
        int scans = 2000;
        double round = Math.toRadians(30);
        for (double below : new double[] {0, 45, 60, 72, 85}) {
            double dip = Math.toRadians(below);
            double field = SENSOR.field(1, 12);
            double[] unit = {Math.cos(dip) * Math.sin(round), -Math.sin(dip), Math.cos(dip) * Math.cos(round)};
            RamseySensing.Turns turns = SENSOR.turns(field * unit[0], field * unit[1], field * unit[2]);
            int wide = 0;
            for (int i = 0; i < scans; i++) {
                if (bearingMiss(scan(new BlochVector(1, 0, 0), turns, random), round) > Math.toRadians(60)) {
                    wide++;
                }
            }
            assertTrue(wide <= 0.01 * scans, wide + " of " + scans + " bearings off by more than 60° for a target " + below + "° below");
        }
    }

    @Test
    void theMeasuredCoherenceIsTheContrastWhateverTheField() {
        // No field: strength even, every contrast probe up. The strongest field: every strength probe up, contrast even.
        assertEquals(Math.sqrt(-1 / 17.0 + 1), new RamseySensing.Reading(SHOTS, 9, 6, 2, 2, 2).coherence(), EPS);
        assertEquals(Math.sqrt(1 - 1 / 5.0), new RamseySensing.Reading(SHOTS, 18, 3, 4, 2, 2).coherence(), EPS);
        assertEquals(1, new RamseySensing.Reading(SHOTS, 18, 6, 2, 2, 2).coherence(), EPS);
        assertEquals(0, new RamseySensing.Reading(SHOTS, 9, 3, 2, 2, 2).coherence(), EPS);
        // The clamp to [0, 1] pulls both ends towards the middle by up to a tenth on average.
        SplittableRandom random = new SplittableRandom(3);
        int scans = 2000;
        for (double contrast : new double[] {1, TEN_MINUTES_WARM, TWENTY_MINUTES_WARM}) {
            for (double size : new double[] {0, REFERENCE}) {
                double total = 0;
                for (int i = 0; i < scans; i++) {
                    double coherence = scan(new BlochVector(contrast, 0, 0), RamseySensing.Turns.along(size, 1, -1, 1), random).coherence();
                    total += coherence * coherence;
                }
                assertEquals(contrast * contrast, total / scans, 0.1, "C = " + contrast + " at a turn of " + size);
            }
        }
    }

    @Test
    void verdictsAtTheirLimits() {
        assertEquals(RamseySensing.Verdict.DETECTED, new RamseySensing.Reading(SHOTS, 15, 0, 4, 2, 2).verdict(REFERENCE));
        assertEquals(RamseySensing.Verdict.NOTHING, new RamseySensing.Reading(SHOTS, 14, 6, 2, 2, 2).verdict(REFERENCE));
        assertEquals(RamseySensing.Verdict.NOTHING, new RamseySensing.Reading(SHOTS, 3, 6, 2, 2, 2).verdict(REFERENCE));
        assertEquals(RamseySensing.Verdict.LOW_COHERENCE, new RamseySensing.Reading(SHOTS, 10, 5, 2, 2, 2).verdict(REFERENCE));
        assertEquals(RamseySensing.Verdict.NOTHING, new RamseySensing.Reading(SHOTS, 9, 5, 2, 2, 2).verdict(REFERENCE));
        assertEquals(RamseySensing.Verdict.NOTHING, new RamseySensing.Reading(SHOTS, 4, 5, 2, 2, 2).verdict(REFERENCE));
        assertEquals(RamseySensing.Verdict.LOW_COHERENCE, new RamseySensing.Reading(SHOTS, 9, 4, 2, 2, 2).verdict(REFERENCE));
        assertEquals(RamseySensing.Verdict.LOW_COHERENCE, new RamseySensing.Reading(SHOTS, 4, 1, 2, 2, 2).verdict(REFERENCE));
        assertEquals(RamseySensing.Verdict.PROBE_FAULT, new RamseySensing.Reading(SHOTS, 3, 5, 2, 2, 2).verdict(REFERENCE));
        assertEquals(RamseySensing.Verdict.PROBE_FAULT, new RamseySensing.Reading(SHOTS, 9, 0, 2, 2, 2).verdict(REFERENCE));
        assertEquals(RamseySensing.Verdict.TOO_FAINT, new RamseySensing.Reading(SHOTS, 9, 6, 2, 2, 2).verdict(Math.asin(0.1)));
        RamseySensing.Reading east = new RamseySensing.Reading(SHOTS, 18, 3, 4, 2, 2);
        assertEquals(1, east.horizontal(), EPS);
        assertEquals(0, east.lean(), EPS);
        assertEquals(Math.atan(Math.sqrt(0.5)), east.bearingError(), EPS);
        assertEquals(-Math.atan(2), new RamseySensing.Reading(SHOTS, 18, 3, 3, 0, 2).lean(), EPS);
        assertEquals(-Math.PI / 2, new RamseySensing.Reading(SHOTS, 18, 3, 2, 0, 2).lean(), EPS);
        assertEquals(0, new RamseySensing.Reading(SHOTS, 18, 3, 2, 2, 2).lean(), EPS);
        assertThrows(IllegalArgumentException.class, () -> new RamseySensing.Reading(7, 0, 0, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new RamseySensing.Reading(SHOTS, 19, 0, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new RamseySensing.Reading(SHOTS, 0, 7, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new RamseySensing.Reading(SHOTS, 0, 0, 0, 0, 5));
        assertThrows(IllegalArgumentException.class, () -> new RamseySensing.Reading(SHOTS, -1, 0, 0, 0, 0));
    }

    private static void assertTurns(RamseySensing.Turns expected, RamseySensing.Turns actual) {
        assertArrayEquals(new double[] {expected.x(), expected.y(), expected.z(), expected.size()}, new double[] {actual.x(), actual.y(), actual.z(),
                actual.size()}, EPS, actual.toString());
    }

    /** How far a reading's bearing misses {@code bearing}, in radians clockwise from south seen from above (atan2(x, z)). */
    private static double bearingMiss(RamseySensing.Reading reading, double bearing) {
        return Math.abs(Math.IEEEremainder(Math.atan2(reading.sine(0), reading.sine(2)) - bearing, 2 * Math.PI));
    }

    private static RamseySensing.Reading scan(BlochVector probe, RamseySensing.Turns turns, SplittableRandom random) {
        int[] plus = new int[RamseySensing.GROUPS];
        for (int index = 0; index < SHOTS; index++) {
            RamseySensing.Probe p = RamseySensing.probe(index);
            if (RamseySensing.shot(probe, p.turn(turns), p.basis(), random).outcome() == 0) {
                plus[p.group()]++;
            }
        }
        return new RamseySensing.Reading(SHOTS, plus[RamseySensing.STRENGTH_GROUP], plus[RamseySensing.CONTRAST_GROUP], plus[0], plus[1], plus[2]);
    }

    @Test
    void theDetectionThresholdHoldsUpToTheLargestBatch() {
        // Exact tails in rational arithmetic.
        assertEquals(580, RamseySensing.detectionThreshold(1074));
        assertEquals(581, RamseySensing.detectionThreshold(1075));
        assertEquals(1083, RamseySensing.detectionThreshold(2048));
        assertEquals(2131, RamseySensing.detectionThreshold(4096));
    }
}
