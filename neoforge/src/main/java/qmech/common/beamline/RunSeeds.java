package qmech.common.beamline;

/** Where a detector's run stands in its random stream: a seed and the draws made, saved with the run. */
final class RunSeeds {

    static final String TAG_DRAWS = "draws";
    private static final long SEED_MIX = 0x9E3779B97F4A7C15L;

    private RunSeeds() {
    }

    /** A run saved before draws were counted carries on from the stream it would have reseeded to, by its count. */
    static long legacySeed(long seed, long count) {
        return seed ^ (count * SEED_MIX);
    }
}
