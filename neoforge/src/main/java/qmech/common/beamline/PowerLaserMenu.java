package qmech.common.beamline;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.MachineMenu;
import qmech.common.network.ButtonMenu;
import qmech.common.registries.QMMenuTypes;

public class PowerLaserMenu extends MachineMenu implements ButtonMenu {

    public static final int BUTTON_WAVELENGTH_DOWN = 0;
    public static final int BUTTON_WAVELENGTH_UP = 1;

    @Nullable
    private final PowerLaserBlockEntity laser;

    public PowerLaserMenu(int containerId, PowerLaserBlockEntity laser) {
        super(QMMenuTypes.POWER_LASER.get(), containerId, laser);
        this.laser = laser;
    }

    public PowerLaserMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.POWER_LASER.get(), containerId, List.of(), PowerLaserBlockEntity.DATA_COUNT);
        this.laser = null;
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (laser == null) {
            return;
        }
        switch (button) {
            case BUTTON_WAVELENGTH_DOWN -> laser.stepWavelength(-1);
            case BUTTON_WAVELENGTH_UP -> laser.stepWavelength(1);
            default -> {
            }
        }
    }

    public int wavelengthNm() {
        return PowerLaserBlockEntity.WAVELENGTHS.value(value(PowerLaserBlockEntity.DATA_WAVELENGTH));
    }

    public BeamStatus status() {
        return BeamStatus.byId(value(PowerLaserBlockEntity.DATA_STATUS));
    }

    public int draw() {
        return value(PowerLaserBlockEntity.DATA_DRAW);
    }

    /** In FE per tick; 0 when the laser isn't lasing. */
    public double light() {
        BeamStatus status = status();
        return status == BeamStatus.OFF || status == BeamStatus.BELOW_THRESHOLD ? 0 : draw() * PowerLaserBlockEntity.WALL_PLUG_EFFICIENCY;
    }

    public int distance() {
        return value(PowerLaserBlockEntity.DATA_DISTANCE);
    }
}
