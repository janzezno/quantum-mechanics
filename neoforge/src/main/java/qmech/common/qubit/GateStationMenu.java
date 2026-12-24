package qmech.common.qubit;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.MachineMenu;
import qmech.common.network.ButtonMenu;
import qmech.common.registries.QMMenuTypes;

public class GateStationMenu extends MachineMenu implements ButtonMenu {

    public static final int BUTTON_GATE_DOWN = 0;
    public static final int BUTTON_GATE_UP = 1;
    public static final int BUTTON_ANGLE_DOWN = 2;
    public static final int BUTTON_ANGLE_UP = 3;

    @Nullable
    private final GateStationBlockEntity station;

    public GateStationMenu(int containerId, Inventory playerInventory, GateStationBlockEntity station) {
        super(QMMenuTypes.GATE_STATION.get(), containerId, station);
        this.station = station;
        addSlots(playerInventory);
    }

    public GateStationMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.GATE_STATION.get(), containerId, GateStationBlockEntity.SLOTS, GateStationBlockEntity.DATA_COUNT);
        station = null;
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        addMachineSlot(GateStationBlockEntity.INPUT, 52, 72);
        addMachineSlot(GateStationBlockEntity.OUTPUT, 124, 72);
        addPlayerInventory(playerInventory, 8, 120);
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (station == null) {
            return;
        }
        switch (button) {
            case BUTTON_GATE_DOWN -> station.stepGate(-1);
            case BUTTON_GATE_UP -> station.stepGate(1);
            case BUTTON_ANGLE_DOWN -> station.stepAngle(-1);
            case BUTTON_ANGLE_UP -> station.stepAngle(1);
            default -> {
            }
        }
    }

    public StationGate gate() {
        return StationGate.byId(value(GateStationBlockEntity.DATA_GATE));
    }

    public int angle() {
        return GateStationBlockEntity.ANGLES.value(value(GateStationBlockEntity.DATA_ANGLE));
    }
}
