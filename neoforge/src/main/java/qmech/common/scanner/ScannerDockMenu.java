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
    public static final int SLOT_Y = 30;

    public ScannerDockMenu(int containerId, Inventory playerInventory, ScannerDockBlockEntity dock) {
        super(QMMenuTypes.SCANNER_DOCK.get(), containerId, dock);
        addSlots(playerInventory);
    }

    public ScannerDockMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.SCANNER_DOCK.get(), containerId, ScannerDockBlockEntity.SLOTS, ScannerDockBlockEntity.BASE_DATA_COUNT);
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        addMachineSlot(ScannerDockBlockEntity.INPUT, INPUT_X, SLOT_Y);
        addMachineSlot(ScannerDockBlockEntity.SCANNER, SCANNER_X, SLOT_Y);
        addMachineSlot(ScannerDockBlockEntity.OUTPUT, OUTPUT_X, SLOT_Y);
        addPlayerInventory(playerInventory, 8, 84);
    }

    public boolean hasScanner() {
        return getSlot(ScannerDockBlockEntity.SCANNER).hasItem();
    }

    public ProbeMagazine magazine() {
        return getSlot(ScannerDockBlockEntity.SCANNER).getItem().getOrDefault(QMDataComponents.PROBE_MAGAZINE, ProbeMagazine.EMPTY);
    }
}
