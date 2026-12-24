package qmech.common.qubit;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.machine.MachineMenu;
import qmech.common.registries.QMMenuTypes;

public class QubitStorageMenu extends MachineMenu {

    public static final int SLOTS_X = 26;
    public static final int SLOTS_Y = 17;

    public QubitStorageMenu(int containerId, Inventory playerInventory, QubitStorageBlockEntity storage) {
        super(QMMenuTypes.QUBIT_STORAGE.get(), containerId, storage);
        addSlots(playerInventory);
    }

    public QubitStorageMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.QUBIT_STORAGE.get(), containerId, QubitStorageBlockEntity.SLOTS, QubitStorageBlockEntity.DATA_COUNT);
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        for (int slot = 0; slot < QubitStorageBlockEntity.SLOT_COUNT; slot++) {
            addMachineSlot(slot, SLOTS_X + 18 * (slot % 3), SLOTS_Y + 18 * (slot / 3));
        }
        addPlayerInventory(playerInventory, 8, 84);
    }

    /** In K. */
    public double temperature() {
        return value(QubitStorageBlockEntity.DATA_TEMPERATURE) / 1000.0;
    }

    /** In seconds, infinite for none. */
    public double t1() {
        return seconds(QubitStorageBlockEntity.DATA_T1);
    }

    /** In seconds, infinite for none. */
    public double t2() {
        return seconds(QubitStorageBlockEntity.DATA_T2);
    }

    private double seconds(int index) {
        int value = value(index);
        return value == Integer.MAX_VALUE ? Double.POSITIVE_INFINITY : value;
    }
}
