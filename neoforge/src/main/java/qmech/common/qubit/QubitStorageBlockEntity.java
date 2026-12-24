package qmech.common.qubit;

import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.environment.Cryogenics;
import qmech.common.environment.Environments;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineInventory;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.Environment;

/**
 * Keeps up to {@value #SLOT_COUNT} prepared cells. A cell's time outside is charged at the ambient environment when it
 * comes in, its time inside at the interior when it leaves, and every {@value #SAMPLE_INTERVAL} ticks a changed interior
 * settles every cell at the old one, so each stretch is charged where it was spent to within one interval.
 * <p>
 * The interior temperature follows {@link Cryogenics} (Cryocooler cold heads touching the storage) and is saved; a
 * Decoherence Shield keeps out most noise. Neither goes with a cell taken out.
 */
public class QubitStorageBlockEntity extends MachineBlockEntity {

    public static final int SLOT_COUNT = 9;
    public static final int SAMPLE_INTERVAL = 10;
    public static final List<MachineInventory.SlotSpec> SLOTS = Collections.nCopies(SLOT_COUNT,
            MachineInventory.SlotSpec.storage(stack -> stack.is(QMItems.QUBIT_CELL.get()) && stack.has(QMDataComponents.QUBIT_STATE)));

    /** The interior temperature in millikelvin. */
    public static final int DATA_TEMPERATURE = BASE_DATA_COUNT;
    /** T₁ inside, in whole seconds, {@link Integer#MAX_VALUE} for none. */
    public static final int DATA_T1 = BASE_DATA_COUNT + 1;
    /** T₂ inside, in whole seconds, {@link Integer#MAX_VALUE} for none. */
    public static final int DATA_T2 = BASE_DATA_COUNT + 2;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 3;

    private static final String TAG_INTERIOR_TEMPERATURE = "interior_temperature";
    private static final long NOT_YET = Long.MIN_VALUE;

    /**
     * The stack each slot held when the storage last heard of it, by identity: a slot whose stack is not this one has
     * just received a cell from outside.
     */
    private final ItemStack[] admitted = new ItemStack[SLOT_COUNT];
    @Nullable
    private Environment interior;
    private int sampleCooldown;
    /** The interior temperature in K, NaN until it is first sampled (it starts at the ambient temperature). */
    private double interiorTemperature = Double.NaN;
    /** The tick {@link #interiorTemperature} belongs to; {@link #NOT_YET} since loading, so unloaded time doesn't count. */
    private long temperatureTime = NOT_YET;

    public QubitStorageBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.QUBIT_STORAGE.get(), pos, state, 0, 0, 0, SLOTS);
    }

    @Override
    protected boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        if (--sampleCooldown <= 0) {
            sampleCooldown = SAMPLE_INTERVAL;
            sampleInterior(level);
        }
        return false;
    }

    protected Environment interiorEnvironment(ServerLevel level) {
        Environment ambient = Environments.sample(level, worldPosition);
        long now = level.getGameTime();
        double before = interiorTemperature;
        if (Double.isNaN(interiorTemperature)) {
            interiorTemperature = ambient.temperature();
        } else if (temperatureTime != NOT_YET && now > temperatureTime) {
            // Cooled by as many cold heads as now for the whole interval: right to within one sample interval.
            interiorTemperature = Cryogenics.CRYOSTAT.temperatureAfter(interiorTemperature, ambient.temperature(),
                    Cryogenics.coldHeads(level, worldPosition), (now - temperatureTime) / 20.0);
        }
        temperatureTime = now;
        if (Double.compare(before, interiorTemperature) != 0) {
            setChanged();
        }
        return Cryogenics.interior(ambient, interiorTemperature, Cryogenics.isShielded(level, worldPosition));
    }

    public Environment interior() {
        if (interior == null && level instanceof ServerLevel serverLevel) {
            sampleInterior(serverLevel);
        }
        return interior == null ? new Environment(Environments.ROOM_TEMPERATURE, 0, 0) : interior;
    }

    public Decoherence interiorDecoherence() {
        return Environments.decoherence(interior());
    }

    private void sampleInterior(ServerLevel level) {
        Environment sampled = interiorEnvironment(level);
        if (interior != null && !sampled.equals(interior)) {
            Decoherence before = Environments.decoherence(interior);
            for (int slot = 0; slot < SLOT_COUNT; slot++) {
                settle(slot, before, level.getGameTime());
            }
        }
        interior = sampled;
    }

    @Override
    protected void beforeItemRemoved(int slot) {
        if (level instanceof ServerLevel serverLevel) {
            // Catch a change since the last sample before charging the cell's time inside.
            sampleInterior(serverLevel);
            settle(slot, interiorDecoherence(), serverLevel.getGameTime());
        }
    }

    @Override
    protected void onInventoryChanged(int slot) {
        super.onInventoryChanged(slot);
        ItemStack stack = inventory().getStackInSlot(slot);
        if (stack.isEmpty()) {
            admitted[slot] = null;
        } else if (stack != admitted[slot] && level instanceof ServerLevel serverLevel) {
            admitted[slot] = stack;
            settle(slot, Environments.decoherence(serverLevel, worldPosition), serverLevel.getGameTime());
        }
    }

    /** Changes the stack in place, so a reference already handed out (a swap's carried stack) sees it too. */
    private void settle(int slot, Decoherence decoherence, long now) {
        ItemStack stack = inventory().getStackInSlot(slot);
        QubitState state = stack.get(QMDataComponents.QUBIT_STATE);
        if (state == null) {
            return;
        }
        QubitState settled = state.settle(decoherence, now);
        if (!settled.equals(state)) {
            stack.set(QMDataComponents.QUBIT_STATE, settled);
            setChanged();
        }
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_TEMPERATURE -> (int) Math.min(Integer.MAX_VALUE, Math.round(interior().temperature() * 1000));
            case DATA_T1 -> seconds(interiorDecoherence().t1());
            case DATA_T2 -> seconds(interiorDecoherence().t2());
            default -> super.menuValue(index);
        };
    }

    private static int seconds(double seconds) {
        return seconds >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.round(seconds);
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new QubitStorageMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!Double.isNaN(interiorTemperature)) {
            tag.putDouble(TAG_INTERIOR_TEMPERATURE, interiorTemperature);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        double saved = tag.contains(TAG_INTERIOR_TEMPERATURE) ? tag.getDouble(TAG_INTERIOR_TEMPERATURE) : Double.NaN;
        interiorTemperature = saved >= 0 && saved < Double.POSITIVE_INFINITY ? saved : Double.NaN;
        temperatureTime = NOT_YET;
        interior = null;
        // Loaded cells were inside all along: their time since their stamp is charged at the interior when it is
        // first settled.
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = inventory().getStackInSlot(slot);
            admitted[slot] = stack.isEmpty() ? null : stack;
        }
    }
}
