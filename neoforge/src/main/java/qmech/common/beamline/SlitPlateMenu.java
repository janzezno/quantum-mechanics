package qmech.common.beamline;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMMenuTypes;

public class SlitPlateMenu extends BeamlineComponentMenu {

    public static final int BUTTON_TOGGLE_SLITS = 0;
    public static final int BUTTON_WIDTH_DOWN = 1;
    public static final int BUTTON_WIDTH_UP = 2;
    public static final int BUTTON_SEPARATION_DOWN = 3;
    public static final int BUTTON_SEPARATION_UP = 4;

    @Nullable
    private final SlitPlateBlockEntity plate;

    public SlitPlateMenu(int containerId, SlitPlateBlockEntity plate) {
        super(QMMenuTypes.SLIT_PLATE.get(), containerId, plate, plate.menuData());
        this.plate = plate;
    }

    public SlitPlateMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.SLIT_PLATE.get(), containerId, SlitPlateBlockEntity.DATA_COUNT);
        this.plate = null;
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (plate == null) {
            return;
        }
        switch (button) {
            case BUTTON_TOGGLE_SLITS -> plate.toggleSlitCount();
            case BUTTON_WIDTH_DOWN -> plate.stepWidth(-1);
            case BUTTON_WIDTH_UP -> plate.stepWidth(1);
            case BUTTON_SEPARATION_DOWN -> plate.stepSeparation(-1);
            case BUTTON_SEPARATION_UP -> plate.stepSeparation(1);
            default -> {
            }
        }
    }

    public int slitCount() {
        return value(SlitPlateBlockEntity.DATA_SLITS);
    }

    public int widthNm() {
        return SlitPlateBlockEntity.WIDTHS.value(value(SlitPlateBlockEntity.DATA_WIDTH));
    }

    public int separationNm() {
        return SlitPlateBlockEntity.SEPARATIONS.value(value(SlitPlateBlockEntity.DATA_SEPARATION));
    }
}
