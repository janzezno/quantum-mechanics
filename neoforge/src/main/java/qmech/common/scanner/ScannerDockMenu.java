package qmech.common.scanner;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.machine.MachineMenu;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMMenuTypes;

/** The scanner sits between its prepared input and its empty shells. Its synced slot already carries the counts. */
public class ScannerDockMenu extends MachineMenu {

    public static final int INPUT_X = 26;
    public static final int SCANNER_X = 80;
    public static final int OUTPUT_X = 134;
    public static final int SLOT_Y = 27;

    public ScannerDockMenu(int containerId, Inventory playerInventory, ScannerDockBlockEntity dock) {
        super(QMMenuTypes.SCANNER_DOCK.get(), containerId, dock);
        addSlots(playerInventory);
    }

    public ScannerDockMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.SCANNER_DOCK.get(), containerId, ScannerDockBlockEntity.SLOTS, ScannerDockBlockEntity.DATA_COUNT);
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        addMachineSlot(ScannerDockBlockEntity.INPUT, INPUT_X, SLOT_Y);
        addMachineSlot(ScannerDockBlockEntity.SCANNER, SCANNER_X, SLOT_Y);
        addMachineSlot(ScannerDockBlockEntity.OUTPUT, OUTPUT_X, SLOT_Y);
        addPlayerInventory(playerInventory, 8, 84);
    }

    /** In K. */
    public double temperature() {
        return value(ScannerDockBlockEntity.DATA_TEMPERATURE) / 1000.0;
    }

    /** In seconds, infinite for none. */
    public double t2() {
        int seconds = value(ScannerDockBlockEntity.DATA_T2);
        return seconds == Integer.MAX_VALUE ? Double.POSITIVE_INFINITY : seconds;
    }

    public boolean hasScanner() {
        return getSlot(ScannerDockBlockEntity.SCANNER).hasItem();
    }

    public ProbeMagazine magazine() {
        return getSlot(ScannerDockBlockEntity.SCANNER).getItem().getOrDefault(QMDataComponents.PROBE_MAGAZINE, ProbeMagazine.EMPTY);
    }
}
