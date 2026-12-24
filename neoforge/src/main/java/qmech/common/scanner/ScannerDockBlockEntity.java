package qmech.common.scanner;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineInventory.SlotSpec;
import qmech.common.qubit.QubitCellItem;
import qmech.common.qubit.QubitState;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;

/**
 * Exchanges cells in a docked scanner. The dock only moves cells, so it needs no FE and leaves their clocks alone.
 * As with hand loading, the scanner settles the states where they are eventually used.
 */
public class ScannerDockBlockEntity extends MachineBlockEntity {

    public static final int INPUT = 0;
    public static final int SCANNER = 1;
    public static final int OUTPUT = 2;
    public static final List<SlotSpec> SLOTS = List.of(
            SlotSpec.input(stack -> stack.is(QMItems.QUBIT_CELL.get()) && stack.has(QMDataComponents.QUBIT_STATE)),
            SlotSpec.playerOnly(stack -> stack.is(QMItems.QUANTUM_SCANNER.get())),
            SlotSpec.output());

    public ScannerDockBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.SCANNER_DOCK.get(), pos, state, 0, 0, 0, SLOTS);
    }

    @Override
    @Nullable
    public SoundEvent runningSound() {
        return null;
    }

    @Override
    protected boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        ItemStack scanner = inventory().getStackInSlot(SCANNER);
        if (!mayWork || scanner.getCount() != 1 || !inventory().isItemValid(SCANNER, scanner)) {
            return false;
        }
        ProbeMagazine magazine = scanner.getOrDefault(QMDataComponents.PROBE_MAGAZINE, ProbeMagazine.EMPTY);
        // Shells must leave even without a prepared input. They may be the generator's only supply of cells.
        int returned = returnShells(magazine.spent());
        int spent = magazine.spent() - returned;
        List<QubitState> prepared = magazine.prepared();
        ItemStack cell = inventory().getStackInSlot(INPUT);
        if (prepared.size() + spent < ProbeMagazine.CAPACITY && cell.getCount() == 1 && inventory().isItemValid(INPUT, cell)) {
            prepared = new ArrayList<>(prepared);
            prepared.add(cell.get(QMDataComponents.QUBIT_STATE));
            inventory().setStackInSlot(INPUT, ItemStack.EMPTY);
        } else if (returned == 0) {
            return false;
        }
        // Replace the stack through the inventory so the menu and the next save see the new magazine.
        ItemStack updated = scanner.copy();
        updated.set(QMDataComponents.PROBE_MAGAZINE, new ProbeMagazine(prepared, spent));
        inventory().setStackInSlot(SCANNER, updated);
        return true;
    }

    private int returnShells(int spent) {
        if (spent == 0 || inventory().getStackInSlot(OUTPUT).getCount() >= QubitCellItem.EMPTY_STACK) {
            return 0;
        }
        int offered = Math.min(spent, QubitCellItem.EMPTY_STACK);
        ItemStack rest = inventory().insertOutput(OUTPUT, new ItemStack(QMItems.QUBIT_CELL.get(), offered), false);
        return offered - rest.getCount();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ScannerDockMenu(containerId, playerInventory, this);
    }
}
