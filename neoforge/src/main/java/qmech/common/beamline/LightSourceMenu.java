package qmech.common.beamline;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.MachineMenu;
import qmech.common.network.ButtonMenu;
import qmech.common.registries.QMMenuTypes;

public class LightSourceMenu extends MachineMenu implements ButtonMenu {

    public static final int BUTTON_FILTER_DOWN = 0;
    public static final int BUTTON_FILTER_UP = 1;
    public static final int BUTTON_INTENSITY_DOWN = 2;
    public static final int BUTTON_INTENSITY_UP = 3;

    @Nullable
    private final LightSourceBlockEntity source;

    public LightSourceMenu(int containerId, LightSourceBlockEntity source) {
        super(QMMenuTypes.LIGHT_SOURCE.get(), containerId, source);
        this.source = source;
    }

    public LightSourceMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.LIGHT_SOURCE.get(), containerId, List.of(), LightSourceBlockEntity.DATA_COUNT);
        this.source = null;
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (source == null) {
            return;
        }
        switch (button) {
            case BUTTON_FILTER_DOWN -> source.stepFilter(-1);
            case BUTTON_FILTER_UP -> source.stepFilter(1);
            case BUTTON_INTENSITY_DOWN -> source.stepIntensity(-1);
            case BUTTON_INTENSITY_UP -> source.stepIntensity(1);
            default -> {
            }
        }
    }

    public LightFilter filter() {
        return LightFilter.byId(value(LightSourceBlockEntity.DATA_FILTER));
    }

    public int intensity() {
        return LightSourceBlockEntity.INTENSITIES.value(value(LightSourceBlockEntity.DATA_INTENSITY));
    }

    public BeamStatus status() {
        return BeamStatus.byId(value(LightSourceBlockEntity.DATA_STATUS));
    }

    public int distance() {
        return value(LightSourceBlockEntity.DATA_DISTANCE);
    }
}
