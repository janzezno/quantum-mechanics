package qmech.common.qubit;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import qmech.common.environment.Cryogenics;
import qmech.common.registries.QMBlockEntityTypes;

/**
 * A passive enclosure cooled by the Cryocooler cold heads touching it ({@link Cryogenics}) and shielded by a Decoherence
 * Shield touching it.
 */
public class QubitStorageBlockEntity extends QubitEnclosureBlockEntity {

    public QubitStorageBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.QUBIT_STORAGE.get(), pos, state, 0, 0);
    }

    @Override
    protected double temperatureAfter(ServerLevel level, double temperature, double ambient, double seconds) {
        return Cryogenics.CRYOSTAT.temperatureAfter(temperature, ambient, Cryogenics.coldHeads(level, worldPosition), seconds);
    }

    @Override
    protected boolean isShielded(ServerLevel level) {
        return Cryogenics.isShielded(level, worldPosition);
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new QubitStorageMenu(containerId, playerInventory, this);
    }
}
