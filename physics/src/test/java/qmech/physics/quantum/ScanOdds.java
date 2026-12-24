package qmech.physics.quantum;

/** Exact odds of {@link RamseySensing} verdicts, summed over every outcome of a batch rather than sampled. */
final class ScanOdds {

    private ScanOdds() {
    }

    static double[] binomial(int n, double p) {
        double[] dist = new double[n + 1];
        dist[0] = 1;
        for (int shot = 0; shot < n; shot++) {
            for (int j = shot + 1; j >= 1; j--) {
                dist[j] = dist[j] * (1 - p) + dist[j - 1] * p;
            }
            dist[0] *= 1 - p;
        }
        return dist;
    }

    static double verdict(int shots, double contrast, double size, double referencePhase, RamseySensing.Verdict verdict) {
        int strengthShots = RamseySensing.groupShots(shots, RamseySensing.STRENGTH_GROUP);
        int contrastShots = RamseySensing.groupShots(shots, RamseySensing.CONTRAST_GROUP);
        double[] strength = binomial(strengthShots, (1 + contrast * Math.sin(size)) / 2);
        double[] coherence = binomial(contrastShots, (1 + contrast * Math.cos(size)) / 2);
        // Axis counts don't change the verdict, so every reading takes them at zero.
        double total = 0;
        for (int s = 0; s <= strengthShots; s++) {
            for (int c = 0; c <= contrastShots; c++) {
                if (new RamseySensing.Reading(shots, s, c, 0, 0, 0).verdict(referencePhase) == verdict) {
                    total += strength[s] * coherence[c];
                }
            }
        }
        return total;
    }

    static final double[][] DIRECTIONS = {
            {1, 0, 0},
            {0, -Math.sqrt(0.5), Math.sqrt(0.5)},
            {Math.sqrt(1 / 3.0), -Math.sqrt(1 / 3.0), Math.sqrt(1 / 3.0)},
            {0.2 / Math.sqrt(0.9938), 0.3 / Math.sqrt(0.9938), 0.93 / Math.sqrt(0.9938)}
    };
}
