package qmech.common.beamline;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMMenuTypes;

public class PhaseShifterMenu extends BeamlineComponentMenu {

    public static final int BUTTON_DOWN = 0;
    public static final int BUTTON_UP = 1;

    @Nullable
    private final PhaseShifterBlockEntity plate;

    public PhaseShifterMenu(int containerId, PhaseShifterBlockEntity plate) {
        super(QMMenuTypes.PHASE_SHIFTER.get(), containerId, plate, plate.menuData());
        this.plate = plate;
    }

    public PhaseShifterMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.PHASE_SHIFTER.get(), containerId, 1);
        this.plate = null;
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (plate != null && (button == BUTTON_UP || button == BUTTON_DOWN)) {
            plate.stepPhase(button == BUTTON_UP ? 1 : -1);
        }
    }

    public int phase() {
        return PhaseShifterBlockEntity.PHASES.value(value(0));
    }
}
