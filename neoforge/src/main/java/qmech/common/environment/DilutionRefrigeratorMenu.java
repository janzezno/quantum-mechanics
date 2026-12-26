package qmech.common.environment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.MachineMenu;
import qmech.common.qubit.QubitStorageMenu;
import qmech.common.registries.QMMenuTypes;
import qmech.physics.thermal.ThermalPhotons;

public class DilutionRefrigeratorMenu extends MachineMenu {

    public DilutionRefrigeratorMenu(int containerId, Inventory playerInventory, DilutionRefrigeratorBlockEntity refrigerator) {
        super(QMMenuTypes.DILUTION_REFRIGERATOR.get(), containerId, refrigerator);
        addSlots(playerInventory);
    }

    public DilutionRefrigeratorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.DILUTION_REFRIGERATOR.get(), containerId, DilutionRefrigeratorBlockEntity.SLOTS, DilutionRefrigeratorBlockEntity.DATA_COUNT);
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        for (int slot = 0; slot < DilutionRefrigeratorBlockEntity.SLOT_COUNT; slot++) {
            addMachineSlot(slot, QubitStorageMenu.SLOTS_X + 18 * (slot % 3), QubitStorageMenu.SLOTS_Y + 18 * (slot / 3));
        }
        addPlayerInventory(playerInventory, 8, 84);
    }

    public int status() {
        return value(DilutionRefrigeratorBlockEntity.DATA_STATUS);
    }

    /** The block the structure needs at {@link #missingPos()}, null when it is formed. */
    @Nullable
    public Block missingBlock() {
        int value = value(DilutionRefrigeratorBlockEntity.DATA_MISSING_BLOCK);
        return value == 0 ? null : BuiltInRegistries.BLOCK.byId(value - 1);
    }

    public BlockPos missingPos() {
        return new BlockPos(value(DilutionRefrigeratorBlockEntity.DATA_MISSING_X), value(DilutionRefrigeratorBlockEntity.DATA_MISSING_Y),
                value(DilutionRefrigeratorBlockEntity.DATA_MISSING_Z));
    }

    /** The controller of another refrigerator that uses the block at {@link #missingPos()}, null if none does. */
    @Nullable
    public BlockPos sharedWith() {
        if (value(DilutionRefrigeratorBlockEntity.DATA_SHARED) == 0) {
            return null;
        }
        return new BlockPos(value(DilutionRefrigeratorBlockEntity.DATA_SHARED_X), value(DilutionRefrigeratorBlockEntity.DATA_SHARED_Y),
                value(DilutionRefrigeratorBlockEntity.DATA_SHARED_Z));
    }

    /** In K. */
    public double temperature() {
        return value(DilutionRefrigeratorBlockEntity.DATA_TEMPERATURE) / 1000.0;
    }

    /** Thermal photons per mode at the qubits' frequency, at the interior temperature. */
    public double thermalPhotons() {
        return ThermalPhotons.occupation(Environments.QUBIT_FREQUENCY, temperature());
    }

    /** In seconds, infinite for none. */
    public double t1() {
        return seconds(DilutionRefrigeratorBlockEntity.DATA_T1);
    }

    /** In seconds, infinite for none. */
    public double t2() {
        return seconds(DilutionRefrigeratorBlockEntity.DATA_T2);
    }

    private double seconds(int index) {
        int value = value(index);
        return value == Integer.MAX_VALUE ? Double.POSITIVE_INFINITY : value;
    }
}
