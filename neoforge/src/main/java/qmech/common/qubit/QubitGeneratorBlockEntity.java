package qmech.common.qubit;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import qmech.common.machine.MachineInventory;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.physics.quantum.MeasurementBasis;

/** Prepares |0⟩, discarding any previous state; the cell counts as unmeasured and its clock starts now. */
public class QubitGeneratorBlockEntity extends QubitMachineBlockEntity {

    public static final int ENERGY_PER_CELL = 100;
    public static final List<MachineInventory.SlotSpec> SLOTS = List.of(
            MachineInventory.SlotSpec.input(stack -> stack.is(QMItems.QUBIT_CELL.get())),
            MachineInventory.SlotSpec.output());

    public QubitGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.QUBIT_GENERATOR.get(), pos, state, SLOTS, ENERGY_PER_CELL);
    }

    @Override
    protected QubitState process(ServerLevel level, ItemStack cell) {
        Qubits.discard(level.getServer(), cell.get(QMDataComponents.QUBIT_STATE));
        cell.remove(QMDataComponents.PAIR_TAG);
        return QubitState.prepared(MeasurementBasis.Z.eigenstate(0), level.getGameTime());
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new QubitGeneratorMenu(containerId, playerInventory, this);
    }
}
