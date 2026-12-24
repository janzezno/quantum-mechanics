package qmech.common.energy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.machine.MachineMenu;
import qmech.common.registries.QMMenuTypes;

public class BasicGeneratorMenu extends MachineMenu {

    public static final int FUEL_SLOT_X = 80;
    public static final int FUEL_SLOT_Y = 53;

    public BasicGeneratorMenu(int containerId, Inventory playerInventory, BasicGeneratorBlockEntity generator) {
        super(QMMenuTypes.BASIC_GENERATOR.get(), containerId, generator);
        addSlots(playerInventory);
    }

    public BasicGeneratorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.BASIC_GENERATOR.get(), containerId, BasicGeneratorBlockEntity.SLOTS, BasicGeneratorBlockEntity.DATA_COUNT);
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        addMachineSlot(BasicGeneratorBlockEntity.FUEL_SLOT, FUEL_SLOT_X, FUEL_SLOT_Y);
        addPlayerInventory(playerInventory, 8, 84);
    }

    /** 1 just lit, 0 burnt out. */
    public float burnProgress() {
        int duration = value(BasicGeneratorBlockEntity.DATA_BURN_DURATION);
        return duration > 0 ? Math.clamp((float) value(BasicGeneratorBlockEntity.DATA_BURN_TIME) / duration, 0.0F, 1.0F) : 0.0F;
    }

    public boolean isBurning() {
        return value(BasicGeneratorBlockEntity.DATA_BURN_TIME) > 0;
    }
}
