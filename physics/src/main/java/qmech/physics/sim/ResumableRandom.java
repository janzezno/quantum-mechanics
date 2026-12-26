package qmech.physics.sim;

import java.util.random.RandomGenerator;

/**
 * {@link java.util.SplittableRandom}'s stream from a seed, draw for draw, that can be saved and resumed: draw k mixes
 * {@code seed + k·γ}, so a generator rebuilt from {@link #seed} and {@link #position} carries on exactly where the saved
 * one stopped, however the draws were split into calls.
 */
public final class ResumableRandom implements RandomGenerator {

    private static final long GAMMA = 0x9E3779B97F4A7C15L;

    private final long seed;
    private long position;

    public ResumableRandom(long seed) {
        this(seed, 0);
    }

    /** @param position how many draws the stream has already made */
    public ResumableRandom(long seed, long position) {
        if (position < 0) {
            throw new IllegalArgumentException("A stream position is not negative, got " + position);
        }
        this.seed = seed;
        this.position = position;
    }

    public long seed() {
        return seed;
    }

    public long position() {
        return position;
    }

    @Override
    public long nextLong() {
        return mix64(nextState());
    }

    @Override
    public int nextInt() {
        return mix32(nextState());
    }

    private long nextState() {
        position++;
        return seed + position * GAMMA;
    }

    // SplittableRandom's own finalisers: Stafford's variant 13 of MurmurHash3's, and MurmurHash3's for 32 bits.
    private static long mix64(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static int mix32(long z) {
        z = (z ^ (z >>> 33)) * 0x62A9D9ED799705F5L;
        return (int) (((z ^ (z >>> 28)) * 0xCB24D0A5C88C35B3L) >>> 32);
    }
}
