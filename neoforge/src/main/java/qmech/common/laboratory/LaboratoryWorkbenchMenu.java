package qmech.common.laboratory;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.machine.MachineMenu;
import qmech.common.registries.QMMenuTypes;

/** JEI's transfer button fills the inputs by the slot numbers below. */
public class LaboratoryWorkbenchMenu extends MachineMenu {

    public static final int INPUT_X = 30;
    public static final int INPUT_Y = 17;
    public static final int OUTPUT_X = 124;
    public static final int OUTPUT_Y = 35;

    /** The menu slot of the workbench's first input slot; the inputs follow in order, then the output. */
    public static final int FIRST_INPUT_SLOT = 0;
    public static final int FIRST_PLAYER_SLOT = LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT + 1;

    public LaboratoryWorkbenchMenu(int containerId, Inventory playerInventory, LaboratoryWorkbenchBlockEntity workbench) {
        super(QMMenuTypes.LABORATORY_WORKBENCH.get(), containerId, workbench);
        addSlots(playerInventory);
    }

    public LaboratoryWorkbenchMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.LABORATORY_WORKBENCH.get(), containerId, LaboratoryWorkbenchBlockEntity.SLOTS, LaboratoryWorkbenchBlockEntity.DATA_COUNT);
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        for (int slot = 0; slot < LaboratoryWorkbenchBlockEntity.INPUT_SLOTS; slot++) {
            addMachineSlot(slot, INPUT_X + (slot % 3) * 18, INPUT_Y + (slot / 3) * 18);
        }
        addMachineSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, OUTPUT_X, OUTPUT_Y);
        addPlayerInventory(playerInventory, 8, 84);
    }

    public float craftProgress() {
        int time = value(LaboratoryWorkbenchBlockEntity.DATA_TIME);
        return time > 0 ? Math.clamp((float) value(LaboratoryWorkbenchBlockEntity.DATA_PROGRESS) / time, 0.0F, 1.0F) : 0.0F;
    }
}
