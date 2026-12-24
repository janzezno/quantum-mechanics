package qmech.common.beamline;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.level.block.state.BlockState;
import qmech.common.registries.QMBlockEntityTypes;

/** A linear polarizer: passes light along its transmission axis and absorbs the rest. */
public class PolarizerBlockEntity extends OpticalPlateBlockEntity {

    public PolarizerBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.POLARIZER.get(), pos, state);
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new PolarizerMenu(containerId, this);
    }

    public ContainerData menuData() {
        return new SimpleContainerData(1) {
            @Override
            public int get(int index) {
                return AXES.indexOf(axis());
            }
        };
    }
}
