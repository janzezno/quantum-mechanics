package qmech.common.beamline;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.MachineMenu;
import qmech.common.network.ButtonMenu;

public class BeamSourceMenu extends MachineMenu implements ButtonMenu {

    public static final int BUTTON_SETTING_DOWN = 0;
    public static final int BUTTON_SETTING_UP = 1;

    private final BeamParticle particle;
    @Nullable
    private final BeamSourceBlockEntity source;

    public BeamSourceMenu(MenuType<?> type, int containerId, BeamSourceBlockEntity source) {
        super(type, containerId, source);
        this.particle = source.particle();
        this.source = source;
    }

    public BeamSourceMenu(MenuType<?> type, int containerId, BeamParticle particle) {
        super(type, containerId, List.of(), BeamSourceBlockEntity.DATA_COUNT);
        this.particle = particle;
        this.source = null;
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (source == null) {
            return;
        }
        switch (button) {
            case BUTTON_SETTING_DOWN -> source.stepSetting(-1);
            case BUTTON_SETTING_UP -> source.stepSetting(1);
            default -> {
            }
        }
    }

    public BeamParticle particle() {
        return particle;
    }

    public int setting() {
        return settingScale().value(value(BeamSourceBlockEntity.DATA_SETTING));
    }

    public SettingScale settingScale() {
        return particle == BeamParticle.PHOTON ? LaserEmitterBlockEntity.WAVELENGTHS : ElectronGunBlockEntity.ENERGIES;
    }

    public BeamStatus status() {
        return BeamStatus.byId(value(BeamSourceBlockEntity.DATA_STATUS));
    }

    public int distance() {
        return value(BeamSourceBlockEntity.DATA_DISTANCE);
    }
}
