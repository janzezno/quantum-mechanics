package qmech.common.qubit;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.MachineMenu;
import qmech.common.network.ButtonMenu;
import qmech.common.registries.QMMenuTypes;
import qmech.physics.quantum.Chsh;

public class BellTestApparatusMenu extends MachineMenu implements ButtonMenu {

    /** Down then up for each angle, in {@link BellTestApparatusBlockEntity#DATA_ANGLES} order. */
    public static final int BUTTON_ANGLES = 0;
    public static final int BUTTON_BATCH_DOWN = BUTTON_ANGLES + 2 * BellTestApparatusBlockEntity.ANGLE_COUNT;
    public static final int BUTTON_BATCH_UP = BUTTON_BATCH_DOWN + 1;
    public static final int BUTTON_NEW_BATCH = BUTTON_BATCH_UP + 1;

    public static final int WIDTH = 264;
    public static final int HEIGHT = 230;
    public static final int INPUT_X = 30;
    public static final int FIRST_Y = 24;
    public static final int SECOND_Y = 46;
    public static final int OUTPUT_X = 54;
    public static final int OUTPUT_Y = 35;

    @Nullable
    private final BellTestApparatusBlockEntity apparatus;

    public BellTestApparatusMenu(int containerId, Inventory playerInventory, BellTestApparatusBlockEntity apparatus) {
        super(QMMenuTypes.BELL_TEST_APPARATUS.get(), containerId, apparatus);
        this.apparatus = apparatus;
        addSlots(playerInventory);
    }

    public BellTestApparatusMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.BELL_TEST_APPARATUS.get(), containerId, BellTestApparatusBlockEntity.SLOTS, BellTestApparatusBlockEntity.DATA_COUNT);
        apparatus = null;
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        addMachineSlot(BellTestApparatusBlockEntity.FIRST, INPUT_X, FIRST_Y);
        addMachineSlot(BellTestApparatusBlockEntity.SECOND, INPUT_X, SECOND_Y);
        addMachineSlot(BellTestApparatusBlockEntity.OUTPUT, OUTPUT_X, OUTPUT_Y);
        addPlayerInventory(playerInventory, (WIDTH - 162) / 2, HEIGHT - 82);
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (apparatus == null) {
            return;
        }
        if (button >= BUTTON_ANGLES && button < BUTTON_BATCH_DOWN) {
            apparatus.stepAngle((button - BUTTON_ANGLES) / 2, (button - BUTTON_ANGLES) % 2 == 0 ? -1 : 1);
        } else if (button == BUTTON_BATCH_DOWN) {
            apparatus.stepBatch(-1);
        } else if (button == BUTTON_BATCH_UP) {
            apparatus.stepBatch(1);
        } else if (button == BUTTON_NEW_BATCH) {
            apparatus.newBatch();
        }
    }

    public int status() {
        return value(BellTestApparatusBlockEntity.DATA_STATUS);
    }

    /** In degrees. */
    public int angle(int angle) {
        return value(BellTestApparatusBlockEntity.DATA_ANGLES + angle);
    }

    public int batchIndex() {
        return value(BellTestApparatusBlockEntity.DATA_BATCH);
    }

    public int pairs() {
        return BellTestApparatusBlockEntity.batchPairs(batchIndex());
    }

    public int measured() {
        return value(BellTestApparatusBlockEntity.DATA_MEASURED);
    }

    /** Null until the batch is complete. */
    @Nullable
    public Chsh.Correlations result() {
        if (measured() < pairs()) {
            return null;
        }
        return new Chsh.Correlations(correlation(0), correlation(1), correlation(2), correlation(3));
    }

    private double correlation(int setting) {
        int pairs = pairsPerSetting();
        return (double) (2 * value(BellTestApparatusBlockEntity.DATA_EQUAL + setting) - pairs) / pairs;
    }

    public int pairsPerSetting() {
        return pairs() / Chsh.SETTINGS;
    }
}
