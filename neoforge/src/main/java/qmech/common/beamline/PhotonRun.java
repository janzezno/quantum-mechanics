package qmech.common.beamline;

import java.util.Arrays;
import java.util.SplittableRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;
import qmech.physics.optics.HitDistribution;

/**
 * One laser owns the counts for all its outputs. The final bin is absorption, so a single draw accounts
 * for each photon even when later experiments introduce filters. The layout, seed and counts persist, together with
 * the apparatus's which-path marking and eraser, which follow from the layout.
 */
final class PhotonRun {

    private static final long SEED_MIX = 0x9E3779B97F4A7C15L;
    private static final String TAG_LAYOUT = "layout";
    private static final String TAG_DETECTORS = "detectors";
    private static final String TAG_SEED = "seed";
    private static final String TAG_COUNTS = "counts";
    private static final String TAG_DISTINGUISHABILITY = "distinguishability";
    private static final String TAG_ERASER = "eraser";

    private final long[] layout;
    private final long[] detectors;
    private final long[] counts;
    private final double distinguishability;
    private final boolean eraser;
    private long seed;
    private long emitted;

    PhotonRun(long[] layout, long[] detectors, long seed, double distinguishability, boolean eraser) {
        this.layout = layout;
        this.detectors = detectors;
        this.seed = seed;
        this.distinguishability = distinguishability;
        this.eraser = eraser;
        counts = new long[detectors.length + 1];
    }

    boolean matches(long[] layout, long[] detectors) {
        return Arrays.equals(this.layout, layout) && Arrays.equals(this.detectors, detectors);
    }

    void clear(long seed) {
        this.seed = seed;
        emitted = 0;
        Arrays.fill(counts, 0);
    }

    void emit(HitDistribution distribution) {
        // Index each draw so a restart resumes exactly, without replaying the run.
        counts[distribution.sample(new SplittableRandom(seed ^ (emitted * SEED_MIX)))]++;
        emitted++;
    }

    long emitted() {
        return emitted;
    }

    int port(BlockPos pos) {
        for (int i = 0; i < detectors.length; i++) {
            if (detectors[i] == pos.asLong()) {
                return i;
            }
        }
        return -1;
    }

    long hits(int port) {
        return counts[port];
    }

    /** Photons no detector counted: the distribution's last bin. */
    long absorbed() {
        return counts[detectors.length];
    }

    int outputs() {
        return detectors.length;
    }

    int wavelengthNm() {
        return (int) layout[0];
    }

    int splitters() {
        return Interferometer.splitters(layout);
    }

    double distinguishability() {
        return distinguishability;
    }

    boolean eraser() {
        return eraser;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLongArray(TAG_LAYOUT, layout);
        tag.putLongArray(TAG_DETECTORS, detectors);
        tag.putLong(TAG_SEED, seed);
        tag.putLongArray(TAG_COUNTS, counts.clone());
        tag.putDouble(TAG_DISTINGUISHABILITY, distinguishability);
        tag.putBoolean(TAG_ERASER, eraser);
        return tag;
    }

    @Nullable
    static PhotonRun load(CompoundTag tag) {
        long[] layout = tag.getLongArray(TAG_LAYOUT);
        long[] detectors = tag.getLongArray(TAG_DETECTORS);
        long[] counts = tag.getLongArray(TAG_COUNTS);
        if (layout.length < 3 || layout.length > 1 + 2 * Interferometer.MAX_CELLS || layout.length % 2 == 0
                || detectors.length < 1 || detectors.length > Interferometer.MAX_OUTPUTS || counts.length != detectors.length + 1
                || !tag.contains(TAG_SEED, Tag.TAG_LONG)) {
            return null;
        }
        double distinguishability = tag.getDouble(TAG_DISTINGUISHABILITY);
        if (!(distinguishability >= 0 && distinguishability <= 1)) {
            return null;
        }
        PhotonRun run = new PhotonRun(layout, detectors, tag.getLong(TAG_SEED), distinguishability, tag.getBoolean(TAG_ERASER));
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] < 0 || counts[i] >= Long.MAX_VALUE - run.emitted) {
                return null;
            }
            run.counts[i] = counts[i];
            run.emitted += counts[i];
        }
        return run;
    }
}
