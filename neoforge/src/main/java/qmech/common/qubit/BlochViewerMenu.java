package qmech.common.qubit;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.MachineMenu;
import qmech.common.network.ButtonMenu;
import qmech.common.registries.QMMenuTypes;

public class BlochViewerMenu extends MachineMenu implements ButtonMenu {

    public static final int BUTTON_CLEAR = 0;
    public static final int WIDTH = 240;
    public static final int HEIGHT = 226;

    @Nullable
    private final BlochViewerBlockEntity viewer;

    public BlochViewerMenu(int containerId, Inventory playerInventory, BlochViewerBlockEntity viewer) {
        super(QMMenuTypes.BLOCH_VIEWER.get(), containerId, viewer);
        this.viewer = viewer;
        addSlots(playerInventory);
    }

    public BlochViewerMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.BLOCH_VIEWER.get(), containerId, BlochViewerBlockEntity.SLOTS, BlochViewerBlockEntity.DATA_COUNT);
        viewer = null;
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        addMachineSlot(BlochViewerBlockEntity.INPUT, 34, 22);
        addMachineSlot(BlochViewerBlockEntity.OUTPUT, 92, 22);
        addPlayerInventory(playerInventory, (WIDTH - 162) / 2, HEIGHT - 82);
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (button == BUTTON_CLEAR && viewer != null) {
            viewer.clear();
        }
    }

    public long counted() {
        return wide(BlochViewerBlockEntity.DATA_COUNTED);
    }

    public long notCounted() {
        return wide(BlochViewerBlockEntity.DATA_NOT_COUNTED);
    }

    private long wide(int low) {
        return ((long) value(low + 1) << 32) | (value(low) & 0xFFFFFFFFL);
    }

    @Nullable
    public Vec3 estimate() {
        if (counted() < 3) {
            return null;
        }
        double scale = BlochViewerBlockEntity.DISPLAY_SCALE;
        return new Vec3(value(BlochViewerBlockEntity.DATA_X) / scale, value(BlochViewerBlockEntity.DATA_Y) / scale,
                value(BlochViewerBlockEntity.DATA_Z) / scale);
    }
}
