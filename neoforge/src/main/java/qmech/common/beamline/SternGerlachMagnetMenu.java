package qmech.common.beamline;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMMenuTypes;

public class SternGerlachMagnetMenu extends BeamlineComponentMenu {

    public static final int BUTTON_ANGLE_DOWN = 0;
    public static final int BUTTON_ANGLE_UP = 1;
    public static final int BUTTON_PORT = 2;

    @Nullable
    private final SternGerlachMagnetBlockEntity magnet;

    public SternGerlachMagnetMenu(int containerId, SternGerlachMagnetBlockEntity magnet) {
        super(QMMenuTypes.STERN_GERLACH_MAGNET.get(), containerId, magnet, magnet.menuData());
        this.magnet = magnet;
    }

    public SternGerlachMagnetMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.STERN_GERLACH_MAGNET.get(), containerId, SternGerlachMagnetBlockEntity.DATA_COUNT);
        this.magnet = null;
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (magnet == null) {
            return;
        }
        switch (button) {
            case BUTTON_ANGLE_DOWN -> magnet.stepAngle(-1);
            case BUTTON_ANGLE_UP -> magnet.stepAngle(1);
            case BUTTON_PORT -> magnet.cyclePort();
            default -> {
            }
        }
    }

    public int angle() {
        return SternGerlachMagnetBlockEntity.ANGLES.value(value(SternGerlachMagnetBlockEntity.DATA_ANGLE));
    }

    public MagnetPort port() {
        return MagnetPort.byId(value(SternGerlachMagnetBlockEntity.DATA_PORT));
    }
}
