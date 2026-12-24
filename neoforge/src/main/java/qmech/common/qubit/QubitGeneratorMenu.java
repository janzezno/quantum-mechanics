package qmech.common.qubit;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.machine.MachineMenu;
import qmech.common.registries.QMMenuTypes;

public class QubitGeneratorMenu extends MachineMenu {

    public QubitGeneratorMenu(int containerId, Inventory playerInventory, QubitGeneratorBlockEntity generator) {
        super(QMMenuTypes.QUBIT_GENERATOR.get(), containerId, generator);
        addSlots(playerInventory);
    }

    public QubitGeneratorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.QUBIT_GENERATOR.get(), containerId, QubitGeneratorBlockEntity.SLOTS, QubitGeneratorBlockEntity.BASE_DATA_COUNT);
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        addMachineSlot(QubitGeneratorBlockEntity.INPUT, 52, 34);
        addMachineSlot(QubitGeneratorBlockEntity.OUTPUT, 124, 34);
        addPlayerInventory(playerInventory, 8, 84);
    }
}
