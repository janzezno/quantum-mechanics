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
import qmech.common.machine.MachineInventory.SlotSpec;
import qmech.common.qubit.QubitCellItem;
import qmech.common.qubit.QubitEnclosureBlockEntity;
import qmech.common.qubit.QubitState;
import qmech.common.qubit.Qubits;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.physics.quantum.Decoherence;

/**
 * Exchanges cells in a docked scanner, whose magazine sits in an interior that Cryocoolers and a Decoherence Shield keep
 * as they do a Qubit Storage's. A queued cell is still outside. The dock itself needs no FE.
 */
public class ScannerDockBlockEntity extends QubitEnclosureBlockEntity {

    public static final int INPUT = 0;
    public static final int SCANNER = 1;
    public static final int OUTPUT = 2;
    public static final List<SlotSpec> SLOTS = List.of(
            SlotSpec.input(stack -> stack.is(QMItems.QUBIT_CELL.get()) && stack.has(QMDataComponents.QUBIT_STATE)),
            SlotSpec.playerOnly(stack -> stack.is(QMItems.QUANTUM_SCANNER.get())),
            SlotSpec.output());

    public ScannerDockBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.SCANNER_DOCK.get(), pos, state, 0, 0, SLOTS);
    }

    @Override
    @Nullable
    public SoundEvent runningSound() {
        return null;
    }

    @Override
    protected boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        super.tickMachine(level, pos, state, mayWork);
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
            // Charge the loaded cells at the interior before the new one, whose time so far was outside, joins them.
            inventory().prepareRemoval(SCANNER);
            prepared = new ArrayList<>(scanner.getOrDefault(QMDataComponents.PROBE_MAGAZINE, ProbeMagazine.EMPTY).prepared());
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

    @Override
    protected void settle(int slot, Decoherence decoherence, long now) {
        ItemStack scanner = inventory().getStackInSlot(slot);
        ProbeMagazine magazine = slot == SCANNER ? scanner.get(QMDataComponents.PROBE_MAGAZINE) : null;
        if (magazine == null || magazine.prepared().isEmpty() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        List<QubitState> settled = new ArrayList<>(magazine.prepared().size());
        for (QubitState cell : magazine.prepared()) {
            settled.add(Qubits.settle(serverLevel.getServer(), cell, decoherence, now));
        }
        if (!settled.equals(magazine.prepared())) {
            scanner.set(QMDataComponents.PROBE_MAGAZINE, new ProbeMagazine(settled, magazine.spent()));
            setChanged();
        }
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
