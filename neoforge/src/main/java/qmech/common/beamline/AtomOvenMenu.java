package qmech.common.beamline;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.machine.MachineMenu;
import qmech.common.registries.QMMenuTypes;

public class AtomOvenMenu extends MachineMenu {

    public AtomOvenMenu(int containerId, AtomOvenBlockEntity oven) {
        super(QMMenuTypes.ATOM_OVEN.get(), containerId, oven);
    }

    public AtomOvenMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.ATOM_OVEN.get(), containerId, List.of(), AtomOvenBlockEntity.DATA_COUNT);
    }

    public BeamStatus status() {
        return BeamStatus.byId(value(AtomOvenBlockEntity.DATA_STATUS));
    }

    public int distance() {
        return value(AtomOvenBlockEntity.DATA_DISTANCE);
    }
}
