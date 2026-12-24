package qmech.common.beamline;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.SimpleContainerData;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.registries.QMMenuTypes;
import qmech.common.research.InterferometerResult;
import qmech.common.research.ResearchDataItem;

/** One port's counts and the whole apparatus, so the client judges the port against research as the server does. */
public class SinglePhotonDetectorMenu extends BeamlineComponentMenu {

    public static final int BUTTON_CLEAR = 0;
    public static final int BUTTON_RECORD = 1;

    @Nullable
    private final SinglePhotonDetectorBlockEntity detector;

    public SinglePhotonDetectorMenu(int containerId, SinglePhotonDetectorBlockEntity detector) {
        super(QMMenuTypes.SINGLE_PHOTON_DETECTOR.get(), containerId, detector, detector.menuData(), true);
        this.detector = detector;
    }

    public SinglePhotonDetectorMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.SINGLE_PHOTON_DETECTOR.get(), containerId, null, new SimpleContainerData(SinglePhotonDetectorBlockEntity.DATA_COUNT), true);
        this.detector = null;
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (detector == null) {
            return;
        }
        switch (button) {
            case BUTTON_CLEAR -> detector.clear();
            case BUTTON_RECORD -> record(player, detector);
            default -> {
            }
        }
    }

    private static void record(ServerPlayer player, SinglePhotonDetectorBlockEntity detector) {
        InterferometerResult result = InterferometerResult.of(detector);
        if (result == null || result.emitted() == 0) {
            return;
        }
        ResearchDataItem.giveTo(player, result);
        player.displayClientMessage(QMLang.RECORDED_PHOTONS.translate(result.emitted()), true);
    }

    public long hits() {
        return count(SinglePhotonDetectorBlockEntity.DATA_HITS);
    }

    public long emitted() {
        return count(SinglePhotonDetectorBlockEntity.DATA_EMITTED);
    }

    @Nullable
    public InterferometerResult result() {
        int outputs = value(SinglePhotonDetectorBlockEntity.DATA_OUTPUTS);
        if (outputs <= 0) {
            return null;
        }
        return new InterferometerResult(value(SinglePhotonDetectorBlockEntity.DATA_WAVELENGTH), value(SinglePhotonDetectorBlockEntity.DATA_SPLITTERS),
                outputs, emitted(), hits(), count(SinglePhotonDetectorBlockEntity.DATA_ABSORBED),
                Double.longBitsToDouble(count(SinglePhotonDetectorBlockEntity.DATA_DISTINGUISHABILITY)),
                value(SinglePhotonDetectorBlockEntity.DATA_ERASER) != 0);
    }

    private long count(int low) {
        return ((long) value(low + 1) << 32) | (value(low) & 0xFFFFFFFFL);
    }
}
