package qmech.common.qubit;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import qmech.common.beamline.SettingScale;
import qmech.common.machine.MachineInventory;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMDataComponents;

/** Applies one single-qubit gate per pass. A gate measures nothing, so a measured cell stays measured. */
public class GateStationBlockEntity extends QubitMachineBlockEntity {

    public static final int ENERGY_PER_CELL = 50;
    public static final SettingScale ANGLES = SettingScale.linear(0, 345, 15);
    public static final List<MachineInventory.SlotSpec> SLOTS = List.of(
            MachineInventory.SlotSpec.input(QubitCellItem::isPrepared),
            MachineInventory.SlotSpec.output());

    public static final int DATA_GATE = BASE_DATA_COUNT;
    public static final int DATA_ANGLE = BASE_DATA_COUNT + 1;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 2;

    private static final String TAG_GATE = "gate";
    private static final String TAG_ANGLE = "angle";

    private StationGate gate = StationGate.H;
    private int angle = 90;

    public GateStationBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.GATE_STATION.get(), pos, state, SLOTS, ENERGY_PER_CELL);
    }

    @Override
    protected QubitState process(ServerLevel level, ItemStack cell) {
        return Qubits.apply(level.getServer(), cell.get(QMDataComponents.QUBIT_STATE), gate.operation(angle));
    }

    public void stepGate(int steps) {
        StationGate next = StationGate.byId(Math.clamp(gate.ordinal() + steps, 0, StationGate.values().length - 1));
        if (next != gate) {
            gate = next;
            setChanged();
        }
    }

    public void stepAngle(int steps) {
        int next = ANGLES.step(angle, steps);
        if (gate.adjustable() && angle != next) {
            angle = next;
            setChanged();
        }
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_GATE -> gate.ordinal();
            case DATA_ANGLE -> ANGLES.indexOf(angle);
            default -> super.menuValue(index);
        };
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new GateStationMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString(TAG_GATE, gate.symbol());
        tag.putInt(TAG_ANGLE, angle);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_GATE)) {
            gate = StationGate.bySymbol(tag.getString(TAG_GATE));
        }
        if (tag.contains(TAG_ANGLE)) {
            angle = ANGLES.snap(tag.getInt(TAG_ANGLE));
        }
    }
}
