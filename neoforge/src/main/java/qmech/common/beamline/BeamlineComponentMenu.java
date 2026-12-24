package qmech.common.beamline;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.WideContainerData;
import qmech.common.network.ButtonMenu;

/**
 * The settings menu of a passive beamline component: no slots, a few small numbers synced through menu data (indices
 * into {@link SettingScale}s), and buttons that change them on the server.
 */
public abstract class BeamlineComponentMenu extends AbstractContainerMenu implements ButtonMenu {

    @Nullable
    private final BlockEntity component;
    private final ContainerData data;

    protected BeamlineComponentMenu(MenuType<?> type, int containerId, BlockEntity component, ContainerData data) {
        this(type, containerId, component, data, false);
    }

    protected BeamlineComponentMenu(MenuType<?> type, int containerId, int dataCount) {
        this(type, containerId, null, new SimpleContainerData(dataCount), false);
    }

    /** Use wide slots for counters that exceed the signed short carried by a vanilla menu update. */
    protected BeamlineComponentMenu(MenuType<?> type, int containerId, @Nullable BlockEntity component, ContainerData data, boolean wide) {
        super(type, containerId);
        this.component = component;
        this.data = data;
        addDataSlots(wide ? new WideContainerData(data) : data);
    }

    public int value(int index) {
        return data.get(index);
    }

    @Override
    public boolean stillValid(Player player) {
        return component == null || Container.stillValidBlockEntity(component, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
