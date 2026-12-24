package qmech.common.materials;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.machine.MachineMenu;
import qmech.common.registries.QMMenuTypes;

/** JEI's transfer button fills the two inputs by the slot numbers below. */
public class MineralDigesterMenu extends MachineMenu {

    public static final int INPUT_X = 52;
    public static final int OUTPUT_X = 112;
    public static final int TOP_Y = 25;
    public static final int BOTTOM_Y = 47;

    /** The menu slot of the mineral; the canister follows. */
    public static final int FIRST_INPUT_SLOT = MineralDigesterBlockEntity.MINERAL_SLOT;
    public static final int INPUT_SLOTS = 2;
    public static final int FIRST_PLAYER_SLOT = MineralDigesterBlockEntity.SLOTS.size();

    public MineralDigesterMenu(int containerId, Inventory playerInventory, MineralDigesterBlockEntity digester) {
        super(QMMenuTypes.MINERAL_DIGESTER.get(), containerId, digester);
        addSlots(playerInventory);
    }

    public MineralDigesterMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.MINERAL_DIGESTER.get(), containerId, MineralDigesterBlockEntity.SLOTS, MineralDigesterBlockEntity.DATA_COUNT);
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        addMachineSlot(MineralDigesterBlockEntity.MINERAL_SLOT, INPUT_X, TOP_Y);
        addMachineSlot(MineralDigesterBlockEntity.CANISTER_SLOT, INPUT_X, BOTTOM_Y);
        addMachineSlot(MineralDigesterBlockEntity.RESULT_SLOT, OUTPUT_X, TOP_Y);
        addMachineSlot(MineralDigesterBlockEntity.BYPRODUCT_SLOT, OUTPUT_X, BOTTOM_Y);
        addPlayerInventory(playerInventory, 8, 84);
    }

    public float craftProgress() {
        int time = value(MineralDigesterBlockEntity.DATA_TIME);
        return time > 0 ? Math.clamp((float) value(MineralDigesterBlockEntity.DATA_PROGRESS) / time, 0.0F, 1.0F) : 0.0F;
    }
}
