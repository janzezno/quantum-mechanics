package qmech.common.beamline;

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
import qmech.common.research.PhotoelectricResult;
import qmech.common.research.ResearchDataItem;

public class PhotoelectricCellMenu extends AbstractContainerMenu implements ButtonMenu {

    public static final int BUTTON_DISCHARGE = 0;
    public static final int BUTTON_RECORD = 1;

    @Nullable
    private final PhotoelectricCellBlockEntity cell;
    private final ContainerData data;

    public PhotoelectricCellMenu(int containerId, PhotoelectricCellBlockEntity cell) {
        this(containerId, cell, cell.menuData());
    }

    public PhotoelectricCellMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, null, new SimpleContainerData(PhotoelectricCellBlockEntity.DATA_COUNT));
    }

    private PhotoelectricCellMenu(int containerId, @Nullable PhotoelectricCellBlockEntity cell, ContainerData data) {
        super(QMMenuTypes.PHOTOELECTRIC_CELL.get(), containerId);
        checkContainerDataCount(data, PhotoelectricCellBlockEntity.DATA_COUNT);
        this.cell = cell;
        this.data = data;
        // Counts pass 32,767 within seconds; vanilla menu data carries 16 bits.
        addDataSlots(new WideContainerData(data));
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (cell == null) {
            return;
        }
        switch (button) {
            case BUTTON_DISCHARGE -> {
                if (cell.getLevel() instanceof ServerLevel level) {
                    cell.discharge(level);
                }
            }
            case BUTTON_RECORD -> record(player, cell);
            default -> {
            }
        }
    }

    private static void record(ServerPlayer player, PhotoelectricCellBlockEntity cell) {
        PhotoelectricResult result = PhotoelectricResult.of(cell);
        if (result == null || result.photons() == 0) {
            return;
        }
        ResearchDataItem.giveTo(player, result);
        player.displayClientMessage(QMLang.RECORDED_PHOTONS.translate(result.photons()), true);
    }

    @Nullable
    public LightSetup light() {
        int filter = data.get(PhotoelectricCellBlockEntity.DATA_FILTER);
        return filter > 0 ? new LightSetup(LightFilter.byId(filter - 1), data.get(PhotoelectricCellBlockEntity.DATA_INTENSITY)) : null;
    }

    /** The run as Record would give it, with the menu's voltage, to the microvolt. */
    @Nullable
    public PhotoelectricResult result() {
        LightSetup light = light();
        return light == null ? null : new PhotoelectricResult(light.filter(), light.intensity(), photons(), electrons(), voltage());
    }

    public long photons() {
        return wide(PhotoelectricCellBlockEntity.DATA_PHOTONS_LOW, PhotoelectricCellBlockEntity.DATA_PHOTONS_HIGH);
    }

    public long electrons() {
        return wide(PhotoelectricCellBlockEntity.DATA_ELECTRONS_LOW, PhotoelectricCellBlockEntity.DATA_ELECTRONS_HIGH);
    }

    /** In volts, to the microvolt. */
    public double voltage() {
        return data.get(PhotoelectricCellBlockEntity.DATA_MICROVOLTS) / 1e6;
    }

    private long wide(int low, int high) {
        return ((long) data.get(high) << 32) | (data.get(low) & 0xFFFFFFFFL);
    }

    @Override
    public boolean stillValid(Player player) {
        return cell == null || Container.stillValidBlockEntity(cell, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
