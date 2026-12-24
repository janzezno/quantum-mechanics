package qmech.common.beamline;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.machine.WideContainerData;
import qmech.common.network.ButtonMenu;
import qmech.common.registries.QMMenuTypes;
import qmech.common.research.ResearchDataItem;
import qmech.common.research.SternGerlachResult;
import qmech.physics.quantum.SternGerlachSequence.Outcome;

/** The Spin Detector's counter. The magnets are synced too, so the client judges the run against research as the server does. */
public class SpinDetectorMenu extends AbstractContainerMenu implements ButtonMenu {

    public static final int BUTTON_CLEAR = 0;
    public static final int BUTTON_RECORD = 1;

    @Nullable
    private final SpinDetectorBlockEntity detector;
    private final ContainerData data;

    public SpinDetectorMenu(int containerId, SpinDetectorBlockEntity detector) {
        this(containerId, detector, detector.menuData());
    }

    public SpinDetectorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, null, new SimpleContainerData(SpinDetectorBlockEntity.DATA_COUNT));
    }

    private SpinDetectorMenu(int containerId, @Nullable SpinDetectorBlockEntity detector, ContainerData data) {
        super(QMMenuTypes.SPIN_DETECTOR.get(), containerId);
        checkContainerDataCount(data, SpinDetectorBlockEntity.DATA_COUNT);
        this.detector = detector;
        this.data = data;
        // Counts pass 32,767 within minutes; vanilla menu data carries 16 bits.
        addDataSlots(new WideContainerData(data));
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (detector == null) {
            return;
        }
        switch (button) {
            case BUTTON_CLEAR -> {
                if (detector.getLevel() instanceof ServerLevel level) {
                    detector.clear(level);
                }
            }
            case BUTTON_RECORD -> record(player, detector);
            default -> {
            }
        }
    }

    private static void record(ServerPlayer player, SpinDetectorBlockEntity detector) {
        SternGerlachResult result = SternGerlachResult.of(detector);
        if (result == null || result.emitted() == 0) {
            return;
        }
        ResearchDataItem.giveTo(player, result);
        player.displayClientMessage(QMLang.RECORDED_ATOMS.translate(result.emitted()), true);
    }

    @Nullable
    public List<MagnetSetting> magnets() {
        int count = data.get(SpinDetectorBlockEntity.DATA_MAGNET_COUNT) - 1;
        if (count < 0) {
            return null;
        }
        List<MagnetSetting> magnets = new ArrayList<>(count);
        for (int i = 0; i < Math.min(count, SpinDetectorBlockEntity.MAX_MAGNETS); i++) {
            magnets.add(MagnetSetting.fromMenuValue(data.get(SpinDetectorBlockEntity.DATA_MAGNETS + i)));
        }
        return magnets;
    }

    public long count(Outcome outcome) {
        int low = SpinDetectorBlockEntity.DATA_COUNTS + 2 * outcome.ordinal();
        return ((long) data.get(low + 1) << 32) | (data.get(low) & 0xFFFFFFFFL);
    }

    @Nullable
    public SternGerlachResult result() {
        List<MagnetSetting> magnets = magnets();
        if (magnets == null) {
            return null;
        }
        long emitted = 0;
        for (Outcome outcome : Outcome.values()) {
            emitted += count(outcome);
        }
        return new SternGerlachResult(magnets, emitted, count(Outcome.UP), count(Outcome.DOWN), count(Outcome.UNSPLIT));
    }

    @Override
    public boolean stillValid(Player player) {
        return detector == null || Container.stillValidBlockEntity(detector, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
