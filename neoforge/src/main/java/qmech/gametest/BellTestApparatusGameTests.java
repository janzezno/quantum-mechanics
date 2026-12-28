package qmech.gametest;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import qmech.QuantumMechanics;
import qmech.common.environment.Cryogenics;
import qmech.common.environment.DilutionRefrigeratorBlockEntity;
import qmech.common.environment.Environments;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.RedstoneControl;
import qmech.common.qubit.BellTestApparatusBlockEntity;
import qmech.common.qubit.BellTestApparatusMenu;
import qmech.common.qubit.EntanglementSourceBlockEntity;
import qmech.common.qubit.PairSavedData;
import qmech.common.qubit.QubitCellItem;
import qmech.common.qubit.QubitState;
import qmech.common.qubit.Qubits;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.physics.quantum.BellState;
import qmech.physics.quantum.Chsh;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.DensityMatrix;
import qmech.physics.quantum.MeasurementBasis;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class BellTestApparatusGameTests {

    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    private static final BlockPos BESIDE = new BlockPos(0, 1, 1);
    private static final BlockPos CORE = new BlockPos(8, 2, 8);
    private static final int[] BEST = {0, 90, 45, -45};
    private static final int LOADED_LAG = DilutionRefrigeratorBlockEntity.FORMATION_INTERVAL + DilutionRefrigeratorBlockEntity.SAMPLE_INTERVAL + 2;

    private BellTestApparatusGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theBestAnglesBeatTheLimitAsFarAsThePairsAllow(GameTestHelper helper) {
        BellTestApparatusBlockEntity apparatus = apparatus(helper, CENTER, 31, 800, BEST);
        DensityMatrix pair = BellState.PHI_PLUS.werner(0.95);
        fill(helper, apparatus, pair, 0);
        Chsh.Correlations expected = chsh(BEST).expected(pair);
        Chsh.Correlations result = apparatus.result();
        double error = expected.standardError(200);
        helper.assertTrue(Math.abs(result.s() - expected.s()) < 4 * error, "S = " + result.s() + ", expected " + expected.s() + " ± " + error);
        helper.assertTrue(result.s() - Chsh.CLASSICAL_LIMIT > 3 * result.standardError(200), "no violation at S = " + result.s());
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void perfectPairsReachExactlyTheLimitAtTheStartingAngles(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.BELL_TEST_APPARATUS.get());
        BellTestApparatusBlockEntity apparatus = helper.getBlockEntity(CENTER);
        helper.assertValueEqual(apparatus.pairs(), 400, "pairs in a new apparatus's batch");
        fill(helper, apparatus, BellState.PHI_PLUS.werner(1), 0);
        // The pairs decay for no time here, so both sides agree along the same axis every time.
        helper.assertValueEqual(apparatus.result(), new Chsh.Correlations(1, 1, 1, 1), "correlations at 0°");
        helper.assertValueEqual(apparatus.result().s(), Chsh.CLASSICAL_LIMIT, "S");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void eachSideMeasuresAtItsOwnAngles(GameTestHelper helper) {
        BellTestApparatusBlockEntity apparatus = apparatus(helper, CENTER, 7, 100, new int[]{90, -90, 0, 180});
        // The first cell is |+⟩ and the second |1⟩, so E = sin(a) · (−cos(b)).
        fill(helper, apparatus, DensityMatrix.product(MeasurementBasis.X.eigenstate(0), MeasurementBasis.Z.eigenstate(1)), 0);
        helper.assertValueEqual(apparatus.result(), new Chsh.Correlations(-1, 1, 1, -1), "correlations");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void pairsThatWaitedLoseTheirViolation(GameTestHelper helper) {
        BellTestApparatusBlockEntity apparatus = apparatus(helper, CENTER, 12, 800, BEST);
        Decoherence here = Environments.decoherence(helper.getLevel(), apparatus.getBlockPos());
        int ticks = (int) Math.round(here.t2() * QubitState.TICKS_PER_SECOND);
        DensityMatrix fresh = BellState.PHI_PLUS.werner(1);
        fill(helper, apparatus, fresh, ticks);
        double seconds = ticks / QubitState.TICKS_PER_SECOND;
        Chsh.Correlations expected = chsh(BEST).expected(fresh.copy().decohere(0, here, seconds).decohere(1, here, seconds));
        Chsh.Correlations result = apparatus.result();
        helper.assertTrue(expected.s() < 1.9, "a wait of T2 leaves S at " + expected.s());
        helper.assertTrue(Math.abs(result.s() - expected.s()) < 4 * expected.standardError(200), "S = " + result.s() + ", expected " + expected.s());
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aMeasuredPairIsSpentAndItsCellsComeOutEmpty(GameTestHelper helper) {
        BellTestApparatusBlockEntity apparatus = apparatus(helper, CENTER, 3, 100, BEST);
        List<QubitState> pair = entangle(helper, BellState.PHI_PLUS.werner(1), 0);
        insert(apparatus, pair);
        tick(helper, apparatus);
        ItemStack out = apparatus.inventory().getStackInSlot(BellTestApparatusBlockEntity.OUTPUT);
        helper.assertTrue(ItemStack.matches(out, QMItems.QUBIT_CELL.toStack(2)), "the measured cells came out as " + out);
        helper.assertTrue(apparatus.inventory().getStackInSlot(BellTestApparatusBlockEntity.FIRST).isEmpty()
                && apparatus.inventory().getStackInSlot(BellTestApparatusBlockEntity.SECOND).isEmpty(), "a measured cell stayed in its slot");
        PairSavedData pairs = PairSavedData.get(server(helper));
        UUID id = pair.get(0).pair().id();
        helper.assertTrue(pairs.snapshot(id, 0) == null && pairs.snapshot(id, 1) == null, "the measured pair lives on");
        helper.assertValueEqual(apparatus.energy().getEnergyStored(), BellTestApparatusBlockEntity.CAPACITY - BellTestApparatusBlockEntity.ENERGY_PER_PAIR,
                "FE after one pair");
        helper.assertValueEqual(apparatus.measured(), 1, "pairs measured");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aStartedBatchKeepsItsSettingsAndHidesItsResult(GameTestHelper helper) {
        BellTestApparatusBlockEntity apparatus = apparatus(helper, CENTER, 4, 100, BEST);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            player.setGameMode(GameType.SURVIVAL);
            BellTestApparatusMenu menu = (BellTestApparatusMenu) apparatus.createMenu(1, player.getInventory(), player);
            menu.clickButton(player, BellTestApparatusMenu.BUTTON_ANGLES + 1);
            helper.assertValueEqual(menu.angle(0), 15, "A1 after a step up");
            menu.clickButton(player, BellTestApparatusMenu.BUTTON_ANGLES);
            for (int i = 0; i < 99; i++) {
                measurePair(helper, apparatus, BellState.PHI_PLUS.werner(1), 0);
            }
            for (int button = BellTestApparatusMenu.BUTTON_ANGLES; button < BellTestApparatusMenu.BUTTON_NEW_BATCH; button++) {
                menu.clickButton(player, button);
            }
            helper.assertValueEqual(menu.measured(), 99, "pairs measured after pressing every setting");
            for (int i = 0; i < BEST.length; i++) {
                helper.assertValueEqual(menu.angle(i), BEST[i], "angle " + i + " in a started batch");
                helper.assertValueEqual(menu.value(BellTestApparatusBlockEntity.DATA_EQUAL + i), 0, "count sent before the end");
            }
            helper.assertTrue(menu.result() == null && apparatus.result() == null, "a result before the last pair");

            measurePair(helper, apparatus, BellState.PHI_PLUS.werner(1), 0);
            helper.assertValueEqual(menu.result(), apparatus.result(), "the menu's result");
            helper.assertValueEqual(menu.status(), BellTestApparatusBlockEntity.STATUS_COMPLETE, "status after the last pair");
            List<QubitState> extra = entangle(helper, BellState.PHI_PLUS.werner(1), 0);
            insert(apparatus, extra);
            tick(helper, apparatus);
            helper.assertTrue(PairSavedData.get(server(helper)).snapshot(extra.get(0).pair().id(), 0) != null, "a complete batch measured another pair");

            menu.clickButton(player, BellTestApparatusMenu.BUTTON_NEW_BATCH);
            menu.clickButton(player, BellTestApparatusMenu.BUTTON_BATCH_UP);
            helper.assertValueEqual(menu.measured(), 0, "pairs in a new batch");
            helper.assertValueEqual(menu.pairs(), 200, "size of the new batch");
        } finally {
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aLoadedBatchCarriesOnWithTheSameDraws(GameTestHelper helper) {
        BellTestApparatusBlockEntity apparatus = apparatus(helper, CENTER, 99, 100, BEST);
        DensityMatrix pair = BellState.PHI_PLUS.werner(0.8);
        for (int i = 0; i < 37; i++) {
            measurePair(helper, apparatus, pair, 0);
        }
        CompoundTag saved = apparatus.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.setBlock(BESIDE, QMBlocks.BELL_TEST_APPARATUS.get());
        BellTestApparatusBlockEntity loaded = helper.getBlockEntity(BESIDE);
        loaded.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertValueEqual(loaded.measured(), 37, "pairs in the loaded batch");
        helper.assertValueEqual(loaded.angle(3), -45, "B2 after loading");
        fill(helper, apparatus, pair, 0);
        fill(helper, loaded, pair, 0);
        helper.assertValueEqual(loaded.result(), apparatus.result(), "result of the loaded batch");

        saved.putIntArray("equal", new int[]{500, 0, 0, 0});
        loaded.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertValueEqual(loaded.measured(), 0, "pairs in a batch with impossible counts");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyTheTwoCellsOfOnePairGoTogether(GameTestHelper helper) {
        BellTestApparatusBlockEntity apparatus = apparatus(helper, CENTER, 5, 100, BEST);
        IItemHandler pipe = apparatus.itemCapability(Direction.UP);
        ItemStack plain = QMItems.QUBIT_CELL.toStack();
        plain.set(QMDataComponents.QUBIT_STATE, QubitState.prepared(MeasurementBasis.Z.eigenstate(0), helper.getLevel().getGameTime()));
        helper.assertTrue(!pipe.insertItem(BellTestApparatusBlockEntity.FIRST, plain, true).isEmpty(), "a cell without a partner went in");
        ItemStack one = pairStack(helper);
        ItemStack other = pairStack(helper);
        ItemStack rest = pipe.insertItem(BellTestApparatusBlockEntity.FIRST, one, false);
        helper.assertValueEqual(rest.getCount(), 1, "cells left of the first pair");
        helper.assertValueEqual(pipe.insertItem(BellTestApparatusBlockEntity.SECOND, other, false).getCount(), 2, "cells refused of another pair");
        helper.assertTrue(pipe.insertItem(BellTestApparatusBlockEntity.SECOND, rest, false).isEmpty(), "the partner was refused");

        apparatus.inventory().setStackInSlot(BellTestApparatusBlockEntity.SECOND, other.copyWithCount(1));
        tick(helper, apparatus);
        helper.assertValueEqual(apparatus.status(), BellTestApparatusBlockEntity.STATUS_MISMATCH, "status with halves of two pairs");
        helper.assertValueEqual(apparatus.measured(), 0, "pairs measured");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void anIdleApparatusSaysWhyAndKeepsThePair(GameTestHelper helper) {
        BellTestApparatusBlockEntity apparatus = apparatus(helper, CENTER, 6, 100, BEST);
        tick(helper, apparatus);
        helper.assertValueEqual(apparatus.status(), BellTestApparatusBlockEntity.STATUS_WAITING, "status without cells");
        List<QubitState> pair = entangle(helper, BellState.PHI_PLUS.werner(1), 0);
        insert(apparatus, pair);
        apparatus.energy().setEnergy(BellTestApparatusBlockEntity.ENERGY_PER_PAIR - 1);
        MachineBlockEntity.serverTick(helper.getLevel(), apparatus.getBlockPos(), apparatus.getBlockState(), apparatus);
        helper.assertValueEqual(apparatus.status(), BellTestApparatusBlockEntity.STATUS_NO_POWER, "status without power");
        apparatus.inventory().setStackInSlot(BellTestApparatusBlockEntity.OUTPUT, QMItems.QUBIT_CELL.toStack(QubitCellItem.EMPTY_STACK - 1));
        tick(helper, apparatus);
        helper.assertValueEqual(apparatus.status(), BellTestApparatusBlockEntity.STATUS_OUTPUT_FULL, "status with room for one cell");
        apparatus.setRedstoneControl(RedstoneControl.HIGH);
        tick(helper, apparatus);
        helper.assertValueEqual(apparatus.status(), BellTestApparatusBlockEntity.STATUS_PAUSED, "status without a redstone signal");
        helper.assertTrue(PairSavedData.get(server(helper)).snapshot(pair.get(0).pair().id(), 0) != null, "an idle apparatus spent the pair");
        helper.assertValueEqual(apparatus.measured(), 0, "pairs measured");
        helper.succeed();
    }

    /** The guide's setup: on the cryostat's top edge, the source keeps a face open beside the apparatus. */
    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 600)
    public static void aSourceAndAnApparatusWithEjectOnPassTheSameCellsRound(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = DilutionRefrigeratorGameTests.build(helper, CORE, Direction.NORTH);
        DilutionRefrigeratorGameTests.setTemperature(helper, fridge, Cryogenics.DILUTION_BASE_TEMPERATURE);
        BlockPos edge = CORE.west().above();
        helper.setBlock(edge, QMBlocks.ENTANGLEMENT_SOURCE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.WEST));
        EntanglementSourceBlockEntity source = helper.getBlockEntity(edge);
        BellTestApparatusBlockEntity apparatus = apparatus(helper, edge.west(), 8, 100, new int[4]);
        source.sideConfig().setEject(true);
        apparatus.sideConfig().setEject(true);
        apparatus.energy().setEnergy(BellTestApparatusBlockEntity.CAPACITY);
        helper.onEachTick(() -> fridge.energy().setEnergy(DilutionRefrigeratorBlockEntity.CAPACITY));
        helper.runAfterDelay(LOADED_LAG, () -> {
            source.inventory().setStackInSlot(EntanglementSourceBlockEntity.INPUT, QMItems.QUBIT_CELL.toStack(2));
            long start = helper.getTick();
            helper.succeedWhen(() -> {
                helper.assertBlockPresent(Blocks.AIR, edge.above());
                helper.assertTrue(apparatus.measured() >= 5, "pairs measured: " + apparatus.measured());
                QuantumMechanics.LOGGER.info("Two cells went round a source and an apparatus 5 times in {} ticks", helper.getTick() - start);
            });
        });
    }

    private static BellTestApparatusBlockEntity apparatus(GameTestHelper helper, BlockPos pos, long seed, int pairs, int[] angles) {
        helper.setBlock(pos, QMBlocks.BELL_TEST_APPARATUS.get());
        BellTestApparatusBlockEntity apparatus = helper.getBlockEntity(pos);
        for (int i = 0; i < angles.length; i++) {
            apparatus.stepAngle(i, angles[i] / 15);
        }
        while (apparatus.pairs() != pairs) {
            apparatus.stepBatch(apparatus.pairs() < pairs ? 1 : -1);
        }
        apparatus.run().seedNext(seed);
        apparatus.newBatch();
        return apparatus;
    }

    private static Chsh chsh(int[] angles) {
        return new Chsh(Math.toRadians(angles[0]), Math.toRadians(angles[1]), Math.toRadians(angles[2]), Math.toRadians(angles[3]));
    }

    private static void fill(GameTestHelper helper, BellTestApparatusBlockEntity apparatus, DensityMatrix pair, int age) {
        while (apparatus.result() == null) {
            measurePair(helper, apparatus, pair, age);
        }
    }

    private static void measurePair(GameTestHelper helper, BellTestApparatusBlockEntity apparatus, DensityMatrix pair, int age) {
        int before = apparatus.measured();
        insert(apparatus, entangle(helper, pair, age));
        tick(helper, apparatus);
        helper.assertValueEqual(apparatus.measured(), before + 1, "pairs measured");
        apparatus.inventory().setStackInSlot(BellTestApparatusBlockEntity.OUTPUT, ItemStack.EMPTY);
    }

    private static void tick(GameTestHelper helper, BellTestApparatusBlockEntity apparatus) {
        apparatus.energy().setEnergy(BellTestApparatusBlockEntity.CAPACITY);
        MachineBlockEntity.serverTick(helper.getLevel(), apparatus.getBlockPos(), apparatus.getBlockState(), apparatus);
    }

    private static List<QubitState> entangle(GameTestHelper helper, DensityMatrix pair, int age) {
        List<QubitState> cells = Qubits.entangle(server(helper), pair, helper.getLevel().getGameTime() - age);
        helper.assertTrue(cells != null, "no room for a pair");
        return cells;
    }

    private static void insert(BellTestApparatusBlockEntity apparatus, List<QubitState> pair) {
        for (int half = 0; half < 2; half++) {
            ItemStack cell = QubitCellItem.pairOf(pair.get(half)).copyWithCount(1);
            apparatus.inventory().setStackInSlot(half == 0 ? BellTestApparatusBlockEntity.FIRST : BellTestApparatusBlockEntity.SECOND, cell);
        }
    }

    private static ItemStack pairStack(GameTestHelper helper) {
        QubitState shared = Qubits.sharedPair(server(helper), BellState.PHI_PLUS.werner(1), helper.getLevel().getGameTime());
        helper.assertTrue(shared != null, "no room for a pair");
        return QubitCellItem.pairOf(shared);
    }

    private static MinecraftServer server(GameTestHelper helper) {
        return helper.getLevel().getServer();
    }
}
