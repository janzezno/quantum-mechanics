package qmech.common.beamline;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMMenuTypes;

public class WhichPathDetectorMenu extends BeamlineComponentMenu {

    public static final int BUTTON_STRENGTH_DOWN = 0;
    public static final int BUTTON_STRENGTH_UP = 1;

    @Nullable
    private final WhichPathDetectorBlockEntity detector;

    public WhichPathDetectorMenu(int containerId, WhichPathDetectorBlockEntity detector) {
        super(QMMenuTypes.WHICH_PATH_DETECTOR.get(), containerId, detector, detector.menuData());
        this.detector = detector;
    }

    public WhichPathDetectorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.WHICH_PATH_DETECTOR.get(), containerId, WhichPathDetectorBlockEntity.DATA_COUNT);
        this.detector = null;
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (detector == null) {
            return;
        }
        switch (button) {
            case BUTTON_STRENGTH_DOWN -> detector.stepStrength(-1);
            case BUTTON_STRENGTH_UP -> detector.stepStrength(1);
            default -> {
            }
        }
    }

    public int strength() {
        return WhichPathDetectorBlockEntity.STRENGTHS.value(value(WhichPathDetectorBlockEntity.DATA_STRENGTH));
    }
}
