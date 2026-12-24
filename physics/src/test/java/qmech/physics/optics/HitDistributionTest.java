package qmech.physics.optics;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import qmech.physics.ChiSquared;

class HitDistributionTest {

    private static final SlitExperiment DEFAULT = new SlitExperiment(650e-9, SlitAperture.doubleSlit(20e-6, 70e-6), new ScreenGeometry(5, 1, 128), 0);

    @Test
    void hitsFollowTheBornRule() {
        for (double distinguishability : new double[] {0, 0.8, 1}) {
            SlitExperiment experiment = new SlitExperiment(DEFAULT.wavelength(), DEFAULT.aperture(), DEFAULT.screen(), distinguishability);
            double[] probabilities = experiment.probabilities();
            HitDistribution distribution = HitDistribution.of(probabilities);
            long[] counts = sample(distribution, 200_000, new SplittableRandom(31));
            ChiSquared.assertFitsPooled(counts, probabilities, "double slit at D = " + distinguishability);
        }
    }

    @Test
    void impossibleBinsAreNeverHit() {
        HitDistribution distribution = HitDistribution.of(new double[] {0, 0.25, 0, 0.75, 0});
        long[] counts = sample(distribution, 40_000, new SplittableRandom(32));
        assertEquals(0, counts[0]);
        assertEquals(0, counts[2]);
        assertEquals(0, counts[4]);
        ChiSquared.assertFits(counts, new double[] {0, 0.25, 0, 0.75, 0}, "two possible bins");
    }

    @Test
    void aCertainBinIsAlwaysHit() {
        HitDistribution distribution = HitDistribution.of(new double[] {0, 0, 1, 0});
        RandomGenerator random = new SplittableRandom(33);
        for (int i = 0; i < 1_000; i++) {
            assertEquals(2, distribution.sample(random));
        }
    }

    @Test
    void theSameSeedGivesTheSameHits() {
        HitDistribution distribution = HitDistribution.of(DEFAULT.probabilities());
        assertArrayEquals(sample(distribution, 5_000, new SplittableRandom(34)), sample(distribution, 5_000, new SplittableRandom(34)));
    }

    @Test
    void probabilitiesMustBeADistribution() {
        assertThrows(IllegalArgumentException.class, () -> HitDistribution.of(new double[] {0.5, 0.4}));
        assertThrows(IllegalArgumentException.class, () -> HitDistribution.of(new double[] {1.2, -0.2}));
        assertThrows(IllegalArgumentException.class, () -> HitDistribution.of(new double[] {Double.NaN, 1}));
        assertThrows(IllegalArgumentException.class, () -> HitDistribution.of(new double[0]));
    }

    private static long[] sample(HitDistribution distribution, int hits, RandomGenerator random) {
        long[] counts = new long[distribution.bins()];
        for (int i = 0; i < hits; i++) {
            counts[distribution.sample(random)]++;
        }
        return counts;
    }
}
