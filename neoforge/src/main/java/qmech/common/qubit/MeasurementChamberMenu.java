package qmech.common.qubit;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.machine.MachineMenu;
import qmech.common.network.ButtonMenu;
import qmech.common.registries.QMMenuTypes;
import qmech.common.research.QubitMeasurementResult;
import qmech.common.research.ResearchDataItem;

public class MeasurementChamberMenu extends MachineMenu implements ButtonMenu {

    /** The first basis button; the next ones follow in {@link QubitBasis} order. */
    public static final int BUTTON_BASIS = 0;
    public static final int BUTTON_CLEAR = BUTTON_BASIS + 3;
    public static final int BUTTON_RECORD = BUTTON_CLEAR + 1;

    public static final int WIDTH = 232;
    public static final int HEIGHT = 230;

    @Nullable
    private final MeasurementChamberBlockEntity chamber;

    public MeasurementChamberMenu(int containerId, Inventory playerInventory, MeasurementChamberBlockEntity chamber) {
        super(QMMenuTypes.MEASUREMENT_CHAMBER.get(), containerId, chamber);
        this.chamber = chamber;
        addSlots(playerInventory);
    }

    public MeasurementChamberMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.MEASUREMENT_CHAMBER.get(), containerId, MeasurementChamberBlockEntity.SLOTS, MeasurementChamberBlockEntity.DATA_COUNT);
        chamber = null;
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        addMachineSlot(MeasurementChamberBlockEntity.INPUT, 34, 48);
        addMachineSlot(MeasurementChamberBlockEntity.OUTPUT, 92, 48);
        addPlayerInventory(playerInventory, (WIDTH - 162) / 2, HEIGHT - 82);
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (chamber == null) {
            return;
        }
        if (button >= BUTTON_BASIS && button < BUTTON_BASIS + QubitBasis.values().length) {
            chamber.selectBasis(QubitBasis.byId(button - BUTTON_BASIS));
        } else if (button == BUTTON_CLEAR) {
            chamber.clear();
        } else if (button == BUTTON_RECORD) {
            record(player, chamber);
        }
    }

    private static void record(ServerPlayer player, MeasurementChamberBlockEntity chamber) {
        QubitMeasurementResult result = QubitMeasurementResult.of(chamber);
        if (result.counted() == 0) {
            return;
        }
        ResearchDataItem.giveTo(player, result);
        player.displayClientMessage(QMLang.RECORDED_MEASUREMENTS.translate(result.counted()), true);
    }

    public QubitBasis basis() {
        return QubitBasis.byId(value(MeasurementChamberBlockEntity.DATA_BASIS));
    }

    public int lastOutcome() {
        return value(MeasurementChamberBlockEntity.DATA_LAST_OUTCOME) - 1;
    }

    public long count(int outcome) {
        return wide(MeasurementChamberBlockEntity.DATA_COUNTS + 2 * outcome);
    }

    public long notCounted() {
        return wide(MeasurementChamberBlockEntity.DATA_COUNTS + 4);
    }

    public QubitMeasurementResult result() {
        return new QubitMeasurementResult(basis(), count(0), count(1));
    }

    private long wide(int low) {
        return ((long) value(low + 1) << 32) | (value(low) & 0xFFFFFFFFL);
    }
}
