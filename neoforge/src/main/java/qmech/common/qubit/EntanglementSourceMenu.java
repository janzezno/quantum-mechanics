package qmech.common.qubit;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import qmech.common.environment.Environments;
import qmech.common.machine.MachineMenu;
import qmech.common.registries.QMMenuTypes;
import qmech.physics.thermal.ThermalCoupler;

public class EntanglementSourceMenu extends MachineMenu {

    public static final int INPUT_X = 34;
    public static final int OUTPUT_X = 34;
    public static final int INPUT_Y = 17;
    public static final int OUTPUT_Y = 53;

    public EntanglementSourceMenu(int containerId, Inventory playerInventory, EntanglementSourceBlockEntity source) {
        super(QMMenuTypes.ENTANGLEMENT_SOURCE.get(), containerId, source);
        addSlots(playerInventory);
    }

    public EntanglementSourceMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.ENTANGLEMENT_SOURCE.get(), containerId, EntanglementSourceBlockEntity.SLOTS, EntanglementSourceBlockEntity.DATA_COUNT);
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        addMachineSlot(EntanglementSourceBlockEntity.INPUT, INPUT_X, INPUT_Y);
        addMachineSlot(EntanglementSourceBlockEntity.OUTPUT, OUTPUT_X, OUTPUT_Y);
        addPlayerInventory(playerInventory, 8, 84);
    }

    public int status() {
        return value(EntanglementSourceBlockEntity.DATA_STATUS);
    }

    /** 0 to 1. */
    public float progress() {
        return (float) value(EntanglementSourceBlockEntity.DATA_PROGRESS) / EntanglementSourceBlockEntity.TICKS_PER_PAIR;
    }

    /** In K, NaN while the source belongs to no refrigerator. */
    public double temperature() {
        int microkelvin = value(EntanglementSourceBlockEntity.DATA_TEMPERATURE);
        return microkelvin < 0 ? Double.NaN : microkelvin / 1e6;
    }

    /** The share of a pair made now that is entangled. */
    public double visibility() {
        double temperature = temperature();
        return Double.isNaN(temperature) ? Double.NaN : ThermalCoupler.visibility(Environments.QUBIT_FREQUENCY, temperature);
    }
}
