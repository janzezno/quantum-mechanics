package qmech.common.beamline;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMMenuTypes;

public class WavePlateMenu extends BeamlineComponentMenu {

    public static final int BUTTON_DOWN = 0;
    public static final int BUTTON_UP = 1;
    public static final int BUTTON_RETARDANCE = 2;

    @Nullable
    private final WavePlateBlockEntity plate;

    public WavePlateMenu(int containerId, WavePlateBlockEntity plate) {
        super(QMMenuTypes.WAVE_PLATE.get(), containerId, plate, plate.menuData());
        this.plate = plate;
    }

    public WavePlateMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.WAVE_PLATE.get(), containerId, 2);
        this.plate = null;
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (plate == null) {
            return;
        }
        switch (button) {
            case BUTTON_DOWN -> plate.stepAxis(-1);
            case BUTTON_UP -> plate.stepAxis(1);
            case BUTTON_RETARDANCE -> plate.toggleRetardance();
            default -> {
            }
        }
    }

    public int axis() {
        return OpticalPlateBlockEntity.AXES.value(value(WavePlateBlockEntity.DATA_AXIS));
    }

    public boolean halfWave() {
        return value(WavePlateBlockEntity.DATA_HALF_WAVE) != 0;
    }
}
