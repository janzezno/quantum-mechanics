package qmech.common.qubit;

import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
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
import qmech.physics.quantum.BlochVector;

/**
 * Measures one axis per cell, cycling X, Y, Z on fresh preparations only: a used cell still collapses but counts for no
 * axis. Clear starts a new run.
 */
public class BlochViewerBlockEntity extends QubitMachineBlockEntity {

    public static final int ENERGY_PER_CELL = 50;
    public static final List<MachineInventory.SlotSpec> SLOTS = PREPARED_SLOTS;

    public static final int DATA_COUNTED = BASE_DATA_COUNT;
    public static final int DATA_NOT_COUNTED = DATA_COUNTED + 2;
    public static final int DATA_X = DATA_NOT_COUNTED + 2;
    public static final int DATA_Y = DATA_X + 1;
    public static final int DATA_Z = DATA_Y + 1;
    public static final int DATA_COUNT = DATA_Z + 1;

    static final double DISPLAY_SCALE = 10_000;
    private static final int SYNC_TICKS = 5;
    private static final QubitBasis[] CYCLE = {QubitBasis.X, QubitBasis.Y, QubitBasis.Z};
    private static final String TAG_SEED = "seed";
    private static final String TAG_COUNTED = "counted";
    private static final String TAG_NOT_COUNTED = "not_counted";
    private static final String TAG_ONES = "ones";
    private static final String TAG_HOLOGRAM = "hologram";

    private final long[] ones = new long[CYCLE.length];
    private long counted;
    private long notCounted;
    private long seed;
    @Nullable
    private Long nextSeed;
    @Nullable
    private BlochVector estimate;

    public BlochViewerBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.BLOCH_VIEWER.get(), pos, state, SLOTS, ENERGY_PER_CELL);
    }

    public void seedNextRun(long seed) {
        nextSeed = seed;
    }

    @Override
    protected SoundEvent completionSound() {
        return QMSoundEvents.MEASUREMENT.get();
    }

    @Override
    protected QubitState process(ServerLevel level, ItemStack cell) {
        QubitState state = cell.get(QMDataComponents.QUBIT_STATE);
        cell.remove(QMDataComponents.PAIR_TAG);
        if (counted == 0 && notCounted == 0) {
            seed = nextSeed != null ? nextSeed : level.getRandom().nextLong();
            nextSeed = null;
        }
        int axis = (int) (counted % CYCLE.length);
        Qubits.Measurement measurement = Qubits.measure(level.getServer(), state, CYCLE[axis].physics(), QubitState.draw(seed, counted + notCounted));
        if (state.measured()) {
            notCounted++;
        } else {
            ones[axis] += measurement.outcome();
            counted++;
            updateEstimate();
            // Scheduled ticks coalesce a burst and deliver its last sample even if the input goes idle.
            if (estimate != null) {
                level.scheduleTick(worldPosition, getBlockState().getBlock(), SYNC_TICKS);
            }
        }
        return measurement.state();
    }

    private long samples(int axis) {
        return counted / CYCLE.length + (axis < counted % CYCLE.length ? 1 : 0);
    }

    private void updateEstimate() {
        estimate = counted < CYCLE.length ? null : BlochVector.fromMeasurements(
                samples(0) - ones[0], ones[0], samples(1) - ones[1], ones[1], samples(2) - ones[2], ones[2]);
    }

    void syncHologram() {
        syncToClients();
    }

    public void clear() {
        counted = 0;
        notCounted = 0;
        Arrays.fill(ones, 0);
        estimate = null;
        setChanged();
        syncHologram();
    }

    public long counted() {
        return counted;
    }

    public long notCounted() {
        return notCounted;
    }

    /** The estimate is absent until every axis has a sample. The centre is a valid estimate. */
    @Nullable
    public BlochVector estimate() {
        return estimate;
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_COUNTED -> (int) counted;
            case DATA_COUNTED + 1 -> (int) (counted >>> 32);
            case DATA_NOT_COUNTED -> (int) notCounted;
            case DATA_NOT_COUNTED + 1 -> (int) (notCounted >>> 32);
            case DATA_X -> estimate == null ? 0 : (int) (estimate.x() * DISPLAY_SCALE);
            case DATA_Y -> estimate == null ? 0 : (int) (estimate.y() * DISPLAY_SCALE);
            case DATA_Z -> estimate == null ? 0 : (int) (estimate.z() * DISPLAY_SCALE);
            default -> super.menuValue(index);
        };
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new BlochViewerMenu(containerId, playerInventory, this);
    }

    @Override
    protected void writeClientData(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeClientData(tag, registries);
        if (estimate != null) {
            tag.put(TAG_HOLOGRAM, QubitState.VECTOR_CODEC.encodeStart(NbtOps.INSTANCE, estimate).getOrThrow());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong(TAG_SEED, seed);
        tag.putLong(TAG_COUNTED, counted);
        tag.putLong(TAG_NOT_COUNTED, notCounted);
        tag.putLongArray(TAG_ONES, ones);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(TAG_COUNTED) && !tag.contains(TAG_ONES)) {
            estimate = tag.contains(TAG_HOLOGRAM) ? QubitState.VECTOR_CODEC.parse(NbtOps.INSTANCE, tag.get(TAG_HOLOGRAM)).result().orElse(null) : null;
            return;
        }
        seed = tag.getLong(TAG_SEED);
        counted = tag.getLong(TAG_COUNTED);
        notCounted = tag.getLong(TAG_NOT_COUNTED);
        long[] saved = tag.getLongArray(TAG_ONES);
        if (tag.contains(TAG_SEED) && validCounts(saved)) {
            System.arraycopy(saved, 0, ones, 0, ones.length);
        } else {
            QuantumMechanics.LOGGER.warn("Discarding invalid Bloch Viewer counts at {}", worldPosition);
            counted = 0;
            notCounted = 0;
            Arrays.fill(ones, 0);
        }
        updateEstimate();
    }

    private boolean validCounts(long[] saved) {
        if (saved.length != ones.length || counted < 0 || notCounted < 0 || counted >= Long.MAX_VALUE - notCounted) {
            return false;
        }
        for (int axis = 0; axis < saved.length; axis++) {
            if (saved[axis] < 0 || saved[axis] > samples(axis)) {
                return false;
            }
        }
        return true;
    }
}
