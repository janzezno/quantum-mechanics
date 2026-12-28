package qmech.physics.quantum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;
import qmech.physics.ChiSquared;

class ChshTest {

    private static final double EPS = 1e-12;
    private static final double ROOT_TWO = Math.sqrt(2);
    private static final Chsh STANDARD = new Chsh(0, Math.PI / 2, Math.PI / 4, -Math.PI / 4);

    @Test
    void oppositeSignsGiveTheSameMaximalViolation() {
        for (BellState bell : new BellState[]{BellState.PHI_PLUS, BellState.PSI_MINUS}) {
            DensityMatrix pair = DensityMatrix.of(bell.vector());
            Chsh.Correlations result = STANDARD.expected(pair);
            double c = (bell == BellState.PHI_PLUS ? 1 : -1) / ROOT_TWO;
            assertCorrelations(result, c, c, c, -c, EPS);
            assertEquals(2 * ROOT_TWO, result.s(), EPS);
            assertEquals(1, pair.fidelity(bell.vector()), EPS);
        }
    }

    @Test
    void qubitZeroUsesAliceAnglesMeasuredFromZTowardX() {
        DensityMatrix pair = DensityMatrix.product(MeasurementBasis.X.eigenstate(0), MeasurementBasis.Z.eigenstate(1));
        Chsh settings = new Chsh(Math.PI / 6, -Math.PI / 2, 0, Math.PI / 3);
        // E(a,b) = sin(a) · (−cos(b)).
        assertCorrelations(settings.expected(pair), -0.5, -0.25, 1, 0.5, EPS);
        assertEquals(2, new Chsh(0, 0, 0, 0).expected(BellState.PHI_PLUS.werner(1)).s(), EPS);
    }

    @Test
    void whiteNoiseReducesSInProportionToVisibility() {
        for (double visibility : new double[]{1, 0.9, 1 / ROOT_TWO, 0.6, 0.25, 0}) {
            assertEquals(2 * ROOT_TWO * visibility, STANDARD.expected(BellState.PSI_MINUS.werner(visibility)).s(), EPS);
        }
    }

    @Test
    void localDephasingLeavesTheZCorrelationIntact() {
        DensityMatrix pair = BellState.PHI_PLUS.werner(1);
        Decoherence channel = new Decoherence(Double.POSITIVE_INFINITY, 1, 0);
        pair.decohere(0, channel, Math.log(2));
        pair.decohere(1, channel, Math.log(2));
        // Each half retains half its transverse coherence, so ⟨XX⟩ = 1/4.
        assertEquals(1.25 * ROOT_TWO, STANDARD.expected(pair).s(), EPS);
    }

    @Test
    void sampledBatchesTrackAllFourCorrelationsAsNoiseRises() {
        int perSetting = 10_000;
        double previous = Double.POSITIVE_INFINITY;
        for (double visibility : new double[]{1, 0.8, 0.5, 0}) {
            DensityMatrix source = BellState.PSI_MINUS.werner(visibility);
            Chsh.Correlations result = sample(STANDARD, source, perSetting);
            double c = -visibility / ROOT_TWO;
            double error = Math.sqrt((1 - c * c) / perSetting);
            assertCorrelations(result, c, c, c, -c, 5 * error);
            assertEquals(2 * ROOT_TWO * visibility, result.s(), 5 * 2 * error);
            assertTrue(result.s() < previous);
            previous = result.s();
        }
    }

    @Test
    void seededBatchesReproduceTheSameFourMeans() {
        Chsh settings = new Chsh(Math.PI / 2, -Math.PI / 2, 0, Math.PI);
        DensityMatrix pair = DensityMatrix.product(MeasurementBasis.X.eigenstate(0), MeasurementBasis.Z.eigenstate(1));
        assertCorrelations(sample(settings, pair, 5), -1, 1, 1, -1, EPS);
        DensityMatrix noisy = BellState.PHI_MINUS.werner(0.7);
        assertEquals(sample(STANDARD, noisy, 50), sample(STANDARD, noisy, 50));
    }

    @Test
    void eachSettingGetsItsFullShareOfPairsAndBothQubitsCollapse() {
        int perSetting = 2_000;
        Chsh.Batch batch = new Chsh(0, Math.PI / 2, 0, Math.PI / 2).batch(perSetting);
        DensityMatrix source = BellState.PSI_MINUS.werner(1);
        SplittableRandom random = new SplittableRandom(11);
        long[][] outcomes = new long[4][4];
        for (int i = 0; i < 4 * perSetting; i++) {
            DensityMatrix pair = source.copy();
            batch.measure(pair, random);
            BlochVector a = pair.blochVector(0);
            BlochVector b = pair.blochVector(1);
            int setting = 2 * axis(a) + axis(b);
            int outcome = (a.x() + a.z() < 0 ? 2 : 0) + (b.x() + b.z() < 0 ? 1 : 0);
            outcomes[setting][outcome]++;
        }
        for (int i = 0; i < 4; i++) {
            long[] counts = outcomes[i];
            assertEquals(perSetting, counts[0] + counts[1] + counts[2] + counts[3]);
            double[] expected = i == 0 || i == 3 ? new double[]{0, 0.5, 0.5, 0} : new double[]{0.25, 0.25, 0.25, 0.25};
            ChiSquared.assertFits(counts, expected, "singlet setting " + i);
        }
    }

    private static int axis(BlochVector vector) {
        if (Math.abs(vector.z()) > 0.5) {
            assertEquals(1, Math.abs(vector.z()), EPS);
            return 0;
        }
        assertEquals(1, Math.abs(vector.x()), EPS);
        return 1;
    }

    @Test
    void aBatchCanOnlyBeReadAtItsFixedSize() {
        Chsh.Batch batch = STANDARD.batch(1);
        SplittableRandom random = new SplittableRandom(21);
        for (int i = 0; i < 4; i++) {
            assertThrows(IllegalStateException.class, batch::result);
            batch.measure(BellState.PHI_PLUS.werner(1), random);
        }
        Chsh.Correlations result = batch.result();
        assertThrows(IllegalStateException.class, () -> batch.measure(BellState.PHI_PLUS.werner(1), random));
        assertEquals(result, batch.result());
    }

    @Test
    void theStandardErrorCombinesTheFourSamples() {
        // Each mean of n outcomes ±1 has variance (1 − E²)/n: (0.75 + 0.75 + 1 + 0)/100 = 0.025.
        Chsh.Correlations result = new Chsh.Correlations(0.5, -0.5, 0, 1);
        assertEquals(Math.sqrt(0.025), result.standardError(100), EPS);
        assertEquals(Math.sqrt(0.1), result.standardError(25), EPS);
    }

    @Test
    void theStandardErrorMatchesTheSpreadOfManyBatches() {
        int batches = 2_000;
        int perSetting = 50;
        DensityMatrix source = BellState.PHI_PLUS.werner(0.9);
        SplittableRandom random = new SplittableRandom(77);
        double sum = 0;
        double squares = 0;
        for (int i = 0; i < batches; i++) {
            Chsh.Batch batch = STANDARD.batch(perSetting);
            while (!batch.isComplete()) {
                batch.measure(source.copy(), random);
            }
            double s = batch.result().s();
            sum += s;
            squares += s * s;
        }
        double mean = sum / batches;
        double spread = Math.sqrt(squares / batches - mean * mean);
        double expected = STANDARD.expected(source).standardError(perSetting);
        // A spread estimated from N batches is itself uncertain by 1/√(2N) of its size.
        assertEquals(expected, spread, 5 * expected / Math.sqrt(2 * batches));
    }

    @Test
    void aBatchResumedFromItsCountsEndsAsTheUninterruptedOne() {
        int perSetting = 20;
        DensityMatrix source = BellState.PHI_PLUS.werner(0.8);
        for (int stop : new int[]{0, 1, 37, 79}) {
            SplittableRandom random = new SplittableRandom(5);
            SplittableRandom resumedRandom = new SplittableRandom(5);
            Chsh.Batch whole = STANDARD.batch(perSetting);
            Chsh.Batch part = STANDARD.batch(perSetting);
            for (int i = 0; i < 4 * perSetting; i++) {
                if (i == stop) {
                    part = STANDARD.batch(perSetting, part.equalCounts(), part.differentCounts());
                    assertEquals(stop, part.measured());
                }
                whole.measure(source.copy(), random);
                part.measure(source.copy(), resumedRandom);
            }
            assertEquals(whole.result(), part.result());
        }
    }

    @Test
    void outcomesReadOneSideAtATimeCountTheSame() {
        DensityMatrix source = BellState.PSI_MINUS.werner(0.8);
        SplittableRandom random = new SplittableRandom(9);
        SplittableRandom sidesRandom = new SplittableRandom(9);
        Chsh.Batch whole = STANDARD.batch(10);
        Chsh.Batch sides = STANDARD.batch(10);
        while (!whole.isComplete()) {
            whole.measure(source.copy(), random);
            DensityMatrix pair = source.copy();
            int setting = sides.drawSetting(sidesRandom);
            int a = pair.apply(STANDARD.toZ(0, setting), 0).measure(0, MeasurementBasis.Z, sidesRandom);
            int b = pair.apply(STANDARD.toZ(1, setting), 1).measure(1, MeasurementBasis.Z, sidesRandom);
            sides.record(setting, a == b);
        }
        assertEquals(whole.result(), sides.result());
    }

    @Test
    void rejectImpossibleCounts() {
        int[] none = new int[4];
        assertThrows(IllegalArgumentException.class, () -> STANDARD.batch(5, new int[3], none));
        assertThrows(IllegalArgumentException.class, () -> STANDARD.batch(5, none, new int[]{0, -1, 0, 0}));
        assertThrows(IllegalArgumentException.class, () -> STANDARD.batch(5, new int[]{3, 0, 0, 0}, new int[]{3, 0, 0, 0}));
        Chsh.Batch batch = STANDARD.batch(1);
        batch.record(2, true);
        assertThrows(IllegalStateException.class, () -> batch.record(2, true));
        assertEquals(1, batch.measured());
    }

    @Test
    void rejectInvalidAnglesBatchSizesAndRegisters() {
        assertThrows(IllegalArgumentException.class, () -> new Chsh(0, Double.NaN, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Chsh(0, 0, 0, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> STANDARD.batch(0));
        assertThrows(IllegalArgumentException.class, () -> STANDARD.batch(-1));
        Chsh.Batch batch = STANDARD.batch(1);
        for (int qubits : new int[]{1, 3}) {
            DensityMatrix register = DensityMatrix.of(StateVector.basis(qubits, 0));
            assertThrows(IllegalArgumentException.class, () -> STANDARD.expected(register));
            assertThrows(IllegalArgumentException.class, () -> batch.measure(register, new SplittableRandom(1)));
        }
    }

    private static Chsh.Correlations sample(Chsh settings, DensityMatrix source, int perSetting) {
        Chsh.Batch batch = settings.batch(perSetting);
        SplittableRandom random = new SplittableRandom(32);
        for (int i = 0; i < 4 * perSetting; i++) {
            batch.measure(source.copy(), random);
        }
        return batch.result();
    }

    private static void assertCorrelations(Chsh.Correlations result, double e00, double e01, double e10, double e11, double tolerance) {
        assertEquals(e00, result.e00(), tolerance);
        assertEquals(e01, result.e01(), tolerance);
        assertEquals(e10, result.e10(), tolerance);
        assertEquals(e11, result.e11(), tolerance);
    }
}
