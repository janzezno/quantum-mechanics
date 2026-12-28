package qmech.common.qubit;

import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.beamline.DetectorRun;
import qmech.common.beamline.SettingScale;
import qmech.common.environment.Environments;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineInventory;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMSoundEvents;
import qmech.physics.quantum.Chsh;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.MeasurementBasis;

/**
 * Measures both halves of each entangled pair along one of two angles per side, picked at random, and gives the cells
 * back empty. A batch's size and angles are fixed from its first pair on, and its correlations stay hidden until its
 * last, so nobody can drop a batch because it looks unlucky.
 */
public class BellTestApparatusBlockEntity extends MachineBlockEntity {

    public static final int FIRST = 0;
    public static final int SECOND = 1;
    public static final int OUTPUT = 2;
    public static final int CAPACITY = 10_000;
    public static final int MAX_RECEIVE = 200;
    public static final int ENERGY_PER_PAIR = 100;
    public static final List<MachineInventory.SlotSpec> SLOTS = List.of(
            MachineInventory.SlotSpec.input(BellTestApparatusBlockEntity::isPairCell),
            MachineInventory.SlotSpec.input(BellTestApparatusBlockEntity::isPairCell),
            MachineInventory.SlotSpec.output());

    /** In degrees on the Bloch sphere, from Z toward X. */
    public static final SettingScale ANGLES = SettingScale.linear(-180, 180, 15);
    public static final int ANGLE_COUNT = 4;
    private static final int[] BATCH_PAIRS = {100, 200, 400, 800};
    private static final int DEFAULT_BATCH = 2;

    public static final int DATA_STATUS = BASE_DATA_COUNT;
    /** A1, A2, B1, B2. */
    public static final int DATA_ANGLES = BASE_DATA_COUNT + 1;
    public static final int DATA_BATCH = DATA_ANGLES + ANGLE_COUNT;
    public static final int DATA_MEASURED = DATA_BATCH + 1;
    /** Pairs with equal outcomes at each setting, 0 until the batch is complete. */
    public static final int DATA_EQUAL = DATA_MEASURED + 1;
    public static final int DATA_COUNT = DATA_EQUAL + Chsh.SETTINGS;

    public static final int STATUS_WAITING = 0;
    public static final int STATUS_COMPLETE = 1;
    public static final int STATUS_MISMATCH = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_NO_POWER = 4;
    public static final int STATUS_PAUSED = 5;

    private static final String TAG_ANGLES = "angles";
    private static final String TAG_PAIRS = "pairs";
    private static final String TAG_EQUAL = "equal";
    private static final String TAG_DIFFERENT = "different";

    private final int[] angles = new int[ANGLE_COUNT];
    private final DetectorRun run = new DetectorRun();
    private int batchIndex = DEFAULT_BATCH;
    private Chsh settings = settings();
    private Chsh.Batch batch = settings.batch(pairsPerSetting(batchIndex));
    private int status = STATUS_WAITING;

    public BellTestApparatusBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.BELL_TEST_APPARATUS.get(), pos, state, CAPACITY, MAX_RECEIVE, 0, SLOTS);
    }

    private static boolean isPairCell(ItemStack stack) {
        return QubitCellItem.isPrepared(stack) && stack.has(QMDataComponents.PAIR_TAG);
    }

    /** The second cell has to come from the pair already waiting, or two half pairs would block the machine. */
    @Override
    protected boolean acceptsDelivery(int slot, ItemStack stack) {
        if (slot != FIRST && slot != SECOND) {
            return true;
        }
        ItemStack other = inventory().getStackInSlot(slot == FIRST ? SECOND : FIRST);
        return other.isEmpty() || samePair(other, stack);
    }

    private static boolean samePair(ItemStack first, ItemStack second) {
        Integer tag = first.get(QMDataComponents.PAIR_TAG);
        return tag != null && tag.equals(second.get(QMDataComponents.PAIR_TAG));
    }

    @Override
    protected boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        ItemStack first = inventory().getStackInSlot(FIRST);
        ItemStack second = inventory().getStackInSlot(SECOND);
        ItemStack emptied = QMItems.QUBIT_CELL.toStack(2);
        if (batch.isComplete()) {
            status = STATUS_COMPLETE;
        } else if (!mayWork) {
            status = STATUS_PAUSED;
        } else if (!isPairCell(first) || !isPairCell(second)) {
            status = STATUS_WAITING;
        } else if (!samePair(first, second)) {
            status = STATUS_MISMATCH;
        } else if (!inventory().insertOutput(OUTPUT, emptied, true).isEmpty()) {
            status = STATUS_OUTPUT_FULL;
        } else if (energy().getEnergyStored() < ENERGY_PER_PAIR) {
            status = STATUS_NO_POWER;
        } else {
            measure(level, pos, first, second);
            energy().consume(ENERGY_PER_PAIR);
            inventory().setStackInSlot(FIRST, ItemStack.EMPTY);
            inventory().setStackInSlot(SECOND, ItemStack.EMPTY);
            inventory().insertOutput(OUTPUT, emptied, false);
            level.playSound(null, pos, QMSoundEvents.MEASUREMENT.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            status = batch.isComplete() ? STATUS_COMPLETE : STATUS_WAITING;
            return true;
        }
        return false;
    }

    private void measure(ServerLevel level, BlockPos pos, ItemStack first, ItemStack second) {
        if (run.number() == 0) {
            run.start(level.getRandom());
        }
        Decoherence decoherence = Environments.decoherence(level, pos);
        int setting = batch.drawSetting(run.random());
        int a = outcome(level, first, 0, setting, decoherence);
        int b = outcome(level, second, 1, setting, decoherence);
        batch.record(setting, a == b);
        setChanged();
    }

    private int outcome(ServerLevel level, ItemStack cell, int side, int setting, Decoherence decoherence) {
        MinecraftServer server = level.getServer();
        QubitState state = Qubits.settle(server, cell.get(QMDataComponents.QUBIT_STATE), decoherence, level.getGameTime());
        QubitState turned = Qubits.apply(server, state, settings.toZ(side, setting));
        return Qubits.measure(server, turned, MeasurementBasis.Z, run.random()).outcome();
    }

    private Chsh settings() {
        return new Chsh(Math.toRadians(angles[0]), Math.toRadians(angles[1]), Math.toRadians(angles[2]), Math.toRadians(angles[3]));
    }

    private static int pairsPerSetting(int batchIndex) {
        return batchPairs(batchIndex) / Chsh.SETTINGS;
    }

    public static int batchPairs(int batchIndex) {
        return BATCH_PAIRS[Math.clamp(batchIndex, 0, BATCH_PAIRS.length - 1)];
    }

    public static int batchSizes() {
        return BATCH_PAIRS.length;
    }

    /** Does nothing while the batch holds measured pairs, as {@link #stepBatch}. */
    public void stepAngle(int angle, int steps) {
        if (batch.measured() == 0) {
            angles[angle] = ANGLES.step(angles[angle], steps);
            newBatch();
        }
    }

    public void stepBatch(int steps) {
        if (batch.measured() == 0) {
            batchIndex = Math.clamp(batchIndex + steps, 0, BATCH_PAIRS.length - 1);
            newBatch();
        }
    }

    public void newBatch() {
        settings = settings();
        batch = settings.batch(pairsPerSetting(batchIndex));
        run.start(level != null ? level.getRandom() : RandomSource.create());
        setChanged();
    }

    public DetectorRun run() {
        return run;
    }

    public int angle(int angle) {
        return angles[angle];
    }

    public int pairs() {
        return batchPairs(batchIndex);
    }

    public int measured() {
        return batch.measured();
    }

    public int status() {
        return status;
    }

    /** Null until the batch is complete. */
    @Nullable
    public Chsh.Correlations result() {
        return batch.isComplete() ? batch.result() : null;
    }

    @Override
    protected int menuValue(int index) {
        if (index >= DATA_ANGLES && index < DATA_BATCH) {
            return angles[index - DATA_ANGLES];
        }
        if (index >= DATA_EQUAL && index < DATA_COUNT) {
            return batch.isComplete() ? batch.equalCounts()[index - DATA_EQUAL] : 0;
        }
        return switch (index) {
            case DATA_STATUS -> status;
            case DATA_BATCH -> batchIndex;
            case DATA_MEASURED -> batch.measured();
            default -> super.menuValue(index);
        };
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new BellTestApparatusMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putIntArray(TAG_ANGLES, angles);
        tag.putInt(TAG_PAIRS, pairs());
        tag.putIntArray(TAG_EQUAL, batch.equalCounts());
        tag.putIntArray(TAG_DIFFERENT, batch.differentCounts());
        run.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int[] savedAngles = tag.getIntArray(TAG_ANGLES);
        for (int i = 0; i < ANGLE_COUNT; i++) {
            angles[i] = i < savedAngles.length ? ANGLES.snap(savedAngles[i]) : 0;
        }
        int index = Arrays.binarySearch(BATCH_PAIRS, tag.getInt(TAG_PAIRS));
        batchIndex = index >= 0 ? index : DEFAULT_BATCH;
        settings = settings();
        batch = settings.batch(pairsPerSetting(batchIndex));
        if (tag.contains(TAG_EQUAL)) {
            try {
                batch = settings.batch(pairsPerSetting(batchIndex), tag.getIntArray(TAG_EQUAL), tag.getIntArray(TAG_DIFFERENT));
            } catch (IllegalArgumentException e) {
                QuantumMechanics.LOGGER.warn("Clearing a Bell Test Apparatus with an impossible saved batch {}", tag);
            }
        }
        run.load(tag, batch.measured());
    }
}
