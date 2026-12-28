package qmech.common.beamline;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;
import qmech.physics.sim.ResumableRandom;

/**
 * A detector's run: its number and the random stream it draws from. The stream's position is saved, so a loaded run
 * carries on with exactly the draws it would have had.
 */
public final class DetectorRun {

    private static final String TAG_NUMBER = "run";
    private static final String TAG_SEED = "seed";
    private static final String TAG_DRAWS = "draws";
    private static final long LEGACY_SEED_MIX = 0x9E3779B97F4A7C15L;

    private int number;
    private ResumableRandom random = new ResumableRandom(0);
    @Nullable
    private Long nextSeed;

    /** Goes up by one with every new run; 0 before the first. */
    public int number() {
        return number;
    }

    /** Client side, which knows a run only by its number. */
    void setNumber(int number) {
        this.number = number;
    }

    /** The run's own stream: every draw from it advances the saved position. */
    public ResumableRandom random() {
        return random;
    }

    /** Fixes the seed of the next run only. */
    public void seedNext(long seed) {
        nextSeed = seed;
    }

    public void start(RandomSource seeds) {
        number++;
        random = new ResumableRandom(nextSeed != null ? nextSeed : seeds.nextLong());
        nextSeed = null;
    }

    public void save(CompoundTag tag) {
        saveNumber(tag);
        tag.putLong(TAG_SEED, random.seed());
        tag.putLong(TAG_DRAWS, random.position());
    }

    /** @param recorded the particles the run has recorded, which place a run saved before 0.3 in its stream */
    public void load(CompoundTag tag, long recorded) {
        loadNumber(tag);
        long seed = tag.getLong(TAG_SEED);
        if (tag.contains(TAG_DRAWS)) {
            random = new ResumableRandom(seed, Math.max(0, tag.getLong(TAG_DRAWS)));
        } else {
            random = new ResumableRandom(seed ^ (recorded * LEGACY_SEED_MIX));
        }
    }

    /** The part clients may see: the seed would give away the run's coming draws. */
    void saveNumber(CompoundTag tag) {
        tag.putInt(TAG_NUMBER, number);
    }

    void loadNumber(CompoundTag tag) {
        number = tag.getInt(TAG_NUMBER);
    }
}
