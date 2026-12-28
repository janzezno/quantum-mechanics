package qmech.common.qubit;

import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.machine.MachineInventory;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMSoundEvents;

/**
 * Measures each prepared cell in its basis by the Born rule; the cell leaves in its outcome's eigenstate, marked as
 * measured. A run is one basis and counts only cells not measured since their preparation. It is saved, and its n-th draw
 * depends on the run's seed and n alone, so a loaded run carries on with the outcomes it would have had. A comparator
 * reads {@value #SIGNAL_ONE} after outcome 1, else 0; the chamber emits no signal itself.
 */
public class MeasurementChamberBlockEntity extends QubitMachineBlockEntity {

    public static final int ENERGY_PER_CELL = 50;
    public static final int SIGNAL_ONE = 15;
    public static final List<MachineInventory.SlotSpec> SLOTS = PREPARED_SLOTS;

    public static final int DATA_BASIS = BASE_DATA_COUNT;
    /** The run's last outcome plus one, or 0 before its first measurement. */
    public static final int DATA_LAST_OUTCOME = BASE_DATA_COUNT + 1;
    /** Counted outcome 0, counted outcome 1, then not counted, each as two values, low half first. */
    public static final int DATA_COUNTS = BASE_DATA_COUNT + 2;
    public static final int DATA_COUNT = DATA_COUNTS + 6;

    public static final int NO_OUTCOME = -1;

    private static final int NOT_COUNTED = 2;

    private static final String TAG_BASIS = "basis";
    private static final String TAG_RUN = "run";
    private static final String TAG_SEED = "seed";
    private static final String TAG_COUNTS = "counts";
    private static final String TAG_LAST_OUTCOME = "last_outcome";

    private QubitBasis basis = QubitBasis.Z;
    private int run;
    private long seed;
    /** Counted outcomes 0 and 1, then the measurements not counted. */
    private final long[] counts = new long[3];
    private int lastOutcome = NO_OUTCOME;
    @Nullable
    private Long nextSeed;

    public MeasurementChamberBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.MEASUREMENT_CHAMBER.get(), pos, state, SLOTS, ENERGY_PER_CELL);
    }

    @Override
    protected SoundEvent completionSound() {
        return QMSoundEvents.MEASUREMENT.get();
    }

    @Override
    protected QubitState process(ServerLevel level, ItemStack cell) {
        QubitState state = cell.get(QMDataComponents.QUBIT_STATE);
        cell.remove(QMDataComponents.PAIR_TAG);
        if (run == 0) {
            startRun();
        }
        Qubits.Measurement measurement = Qubits.measure(level.getServer(), state, basis.physics(), QubitState.draw(seed, measurements()));
        counts[state.measured() ? NOT_COUNTED : measurement.outcome()]++;
        setLastOutcome(measurement.outcome());
        return measurement.state();
    }

    /** Another basis starts a new run. */
    public void selectBasis(QubitBasis basis) {
        if (this.basis != basis) {
            this.basis = basis;
            startRun();
        }
    }

    public void clear() {
        startRun();
    }

    public void seedNextRun(long seed) {
        this.nextSeed = seed;
    }

    private void startRun() {
        run++;
        seed = nextSeed != null ? nextSeed : level != null ? level.getRandom().nextLong() : 0;
        nextSeed = null;
        Arrays.fill(counts, 0);
        setLastOutcome(NO_OUTCOME);
        setChanged();
    }

    private void setLastOutcome(int outcome) {
        int signal = redstoneSignal();
        lastOutcome = outcome;
        setChanged();
        if (redstoneSignal() != signal && level != null) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    public QubitBasis basis() {
        return basis;
    }

    /** Goes up by one with every new run; 0 before the first. */
    public int run() {
        return run;
    }

    public long count(int outcome) {
        if (outcome != 0 && outcome != 1) {
            throw new IllegalArgumentException("A qubit measurement has outcome 0 or 1, not " + outcome);
        }
        return counts[outcome];
    }

    /** Measurements of already-measured cells, which the run doesn't count. */
    public long notCounted() {
        return counts[NOT_COUNTED];
    }

    public long measurements() {
        return counts[0] + counts[1] + counts[NOT_COUNTED];
    }

    /** {@link #NO_OUTCOME} before the run's first measurement. */
    public int lastOutcome() {
        return lastOutcome;
    }

    public int redstoneSignal() {
        return lastOutcome == 1 ? SIGNAL_ONE : 0;
    }

    @Override
    protected int menuValue(int index) {
        if (index >= DATA_COUNTS && index < DATA_COUNT) {
            long count = counts[(index - DATA_COUNTS) / 2];
            return (index - DATA_COUNTS) % 2 == 0 ? (int) count : (int) (count >>> 32);
        }
        return switch (index) {
            case DATA_BASIS -> basis.ordinal();
            case DATA_LAST_OUTCOME -> lastOutcome + 1;
            default -> super.menuValue(index);
        };
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new MeasurementChamberMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString(TAG_BASIS, basis.getSerializedName());
        tag.putInt(TAG_RUN, run);
        tag.putLong(TAG_SEED, seed);
        tag.putLongArray(TAG_COUNTS, counts);
        tag.putInt(TAG_LAST_OUTCOME, lastOutcome);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        basis = QubitBasis.bySerializedName(tag.getString(TAG_BASIS));
        run = tag.getInt(TAG_RUN);
        seed = tag.getLong(TAG_SEED);
        long[] saved = tag.getLongArray(TAG_COUNTS);
        int savedOutcome = tag.contains(TAG_LAST_OUTCOME) ? tag.getInt(TAG_LAST_OUTCOME) : NO_OUTCOME;
        Arrays.fill(counts, 0);
        lastOutcome = NO_OUTCOME;
        if (saved.length == counts.length && Arrays.stream(saved).allMatch(count -> count >= 0) && savedOutcome >= NO_OUTCOME && savedOutcome <= 1) {
            System.arraycopy(saved, 0, counts, 0, counts.length);
            lastOutcome = savedOutcome;
        } else if (saved.length > 0 || savedOutcome != NO_OUTCOME) {
            QuantumMechanics.LOGGER.warn("Clearing a Measurement Chamber with an impossible saved run {}", tag);
        }
    }
}
