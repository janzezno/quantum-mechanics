package qmech.common.beamline;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMMenuTypes;

public class PolarizerMenu extends BeamlineComponentMenu {

    public static final int BUTTON_DOWN = 0;
    public static final int BUTTON_UP = 1;

    @Nullable
    private final PolarizerBlockEntity polarizer;

    public PolarizerMenu(int containerId, PolarizerBlockEntity polarizer) {
        super(QMMenuTypes.POLARIZER.get(), containerId, polarizer, polarizer.menuData());
        this.polarizer = polarizer;
    }

    public PolarizerMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.POLARIZER.get(), containerId, 1);
        this.polarizer = null;
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (polarizer != null && (button == BUTTON_UP || button == BUTTON_DOWN)) {
            polarizer.stepAxis(button == BUTTON_UP ? 1 : -1);
        }
    }

    public int axis() {
        return OpticalPlateBlockEntity.AXES.value(value(0));
    }
}
