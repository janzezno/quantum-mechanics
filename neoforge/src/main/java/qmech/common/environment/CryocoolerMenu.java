package qmech.common.environment;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.machine.MachineMenu;
import qmech.common.registries.QMMenuTypes;

public class CryocoolerMenu extends MachineMenu {

    public CryocoolerMenu(int containerId, Inventory playerInventory, CryocoolerBlockEntity cooler) {
        super(QMMenuTypes.CRYOCOOLER.get(), containerId, cooler);
        addPlayerInventory(playerInventory, 8, 84);
    }

    public CryocoolerMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.CRYOCOOLER.get(), containerId, List.of(), CryocoolerBlockEntity.DATA_COUNT);
        addPlayerInventory(playerInventory, 8, 84);
    }

    public int status() {
        return value(CryocoolerBlockEntity.DATA_STATUS);
    }

    public int load() {
        return value(CryocoolerBlockEntity.DATA_LOAD);
    }

    /** In K; NaN with nothing to cool. */
    public double temperature() {
        int value = value(CryocoolerBlockEntity.DATA_TEMPERATURE);
        return value < 0 ? Double.NaN : value / 1000.0;
    }
}
