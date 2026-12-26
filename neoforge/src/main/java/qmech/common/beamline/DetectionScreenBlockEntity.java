package qmech.common.beamline;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import qmech.common.network.DetectionScreenHitsPayload;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMSoundEvents;
import qmech.physics.optics.BinnedPattern;
import qmech.physics.optics.HitDistribution;
import qmech.physics.optics.VisibilityEstimate;
import qmech.physics.optics.VisibilityEstimator;
import qmech.physics.sim.ResumableRandom;

/**
 * A Detection Screen and the run it records. A run is one {@link BeamSetup}: a new setup clears the screen and starts a
 * run with a fresh seed. Each hit draws a bin from the Born-rule {@link HitDistribution} and a row uniformly.
 * <p>
 * The histogram and a {@link #BINS} × {@link #ROWS} image (up to 255 hits a pixel) are saved; the simulation is rebuilt
 * from the setup, the seed and the draws made from it. The last run with hits before this one stays as the previous histogram, for the
 * Analyzer. Clients get the image in the update tag and new hits every {@value #SYNC_INTERVAL} ticks, numbered so none
 * counts twice. Columns run left to right as seen from the source.
 */
public class DetectionScreenBlockEntity extends BlockEntity {

    public static final int BINS = 128;
    public static final int ROWS = 128;
    public static final double WIDTH_METRES = 1.0;
    public static final int SYNC_INTERVAL = 5;
    private static final int MAX_PENDING = 256;

    private static final String TAG_SETUP = "setup";
    private static final String TAG_RUN = "run";
    private static final String TAG_HITS = "hits";
    private static final String TAG_SEED = "seed";
    private static final String TAG_HISTOGRAM = "histogram";
    private static final String TAG_IMAGE = "image";
    private static final String TAG_PREVIOUS_HISTOGRAM = "previous_histogram";

    @Nullable
    private BeamSetup setup;
    private int run;
    private long hits;
    private long seed;
    private long draws;
    private final int[] histogram = new int[BINS];
    private final int[] previousHistogram = new int[BINS];
    private final byte[] image = new byte[BINS * ROWS];

    @Nullable
    private BinnedPattern pattern;
    @Nullable
    private HitDistribution distribution;
    @Nullable
    private Long nextSeed;
    private final int[] pending = new int[MAX_PENDING];
    private int pendingCount;
    private long pendingFirstHit;
    @Nullable
    private VisibilityEstimate estimate;
    private long estimateHits = -1;
    private int estimateRun = -1;

    private int imageVersion;

    public DetectionScreenBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.DETECTION_SCREEN.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DetectionScreenBlockEntity screen) {
        if (screen.pendingCount > 0 && level.getGameTime() % SYNC_INTERVAL == 0) {
            screen.flush((ServerLevel) level);
        }
    }

    public void receive(ServerLevel level, BeamSetup beam, int count) {
        if (!beam.equals(setup)) {
            startRun(level, beam);
        }
        prepareSimulation();
        ResumableRandom random = new ResumableRandom(seed, draws);
        for (int i = 0; i < count; i++) {
            int bin = distribution.sample(random);
            int row = random.nextInt(ROWS);
            record(level, bin, row);
        }
        draws = random.position();
        if (count > 0) {
            level.playSound(null, worldPosition, QMSoundEvents.DETECTOR_CLICK.get(), SoundSource.BLOCKS, 1.0F, 0.9F + 0.2F * level.getRandom().nextFloat());
        }
        setChanged();
    }

    public void clear(ServerLevel level) {
        if (setup != null) {
            startRun(level, setup);
        }
    }

    public void seedNextRun(long seed) {
        this.nextSeed = seed;
    }

    private void startRun(ServerLevel level, BeamSetup beam) {
        if (hits > 0) {
            System.arraycopy(histogram, 0, previousHistogram, 0, BINS);
        }
        setup = beam;
        run++;
        hits = 0;
        seed = nextSeed != null ? nextSeed : level.getRandom().nextLong();
        nextSeed = null;
        draws = 0;
        Arrays.fill(histogram, 0);
        Arrays.fill(image, (byte) 0);
        pattern = null;
        distribution = null;
        pendingCount = 0;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    private void prepareSimulation() {
        if (distribution == null && setup != null) {
            pattern = setup.experiment().pattern();
            distribution = HitDistribution.of(pattern.probabilities(setup.experiment().visibility()));
        }
    }

    private void record(ServerLevel level, int bin, int row) {
        int pixel = row * BINS + bin;
        histogram[bin]++;
        addToImage(pixel);
        if (pendingCount == MAX_PENDING) {
            flush(level);
        }
        if (pendingCount == 0) {
            pendingFirstHit = hits;
        }
        pending[pendingCount++] = pixel;
        hits++;
    }

    private void addToImage(int pixel) {
        if (image[pixel] != (byte) 0xFF) {
            image[pixel]++;
        }
    }

    private void flush(ServerLevel level) {
        DetectionScreenHitsPayload payload = new DetectionScreenHitsPayload(worldPosition, run, pendingFirstHit, Arrays.copyOf(pending, pendingCount));
        pendingCount = 0;
        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(worldPosition), payload);
    }

    /** Client side. Hits of an older run, and hits the update tag already carried, are skipped. */
    public void applyHits(int hitRun, long firstHit, int[] pixels) {
        if (hitRun < run) {
            return;
        }
        if (hitRun > run) {
            // The new run's hits arrived before its update tag.
            run = hitRun;
            hits = firstHit;
            Arrays.fill(image, (byte) 0);
        }
        for (int i = (int) Math.max(0, hits - firstHit); i < pixels.length; i++) {
            if (pixels[i] >= 0 && pixels[i] < image.length) {
                addToImage(pixels[i]);
            }
        }
        hits = Math.max(hits, firstHit + pixels.length);
        imageVersion++;
    }

    public VisibilityEstimate estimateVisibility() {
        if (setup == null) {
            return new VisibilityEstimate(Double.NaN, Double.POSITIVE_INFINITY, 0);
        }
        if (estimate == null || estimateHits != hits || estimateRun != run) {
            if (pattern == null) {
                pattern = setup.experiment().pattern();
            }
            estimate = VisibilityEstimator.estimate(pattern, histogram);
            estimateHits = hits;
            estimateRun = run;
        }
        return estimate;
    }

    @Nullable
    public BeamSetup setup() {
        return setup;
    }

    public int run() {
        return run;
    }

    public long hits() {
        return hits;
    }

    public int[] histogram() {
        return histogram.clone();
    }

    /** The last run with hits before this one; all 0 if there was none. Server side only. */
    public int[] previousHistogram() {
        return previousHistogram.clone();
    }

    public byte[] image() {
        return image.clone();
    }

    /** Pixel {@code row × BINS + column}, 0 to 255. */
    public int pixel(int index) {
        return image[index] & 0xFF;
    }

    public int imageVersion() {
        return imageVersion;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeDisplay(tag);
        tag.putLong(TAG_SEED, seed);
        tag.putLong(RunSeeds.TAG_DRAWS, draws);
        tag.putIntArray(TAG_HISTOGRAM, histogram);
        tag.putIntArray(TAG_PREVIOUS_HISTOGRAM, previousHistogram);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_RUN)) {
            run = tag.getInt(TAG_RUN);
            hits = tag.getLong(TAG_HITS);
            setup = tag.contains(TAG_SETUP) ? BeamSetup.load(tag.getCompound(TAG_SETUP)) : null;
            copyInto(tag.getByteArray(TAG_IMAGE), image);
        }
        if (tag.contains(TAG_SEED)) {
            seed = tag.getLong(TAG_SEED);
            draws = tag.getLong(RunSeeds.TAG_DRAWS);
            if (!tag.contains(RunSeeds.TAG_DRAWS)) {
                seed = RunSeeds.legacySeed(seed, hits);
            }
            copyInto(tag.getIntArray(TAG_HISTOGRAM), histogram);
            copyInto(tag.getIntArray(TAG_PREVIOUS_HISTOGRAM), previousHistogram);
        }
        pattern = null;
        distribution = null;
        imageVersion++;
    }

    private void writeDisplay(CompoundTag tag) {
        tag.putInt(TAG_RUN, run);
        tag.putLong(TAG_HITS, hits);
        if (setup != null) {
            tag.put(TAG_SETUP, setup.save());
        }
        tag.putByteArray(TAG_IMAGE, image.clone());
    }

    private static void copyInto(byte[] saved, byte[] target) {
        Arrays.fill(target, (byte) 0);
        System.arraycopy(saved, 0, target, 0, Math.min(saved.length, target.length));
    }

    private static void copyInto(int[] saved, int[] target) {
        Arrays.fill(target, 0);
        System.arraycopy(saved, 0, target, 0, Math.min(saved.length, target.length));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        writeDisplay(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
