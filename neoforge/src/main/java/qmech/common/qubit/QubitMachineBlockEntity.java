package qmech.common.qubit;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.environment.Environments;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineInventory;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;

/**
 * A machine that acts on one cell or cartridge per tick, moving it from input to output with only its quantum state changed. The
 * state is first {@link QubitState#settle settled} to now in the environment here, so time spent in a chest is charged
 * where the cell is next read.
 */
public abstract class QubitMachineBlockEntity extends MachineBlockEntity {

    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int CAPACITY = 10_000;
    public static final int MAX_RECEIVE = 200;

    /** For machines that measure one qubit at a time, so no cartridges. */
    protected static final List<MachineInventory.SlotSpec> PREPARED_SLOTS = List.of(
            MachineInventory.SlotSpec.input(stack -> stack.is(QMItems.QUBIT_CELL.get()) && stack.has(QMDataComponents.QUBIT_STATE)),
            MachineInventory.SlotSpec.output());

    private final int energyPerCell;

    protected QubitMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, List<MachineInventory.SlotSpec> slots, int energyPerCell) {
        super(type, pos, state, CAPACITY, MAX_RECEIVE, 0, slots);
        this.energyPerCell = energyPerCell;
    }

    @Override
    protected final boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        if (!mayWork || !inventory().getStackInSlot(OUTPUT).isEmpty()) {
            return false;
        }
        ItemStack input = inventory().getStackInSlot(INPUT);
        QubitState qubit = input.get(QMDataComponents.QUBIT_STATE);
        // Empty cells stack, and the machine takes one of them. Loaded inventories can bypass the slot filter, so a
        // stack carrying a single state is refused rather than split.
        if (!(input.getItem() instanceof QubitCellItem item) || qubit != null && input.getCount() != 1 || !inventory().isItemValid(INPUT, input)) {
            return false;
        }
        int cost = energyPerCell * item.cells();
        if (energy().getEnergyStored() < cost) {
            return false;
        }
        ItemStack cell = input.copyWithCount(1);
        if (qubit != null) {
            cell.set(QMDataComponents.QUBIT_STATE, Qubits.settle(level.getServer(), qubit, Environments.decoherence(level, pos), level.getGameTime()));
        }
        QubitState result = process(level, cell);
        SoundEvent sound = completionSound();
        if (sound != null) {
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        inventory().setStackInSlot(INPUT, input.copyWithCount(input.getCount() - 1));
        cell.set(QMDataComponents.QUBIT_STATE, result);
        inventory().setStackInSlot(OUTPUT, cell);
        energy().consume(cost);
        return true;
    }

    /** The input cell's new state, already settled. Called only when the operation completes. */
    protected abstract QubitState process(ServerLevel level, ItemStack cell);

    @Nullable
    protected SoundEvent completionSound() {
        return null;
    }
}
