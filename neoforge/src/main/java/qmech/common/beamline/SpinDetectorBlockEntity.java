package qmech.common.beamline;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.physics.quantum.SternGerlachSequence;
import qmech.physics.quantum.SternGerlachSequence.Outcome;
import qmech.physics.sim.ResumableRandom;

/**
 * A Spin Detector and the Stern–Gerlach run it records. Each atom is simulated from the run's seeded generator
 * ({@link SternGerlachSequence#sendAtom}). A run is one {@link SpinSetup}: new magnets, or Clear, start a run with a
 * fresh seed. Its atoms draw from one stream whose position is saved, so a loaded run carries on with exactly the atoms
 * it would have had.
 */
public class SpinDetectorBlockEntity extends BlockEntity implements MenuProvider {

    /** The most magnets fit between an oven and its detector; the menu has room for this many. */
    public static final int MAX_MAGNETS = Beamline.MAX_LENGTH - 1;

    /** The run's magnet count plus one, or 0 before the first atom. */
    public static final int DATA_MAGNET_COUNT = 0;
    /** Each outcome's count as two values, low half first, in {@link Outcome} order. */
    public static final int DATA_COUNTS = 1;
    /** Each magnet's {@link MagnetSetting#menuValue()}, in order from the oven. */
    public static final int DATA_MAGNETS = DATA_COUNTS + 2 * Outcome.values().length;
    public static final int DATA_COUNT = DATA_MAGNETS + MAX_MAGNETS;


    private static final String TAG_SETUP = "setup";
    private static final String TAG_RUN = "run";
    private static final String TAG_SEED = "seed";
    private static final String TAG_COUNTS = "counts";

    @Nullable
    private SpinSetup setup;
    private int run;
    private long seed;
    private long draws;
    private final long[] counts = new long[Outcome.values().length];
    @Nullable
    private SternGerlachSequence sequence;
    @Nullable
    private Long nextSeed;
    private final ContainerData menuData = new MenuData();

    public SpinDetectorBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.SPIN_DETECTOR.get(), pos, state);
    }

    public void receive(ServerLevel level, SpinSetup magnets, int atoms) {
        if (!magnets.equals(setup)) {
            startRun(level, magnets);
        }
        if (sequence == null) {
            sequence = setup.sequence();
        }
        ResumableRandom random = new ResumableRandom(seed, draws);
        for (int i = 0; i < atoms; i++) {
            counts[sequence.sendAtom(random).ordinal()]++;
        }
        draws = random.position();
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

    private void startRun(ServerLevel level, SpinSetup magnets) {
        setup = magnets;
        run++;
        seed = nextSeed != null ? nextSeed : level.getRandom().nextLong();
        nextSeed = null;
        draws = 0;
        Arrays.fill(counts, 0);
        sequence = null;
        setChanged();
    }

    @Nullable
    public SpinSetup setup() {
        return setup;
    }

    public int run() {
        return run;
    }

    public long count(Outcome outcome) {
        return counts[outcome.ordinal()];
    }

    /** Every atom sent this run, stopped ones included. */
    public long emitted() {
        long total = 0;
        for (long count : counts) {
            total += count;
        }
        return total;
    }

    public ContainerData menuData() {
        return menuData;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new SpinDetectorMenu(containerId, this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (setup != null) {
            tag.put(TAG_SETUP, setup.save());
        }
        tag.putInt(TAG_RUN, run);
        tag.putLong(TAG_SEED, seed);
        tag.putLong(RunSeeds.TAG_DRAWS, draws);
        tag.putLongArray(TAG_COUNTS, counts);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        setup = tag.contains(TAG_SETUP) ? SpinSetup.load(tag.get(TAG_SETUP)) : null;
        run = tag.getInt(TAG_RUN);
        seed = tag.getLong(TAG_SEED);
        long[] saved = tag.getLongArray(TAG_COUNTS);
        Arrays.fill(counts, 0);
        if (setup != null && saved.length == counts.length && Arrays.stream(saved).allMatch(count -> count >= 0)) {
            System.arraycopy(saved, 0, counts, 0, counts.length);
        } else if (saved.length > 0 && Arrays.stream(saved).anyMatch(count -> count != 0)) {
            QuantumMechanics.LOGGER.warn("Clearing a Spin Detector with an impossible saved run {}", tag);
        }
        draws = tag.getLong(RunSeeds.TAG_DRAWS);
        if (!tag.contains(RunSeeds.TAG_DRAWS)) {
            seed = RunSeeds.legacySeed(seed, emitted());
        }
        sequence = null;
    }

    private final class MenuData implements ContainerData {

        @Override
        public int get(int index) {
            if (index == DATA_MAGNET_COUNT) {
                return setup != null ? setup.magnets().size() + 1 : 0;
            }
            if (index >= DATA_COUNTS && index < DATA_MAGNETS) {
                long count = counts[(index - DATA_COUNTS) / 2];
                return (index - DATA_COUNTS) % 2 == 0 ? (int) count : (int) (count >>> 32);
            }
            int magnet = index - DATA_MAGNETS;
            if (setup != null && magnet >= 0 && magnet < setup.magnets().size()) {
                return setup.magnets().get(magnet).menuValue();
            }
            return 0;
        }

        @Override
        public void set(int index, int value) {
            // Server side: read from the detector, never written by the menu.
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    }
}
