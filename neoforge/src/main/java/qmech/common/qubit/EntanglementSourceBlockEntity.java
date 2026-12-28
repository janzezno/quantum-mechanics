package qmech.common.qubit;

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
import qmech.common.environment.CryostatLink;
import qmech.common.environment.DilutionRefrigeratorBlockEntity;
import qmech.common.environment.Environments;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineInventory;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.physics.quantum.BellState;
import qmech.physics.thermal.ThermalCoupler;

/**
 * Entangles two empty cells as Φ+ through a coupler at the inside temperature of the running refrigerator it is part of.
 * It has no FE buffer of its own and draws on the refrigerator's.
 */
public class EntanglementSourceBlockEntity extends MachineBlockEntity implements CryostatLink {

    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int CELLS_PER_PAIR = 2;
    public static final int ENERGY_PER_TICK = 50;
    public static final int TICKS_PER_PAIR = 40;
    public static final BellState PAIR = BellState.PHI_PLUS;
    public static final List<MachineInventory.SlotSpec> SLOTS = List.of(
            MachineInventory.SlotSpec.input(stack -> stack.is(QMItems.QUBIT_CELL.get()) && !stack.has(QMDataComponents.QUBIT_STATE)),
            MachineInventory.SlotSpec.output());

    public static final int DATA_STATUS = BASE_DATA_COUNT;
    public static final int DATA_PROGRESS = BASE_DATA_COUNT + 1;
    /** The refrigerator's inside temperature in µK, -1 while the source has none. */
    public static final int DATA_TEMPERATURE = BASE_DATA_COUNT + 2;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 3;

    public static final int STATUS_UNLINKED = 0;
    public static final int STATUS_STOPPED = 1;
    public static final int STATUS_NO_CELLS = 2;
    public static final int STATUS_ENTANGLING = 3;
    public static final int STATUS_FULL = 4;
    public static final int STATUS_OUTPUT_FULL = 5;
    public static final int STATUS_NO_POWER = 6;
    public static final int STATUS_PAUSED = 7;

    private static final String TAG_PROGRESS = "progress";

    @Nullable
    private BlockPos controller;
    private int progress;
    private int status = STATUS_UNLINKED;
    private double temperature = Double.NaN;

    public EntanglementSourceBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.ENTANGLEMENT_SOURCE.get(), pos, state, 0, 0, 0, SLOTS);
    }

    @Override
    protected boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        DilutionRefrigeratorBlockEntity refrigerator = refrigerator();
        if (refrigerator == null) {
            status = STATUS_UNLINKED;
            temperature = Double.NaN;
            return false;
        }
        // The last sample, at most one interval old: while the refrigerator runs it only cools, so this errs warm.
        temperature = refrigerator.interior().temperature();
        if (!refrigerator.isRunning()) {
            status = STATUS_STOPPED;
            return false;
        }
        status = readyStatus(level, refrigerator, mayWork);
        if (status != STATUS_ENTANGLING) {
            return false;
        }
        ItemStack input = inventory().getStackInSlot(INPUT);
        refrigerator.energy().consume(ENERGY_PER_TICK);
        if (++progress < TICKS_PER_PAIR) {
            return true;
        }
        QubitState pair = Qubits.sharedPair(level.getServer(), ThermalCoupler.pair(PAIR, Environments.QUBIT_FREQUENCY, temperature), level.getGameTime());
        if (pair == null) {
            progress = TICKS_PER_PAIR - 1;
            status = STATUS_FULL;
            return false;
        }
        progress = 0;
        inventory().setStackInSlot(INPUT, input.copyWithCount(input.getCount() - CELLS_PER_PAIR));
        inventory().setStackInSlot(OUTPUT, QubitCellItem.pairOf(pair));
        return true;
    }

    private int readyStatus(ServerLevel level, DilutionRefrigeratorBlockEntity refrigerator, boolean mayWork) {
        if (!mayWork) {
            return STATUS_PAUSED;
        }
        if (!inventory().getStackInSlot(OUTPUT).isEmpty()) {
            return STATUS_OUTPUT_FULL;
        }
        ItemStack input = inventory().getStackInSlot(INPUT);
        if (input.getCount() < CELLS_PER_PAIR || !inventory().isItemValid(INPUT, input)) {
            return STATUS_NO_CELLS;
        }
        if (!refrigerator.canSpare(ENERGY_PER_TICK)) {
            return STATUS_NO_POWER;
        }
        return PairSavedData.get(level.getServer()).isFull() ? STATUS_FULL : STATUS_ENTANGLING;
    }

    @Override
    public void link(@Nullable BlockPos controller) {
        this.controller = controller;
    }

    @Override
    @Nullable
    public BlockPos controller() {
        return controller;
    }

    @Nullable
    private DilutionRefrigeratorBlockEntity refrigerator() {
        if (controller == null || level == null || !level.isLoaded(controller)) {
            return null;
        }
        return level.getBlockEntity(controller) instanceof DilutionRefrigeratorBlockEntity refrigerator && refrigerator.isFormed() ? refrigerator : null;
    }

    public int progress() {
        return progress;
    }

    public int status() {
        return status;
    }

    /** In K, NaN while the source belongs to no refrigerator. */
    public double temperature() {
        return temperature;
    }

    /** The share of a pair made now that is entangled, 0 to 1; NaN while the source belongs to no refrigerator. */
    public double visibility() {
        return Double.isNaN(temperature) ? Double.NaN : ThermalCoupler.visibility(Environments.QUBIT_FREQUENCY, temperature);
    }

    /** The energy bar shows the refrigerator's buffer. */
    @Override
    protected int menuValue(int index) {
        DilutionRefrigeratorBlockEntity refrigerator = refrigerator();
        return switch (index) {
            case DATA_ENERGY -> refrigerator == null ? 0 : refrigerator.energy().getEnergyStored();
            case DATA_CAPACITY -> refrigerator == null ? 0 : refrigerator.energy().getMaxEnergyStored();
            case DATA_STATUS -> status;
            case DATA_PROGRESS -> progress;
            case DATA_TEMPERATURE -> Double.isNaN(temperature) ? -1 : (int) Math.min(Integer.MAX_VALUE, Math.round(temperature * 1e6));
            default -> super.menuValue(index);
        };
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new EntanglementSourceMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_PROGRESS, progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        progress = Math.clamp(tag.getInt(TAG_PROGRESS), 0, TICKS_PER_PAIR);
    }
}
