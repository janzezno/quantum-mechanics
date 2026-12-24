package qmech.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.QMLang;
import qmech.common.energy.BasicGeneratorBlockEntity;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.RedstoneControl;
import qmech.common.machine.WideContainerData;
import qmech.common.network.MenuActionPayload;
import qmech.common.network.MenuButtonPayload;
import qmech.common.qubit.GateStationBlockEntity;
import qmech.common.qubit.MeasurementChamberBlockEntity;
import qmech.common.qubit.MeasurementChamberMenu;
import qmech.common.qubit.QubitBasis;
import qmech.common.qubit.QubitGeneratorBlockEntity;
import qmech.common.qubit.QubitMachineBlockEntity;
import qmech.common.qubit.QubitState;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMResearch;
import qmech.common.research.Check;
import qmech.common.research.ExperimentCriterion;
import qmech.common.research.QubitMeasurementCriterion;
import qmech.common.research.QubitMeasurementResult;
import qmech.common.research.Research;
import qmech.common.research.ResearchData;
import qmech.common.research.ResearchDataItem;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.ResearchStationBlockEntity;
import qmech.common.research.SternGerlachResult;
import qmech.physics.quantum.BlochVector;
import qmech.physics.quantum.MeasurementBasis;

import static qmech.common.qubit.QubitMachineBlockEntity.INPUT;
import static qmech.common.qubit.QubitMachineBlockEntity.OUTPUT;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class MeasurementChamberGameTests {

    private static final BlockPos GENERATOR = new BlockPos(0, 1, 1);
    private static final BlockPos CHAMBER = new BlockPos(1, 1, 1);
    private static final BlockPos STATION = new BlockPos(2, 1, 1);
    private static final ResourceLocation SPIN = QMResearch.SPIN.location();
    private static final ResourceLocation SUPERPOSITION = QMResearch.SUPERPOSITION.location();

    private static final BlochVector ZERO = MeasurementBasis.Z.eigenstate(0);
    private static final BlochVector ONE = MeasurementBasis.Z.eigenstate(1);
    private static final BlochVector PLUS = MeasurementBasis.X.eigenstate(0);

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void preparedPlusGivesHalfAndHalfInZAndAlwaysPlusInX(GameTestHelper helper) {
        helper.setBlock(GENERATOR, QMBlocks.QUBIT_GENERATOR.get());
        helper.setBlock(STATION, QMBlocks.GATE_STATION.get());
        QubitGeneratorBlockEntity generator = helper.getBlockEntity(GENERATOR);
        GateStationBlockEntity station = helper.getBlockEntity(STATION);
        MeasurementChamberBlockEntity chamber = chamber(helper);
        ItemStack cell = QMItems.QUBIT_CELL.toStack();

        chamber.seedNextRun(2026);
        int zRuns = 1_000;
        for (int i = 0; i < zRuns; i++) {
            cell = prepareAndMeasure(helper, generator, station, chamber, cell);
            QubitState state = cell.get(QMDataComponents.QUBIT_STATE);
            helper.assertValueEqual(QubitGameTests.withoutClock(state), new QubitState(MeasurementBasis.Z.eigenstate(chamber.lastOutcome()), true,
                    QubitState.UNSTAMPED), "the cell after the outcome");
        }
        QubitMeasurementResult z = QubitMeasurementResult.of(chamber);
        helper.assertValueEqual(z.counted(), (long) zRuns, "counted Z measurements");
        helper.assertValueEqual(chamber.notCounted(), 0L, "Z measurements not counted");
        // Binomial(1000, ½): σ = 15.8. Within 4σ of 500.
        helper.assertTrue(Math.abs(z.zeros() - zRuns / 2) <= 63, "|+⟩ in Z isn't 50/50: " + z);

        chamber.seedNextRun(2027);
        chamber.selectBasis(QubitBasis.X);
        for (int i = 0; i < 300; i++) {
            cell = prepareAndMeasure(helper, generator, station, chamber, cell);
            helper.assertValueEqual(QubitGameTests.withoutClock(cell.get(QMDataComponents.QUBIT_STATE)), new QubitState(PLUS, true, QubitState.UNSTAMPED),
                    "the cell after X");
        }
        QubitMeasurementResult x = QubitMeasurementResult.of(chamber);
        helper.assertValueEqual(x, new QubitMeasurementResult(QubitBasis.X, 300, 0), "|+⟩ in X");
        helper.assertValueEqual(x.expectation(), 1.0, "⟨X⟩ of |+⟩");

        List<ExperimentCriterion> superposition = definition(helper, SUPERPOSITION).criteria();
        helper.assertTrue(superposition.get(0).test(z) && superposition.get(1).test(x), "the two runs don't pass Superposition: " + z + ", " + x);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void eachBasisFindsItsOwnStatesForCertainAndOthersAtRandom(GameTestHelper helper) {
        MeasurementChamberBlockEntity chamber = chamber(helper);
        for (QubitBasis basis : QubitBasis.values()) {
            chamber.selectBasis(basis);
            for (int outcome = 0; outcome <= 1; outcome++) {
                BlochVector eigenstate = basis.physics().eigenstate(outcome);
                for (int i = 0; i < 20; i++) {
                    ItemStack out = measure(helper, chamber, QubitState.prepared(eigenstate));
                    helper.assertValueEqual(chamber.lastOutcome(), outcome, basis + " outcome of " + basis.ket(outcome));
                    helper.assertValueEqual(QubitGameTests.withoutClock(out.get(QMDataComponents.QUBIT_STATE)), new QubitState(eigenstate, true,
                            QubitState.UNSTAMPED), "the cell after " + basis);
                }
            }
            // |0⟩ lies on the equator of X and Y: 50/50. Binomial(400, ½): σ = 10, so within 4σ of 200.
            if (basis != QubitBasis.Z) {
                chamber.seedNextRun(basis.ordinal());
                chamber.clear();
                for (int i = 0; i < 400; i++) {
                    measure(helper, chamber, QubitState.prepared(ZERO));
                }
                helper.assertTrue(Math.abs(chamber.count(0) - 200) <= 40, "|0⟩ in " + basis + " isn't 50/50: " + chamber.count(0));
            }
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aMeasuredCellRepeatsItsOutcomeButCountsOnlyOnce(GameTestHelper helper) {
        helper.setBlock(GENERATOR, QMBlocks.QUBIT_GENERATOR.get());
        helper.setBlock(STATION, QMBlocks.GATE_STATION.get());
        QubitGeneratorBlockEntity generator = helper.getBlockEntity(GENERATOR);
        GateStationBlockEntity station = helper.getBlockEntity(STATION);
        MeasurementChamberBlockEntity chamber = chamber(helper);

        ItemStack cell = measure(helper, chamber, QubitState.prepared(PLUS));
        int first = chamber.lastOutcome();
        for (int i = 0; i < 20; i++) {
            cell = measure(helper, chamber, cell.get(QMDataComponents.QUBIT_STATE));
            helper.assertValueEqual(chamber.lastOutcome(), first, "a repeated Z measurement");
        }
        helper.assertValueEqual(chamber.count(first), 1L, "counted outcome");
        helper.assertValueEqual(chamber.count(1 - first), 0L, "the other outcome");
        helper.assertValueEqual(chamber.notCounted(), 20L, "measured again");

        // A gate measures nothing, so the cell stays measured. Only a new preparation makes it count again.
        cell = pass(helper, station, cell);
        helper.assertTrue(cell.get(QMDataComponents.QUBIT_STATE).measured(), "a gate cleared the measured flag");
        measure(helper, chamber, cell.get(QMDataComponents.QUBIT_STATE));
        helper.assertValueEqual(chamber.notCounted(), 21L, "measured after a gate");
        cell = pass(helper, generator, cell);
        helper.assertValueEqual(QubitGameTests.withoutClock(cell.get(QMDataComponents.QUBIT_STATE)), QubitState.prepared(ZERO), "the cell after the generator");
        measure(helper, chamber, cell.get(QMDataComponents.QUBIT_STATE));
        helper.assertValueEqual(QubitMeasurementResult.of(chamber).counted(), 2L, "counted after a new preparation");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aComparatorReadsFifteenAfterOutcomeOneAndNothingFeedsBack(GameTestHelper helper) {
        MeasurementChamberBlockEntity chamber = chamber(helper);
        BlockPos comparator = CHAMBER.east();
        helper.setBlock(comparator.below(), Blocks.STONE);
        helper.setBlock(comparator, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
        helper.startSequence()
                .thenExecute(() -> measure(helper, chamber, QubitState.prepared(ONE)))
                .thenExecuteAfter(4, () -> {
                    assertComparator(helper, comparator, MeasurementChamberBlockEntity.SIGNAL_ONE, "after |1⟩");
                    // The chamber itself emits nothing, so it never powers its own redstone control.
                    for (Direction side : Direction.values()) {
                        helper.assertValueEqual(helper.getLevel().getSignal(helper.absolutePos(CHAMBER), side), 0, "chamber signal toward " + side);
                    }
                    measure(helper, chamber, QubitState.prepared(ZERO));
                })
                .thenExecuteAfter(4, () -> {
                    assertComparator(helper, comparator, 0, "after |0⟩");
                    measure(helper, chamber, QubitState.prepared(ONE));
                })
                .thenExecuteAfter(4, () -> {
                    assertComparator(helper, comparator, MeasurementChamberBlockEntity.SIGNAL_ONE, "after |1⟩ again");
                    chamber.clear();
                })
                .thenExecuteAfter(4, () -> {
                    assertComparator(helper, comparator, 0, "after Clear");
                    measure(helper, chamber, QubitState.prepared(ONE));
                })
                .thenExecuteAfter(4, () -> {
                    assertComparator(helper, comparator, MeasurementChamberBlockEntity.SIGNAL_ONE, "after |1⟩ once more");
                    // The comparator's output faces away, so a chamber waiting for a signal stays idle.
                    chamber.setRedstoneControl(RedstoneControl.HIGH);
                    chamber.neighborChanged();
                    chamber.energy().setEnergy(MeasurementChamberBlockEntity.CAPACITY);
                    chamber.inventory().setStackInSlot(INPUT, cell(QubitState.prepared(ZERO)));
                    tick(helper, chamber);
                    helper.assertTrue(chamber.inventory().getStackInSlot(OUTPUT).isEmpty(), "the comparator's signal powered the chamber");
                })
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void anotherBasisOrClearStartsAFreshRun(GameTestHelper helper) {
        MeasurementChamberBlockEntity chamber = chamber(helper);
        helper.assertValueEqual(chamber.run(), 0, "run before any measurement");
        measure(helper, chamber, QubitState.prepared(ONE));
        measure(helper, chamber, QubitState.prepared(ONE));
        helper.assertValueEqual(chamber.run(), 1, "run after the first measurement");
        chamber.selectBasis(QubitBasis.Z);
        helper.assertValueEqual(chamber.run(), 1, "run after choosing the same basis");
        helper.assertValueEqual(chamber.count(1), 2L, "counts after choosing the same basis");

        chamber.selectBasis(QubitBasis.Y);
        helper.assertValueEqual(chamber.run(), 2, "run after another basis");
        assertEmptyRun(helper, chamber, QubitBasis.Y);
        measure(helper, chamber, QubitState.prepared(ZERO));
        helper.assertValueEqual(chamber.measurements(), 1L, "measurements in Y");

        chamber.clear();
        helper.assertValueEqual(chamber.run(), 3, "run after Clear");
        assertEmptyRun(helper, chamber, QubitBasis.Y);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aSavedChamberContinuesItsRunExactly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MeasurementChamberBlockEntity chamber = chamber(helper);
        chamber.selectBasis(QubitBasis.X);
        chamber.seedNextRun(99);
        chamber.clear();
        for (int i = 0; i < 30; i++) {
            measure(helper, chamber, QubitState.prepared(ZERO));
        }
        measure(helper, chamber, new QubitState(ZERO, true, QubitState.UNSTAMPED));
        CompoundTag tag = chamber.saveWithFullMetadata(level.registryAccess());
        MeasurementChamberBlockEntity copy = (MeasurementChamberBlockEntity) BlockEntity.loadStatic(chamber.getBlockPos(), chamber.getBlockState(), tag,
                level.registryAccess());
        helper.assertTrue(copy != null, "chamber failed to load");
        helper.assertValueEqual(copy.basis(), QubitBasis.X, "loaded basis");
        helper.assertValueEqual(QubitMeasurementResult.of(copy), QubitMeasurementResult.of(chamber), "loaded counts");
        helper.assertValueEqual(copy.notCounted(), 1L, "loaded uncounted measurements");
        helper.assertValueEqual(copy.lastOutcome(), chamber.lastOutcome(), "loaded last outcome");
        helper.assertValueEqual(copy.run(), chamber.run(), "loaded run");
        for (int i = 0; i < 30; i++) {
            measure(helper, chamber, QubitState.prepared(ZERO));
            measure(helper, copy, QubitState.prepared(ZERO));
            helper.assertValueEqual(copy.lastOutcome(), chamber.lastOutcome(), "outcome " + i + " after loading");
        }

        for (CompoundTag broken : List.of(with(tag, "counts", new LongArrayTag(new long[] {1, 2})), with(tag, "counts", new LongArrayTag(new long[] {1, -2, 0})),
                withInt(tag, "last_outcome", 2))) {
            chamber.loadWithComponents(broken, level.registryAccess());
            helper.assertValueEqual(chamber.measurements(), 0L, "measurements after an impossible save");
            helper.assertValueEqual(chamber.lastOutcome(), MeasurementChamberBlockEntity.NO_OUTCOME, "last outcome after an impossible save");
        }
        CompoundTag unknownBasis = tag.copy();
        unknownBasis.putString("basis", "w");
        chamber.loadWithComponents(unknownBasis, level.registryAccess());
        helper.assertValueEqual(chamber.basis(), QubitBasis.Z, "unknown basis fallback");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theMenuSyncsCountsPast32BitsAndItsButtonsChooseTheBasis(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MeasurementChamberBlockEntity chamber = chamber(helper);
        CompoundTag tag = chamber.saveWithFullMetadata(level.registryAccess());
        tag.putString("basis", "y");
        tag.putInt("run", 4);
        tag.putLongArray("counts", new long[] {5_000_000_000L, 40_000, 70_000});
        tag.putInt("last_outcome", 1);
        chamber.loadWithComponents(tag, level.registryAccess());

        RegistryFriendlyByteBuf extra = new RegistryFriendlyByteBuf(Unpooled.EMPTY_BUFFER, level.registryAccess(), ConnectionType.NEOFORGE);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            MeasurementChamberMenu client = new MeasurementChamberMenu(5, player.getInventory(), extra);
            WideContainerData data = new WideContainerData(chamber.menuData());
            for (int i = 0; i < data.getCount(); i++) {
                client.setData(i, (short) data.get(i));
            }
            helper.assertValueEqual(client.basis(), QubitBasis.Y, "synced basis");
            helper.assertValueEqual(client.count(0), 5_000_000_000L, "synced outcome 0");
            helper.assertValueEqual(client.count(1), 40_000L, "synced outcome 1");
            helper.assertValueEqual(client.notCounted(), 70_000L, "synced not counted");
            helper.assertValueEqual(client.lastOutcome(), 1, "synced last outcome");
            helper.assertValueEqual(client.result(), QubitMeasurementResult.of(chamber), "the run the client judges");

            BlockPos pos = chamber.getBlockPos();
            player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5);
            player.containerMenu = chamber.createMenu(6, player.getInventory(), player);
            press(player, MeasurementChamberMenu.BUTTON_BASIS + QubitBasis.Y.ordinal());
            helper.assertValueEqual(chamber.run(), 4, "run after pressing the chosen basis");
            press(player, MeasurementChamberMenu.BUTTON_BASIS + QubitBasis.X.ordinal());
            helper.assertValueEqual(chamber.basis(), QubitBasis.X, "basis after pressing X");
            helper.assertValueEqual(chamber.run(), 5, "run after pressing X");
            assertEmptyRun(helper, chamber, QubitBasis.X);
            press(player, 99);
            helper.assertValueEqual(chamber.basis(), QubitBasis.X, "basis after an unknown button");
        } finally {
            player.containerMenu = player.inventoryMenu;
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void recordGivesTheRunOnceItCountsSomething(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MeasurementChamberBlockEntity chamber = chamber(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            BlockPos pos = chamber.getBlockPos();
            player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5);
            player.containerMenu = chamber.createMenu(7, player.getInventory(), player);
            press(player, MeasurementChamberMenu.BUTTON_RECORD);
            helper.assertValueEqual(player.getInventory().countItem(QMItems.RESEARCH_DATA.get()), 0, "Research Data before any measurement");
            measure(helper, chamber, new QubitState(ONE, true, QubitState.UNSTAMPED));
            press(player, MeasurementChamberMenu.BUTTON_RECORD);
            helper.assertValueEqual(player.getInventory().countItem(QMItems.RESEARCH_DATA.get()), 0, "Research Data with nothing counted");

            for (int i = 0; i < 3; i++) {
                measure(helper, chamber, QubitState.prepared(ONE));
            }
            press(player, MeasurementChamberMenu.BUTTON_RECORD);
            ResearchData data = findData(player);
            helper.assertTrue(data != null, "no Research Data after Record");
            helper.assertValueEqual(data.result(), new QubitMeasurementResult(QubitBasis.Z, 0, 3), "the recorded result");
            helper.assertValueEqual(data.recorder(), player.getUUID(), "the recorder");

            press(player, MeasurementChamberMenu.BUTTON_CLEAR);
            assertEmptyRun(helper, chamber, QubitBasis.Z);
            press(player, MeasurementChamberMenu.BUTTON_RECORD);
            helper.assertValueEqual(player.getInventory().countItem(QMItems.RESEARCH_DATA.get()), 1, "Research Data after recording a cleared run");
        } finally {
            player.containerMenu = player.inventoryMenu;
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void measurementDataKeepsItsResultThroughSavingAndSyncing(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        QubitMeasurementResult result = new QubitMeasurementResult(QubitBasis.Y, 3_000_000_000L, 1_234);
        ItemStack data = ResearchDataItem.create(new ResearchData(result, UUID.randomUUID(), "test"));
        ItemStack loaded = ItemStack.parseOptional(server.registryAccess(), (CompoundTag) data.save(server.registryAccess()));
        helper.assertValueEqual(loaded.get(QMDataComponents.RESEARCH_DATA), data.get(QMDataComponents.RESEARCH_DATA), "after saving and loading");
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess(), ConnectionType.NEOFORGE);
        try {
            ItemStack.STREAM_CODEC.encode(buf, data);
            helper.assertValueEqual(ItemStack.STREAM_CODEC.decode(buf).get(QMDataComponents.RESEARCH_DATA), data.get(QMDataComponents.RESEARCH_DATA),
                    "after the network");
        } finally {
            buf.release();
        }
        List<Component> lines = new ArrayList<>();
        result.describe(lines);
        NumberFormat format = NumberFormat.getIntegerInstance();
        helper.assertValueEqual(lines.stream().map(Component::getString).toList(), List.of("Basis: Y", "Measurements: " + format.format(3_000_001_234L),
                "|+i⟩: " + format.format(3_000_000_000L), "|−i⟩: " + format.format(1_234), "⟨Y⟩ = 1.000 ± 0.000"), "tooltip lines");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void superpositionWantsZAtRandomAndXForCertain(GameTestHelper helper) {
        List<ExperimentCriterion> criteria = definition(helper, SUPERPOSITION).criteria();
        helper.assertValueEqual(definition(helper, SUPERPOSITION).prerequisites(), List.of(SPIN), "Superposition's prerequisites");
        ExperimentCriterion random = criteria.get(0);
        ExperimentCriterion certain = criteria.get(1);
        helper.assertValueEqual(random, new QubitMeasurementCriterion(Optional.of(QubitBasis.Z), 300, MinMaxBounds.Doubles.atMost(0.2)), "the Z result");
        helper.assertValueEqual(certain, new QubitMeasurementCriterion(Optional.of(QubitBasis.X), 300, MinMaxBounds.Doubles.atLeast(0.9)), "the X result");

        QubitMeasurementResult plusInZ = run(helper, QubitBasis.Z, PLUS, 300, 1);
        QubitMeasurementResult plusInX = run(helper, QubitBasis.X, PLUS, 300, 2);
        QubitMeasurementResult zeroInZ = run(helper, QubitBasis.Z, ZERO, 300, 3);
        QubitMeasurementResult zeroInX = run(helper, QubitBasis.X, ZERO, 300, 4);
        helper.assertTrue(random.test(plusInZ), "|+⟩ in Z doesn't count as random: " + plusInZ);
        helper.assertTrue(certain.test(plusInX), "|+⟩ in X doesn't count as certain: " + plusInX);
        helper.assertFalse(certain.test(plusInZ), "|+⟩ in Z counts as certain");
        helper.assertFalse(random.test(plusInX), "|+⟩ in X counts as random");
        assertFailed(helper, random.checks(zeroInZ), QMLang.CHECK_EXPECTATION);
        assertFailed(helper, certain.checks(zeroInX), QMLang.CHECK_EXPECTATION);

        assertFailed(helper, random.checks(new QubitMeasurementResult(QubitBasis.Y, 150, 150)), QMLang.CHECK_BASIS);
        assertFailed(helper, random.checks(new QubitMeasurementResult(QubitBasis.Z, 150, 149)), QMLang.CHECK_MEASUREMENTS);
        assertFailed(helper, random.checks(new QubitMeasurementResult(QubitBasis.Z, 181, 119)), QMLang.CHECK_EXPECTATION);
        helper.assertTrue(random.test(new QubitMeasurementResult(QubitBasis.Z, 180, 120)), "|⟨Z⟩| = 0.2 doesn't count");
        assertFailed(helper, certain.checks(new QubitMeasurementResult(QubitBasis.X, 0, 0)), QMLang.CHECK_MEASUREMENTS, QMLang.CHECK_EXPECTATION);
        helper.assertTrue(certain.test(new QubitMeasurementResult(QubitBasis.X, 15, 285)), "|−⟩ every time doesn't count as certain");

        helper.assertFalse(random.test(new SternGerlachResult(List.of(), 1_000, 0, 0, 1_000)), "a Stern–Gerlach run counts");
        ExperimentCriterion spin = definition(helper, SPIN).criteria().getFirst();
        helper.assertFalse(spin.test(plusInX), "a qubit measurement counts as a Stern–Gerlach run");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void anExpectationRangeNeedsEnoughMeasurementsToSettleIt(GameTestHelper helper) {
        assertParses(helper, "{\"type\": \"qmech:qubit_measurement\", \"basis\": \"z\", \"expectation\": {\"max\": 0.2}}", false);
        assertParses(helper, "{\"type\": \"qmech:qubit_measurement\", \"min_measurements\": 99, \"expectation\": {\"max\": 0.2}}", false);
        assertParses(helper, "{\"type\": \"qmech:qubit_measurement\", \"min_measurements\": 100, \"expectation\": {\"max\": 0.2}}", true);
        assertParses(helper, "{\"type\": \"qmech:qubit_measurement\", \"basis\": \"y\", \"min_measurements\": 10}", true);
        assertParses(helper, "{\"type\": \"qmech:qubit_measurement\", \"basis\": \"w\"}", false);
        assertParses(helper, "{\"type\": \"qmech:qubit_measurement\", \"min_measurements\": -1}", false);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void twoRunsCompleteSuperpositionOnceSpinIsDone(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UUID player = UUID.randomUUID();
        QubitMeasurementResult random = new QubitMeasurementResult(QubitBasis.Z, 156, 144);
        QubitMeasurementResult certain = new QubitMeasurementResult(QubitBasis.X, 300, 0);
        helper.assertFalse(Research.isAvailable(server, player, SUPERPOSITION), "Superposition is open before Spin");
        helper.assertValueEqual(Research.submit(server, player, random), List.of(), "credits before Spin");

        Research.grant(server, player, SPIN);
        helper.assertValueEqual(Research.submit(server, player, random), List.of(new Research.Credit(SUPERPOSITION, 0, false)), "credits for Z");
        helper.assertValueEqual(Research.submit(server, player, certain), List.of(new Research.Credit(SUPERPOSITION, 1, true)), "credits for X");
        helper.assertTrue(Research.isComplete(helper.getLevel(), player, SUPERPOSITION), "Superposition isn't complete");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 400)
    public static void theStationCountsMeasurementData(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        Research.grant(helper.getLevel().getServer(), owner, SPIN);
        helper.setBlock(CHAMBER, QMBlocks.RESEARCH_STATION.get());
        ResearchStationBlockEntity station = helper.getBlockEntity(CHAMBER);
        station.energy().setEnergy(ResearchStationBlockEntity.CAPACITY);
        station.setOwner(owner);
        QubitMeasurementResult certain = new QubitMeasurementResult(QubitBasis.X, 0, 350);
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, ResearchDataItem.create(new ResearchData(certain, owner, "test")));

        helper.succeedWhen(() -> {
            helper.assertValueEqual(station.outcome(), ResearchStationBlockEntity.Outcome.COUNTED, "the station's outcome");
            helper.assertValueEqual(station.outcomeResearch(), SUPERPOSITION, "the outcome's research");
            helper.assertValueEqual(Research.progress(helper.getLevel().getServer(), owner).metCriteria(SUPERPOSITION), Set.of(1), "criteria met");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void spinUnlocksTheMeasurementChamber(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        helper.setBlock(CHAMBER, QMBlocks.LABORATORY_WORKBENCH.get());
        LaboratoryWorkbenchBlockEntity bench = helper.getBlockEntity(CHAMBER);
        bench.setOwner(owner);
        bench.energy().setEnergy(LaboratoryWorkbenchBlockEntity.CAPACITY);
        ItemStack[] ingredients = {new ItemStack(Items.IRON_INGOT, 4), new ItemStack(QMItems.NIOBIUM_INGOT.get(), 2), new ItemStack(Items.GLASS),
                new ItemStack(QMItems.SILICON.get(), 2), new ItemStack(Items.OBSERVER)};
        for (int slot = 0; slot < ingredients.length; slot++) {
            bench.inventory().setStackInSlot(slot, ingredients[slot]);
        }
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertValueEqual(bench.progress(), 0, "progress before Spin");
                    helper.assertValueEqual(bench.missingResearch(), SPIN, "required research");
                    Research.grant(helper.getLevel().getServer(), owner, SPIN);
                })
                .thenWaitUntil(() -> helper.assertTrue(bench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT)
                        .is(QMItems.MEASUREMENT_CHAMBER.get()), "expected a Measurement Chamber"))
                .thenSucceed();
    }

    /** The hopper staircase of the guide's Superposition page: 27 empty cells through Generator, H and the chamber, each counted once. */
    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7, timeoutTicks = 800)
    public static void theGuidesHopperLineMeasuresAChestOfCells(GameTestHelper helper) {
        ChestBlockEntity output = hopperLine(helper, QMBlocks.MEASUREMENT_CHAMBER.get(), new BlockPos(2, 3, 0));
        MeasurementChamberBlockEntity chamber = helper.getBlockEntity(new BlockPos(2, 2, 0));
        long start = helper.getTick();
        helper.succeedWhen(() -> {
            int cells = 0;
            for (int slot = 0; slot < output.getContainerSize(); slot++) {
                ItemStack cell = output.getItem(slot);
                if (!cell.isEmpty()) {
                    QubitState state = cell.get(QMDataComponents.QUBIT_STATE);
                    helper.assertTrue(state != null && state.measured() && Math.abs(state.vector().z()) == 1, "a cell left unmeasured: " + state);
                    cells++;
                }
            }
            helper.assertValueEqual(cells, 27, "cells in the bottom chest");
            helper.assertValueEqual(QubitMeasurementResult.of(chamber).counted(), 27L, "counted measurements");
            helper.assertValueEqual(chamber.notCounted(), 0L, "measurements not counted");
            QuantumMechanics.LOGGER.info("The guide's hopper line measured 27 cells in {} ticks", helper.getTick() - start);
        });
    }

    /** The Viewer uses the same staircase with its power source moved off the top of the detector. */
    static ChestBlockEntity hopperLine(GameTestHelper helper, Block detector, BlockPos secondPower) {
        BlockPos top = new BlockPos(0, 6, 0);
        BlockPos bottom = new BlockPos(2, 0, 0);
        helper.setBlock(top, Blocks.CHEST);
        helper.setBlock(top.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        helper.setBlock(new BlockPos(0, 4, 0), QMBlocks.QUBIT_GENERATOR.get());
        helper.setBlock(new BlockPos(0, 3, 0), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
        helper.setBlock(new BlockPos(1, 3, 0), QMBlocks.GATE_STATION.get());
        helper.setBlock(new BlockPos(1, 2, 0), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
        helper.setBlock(new BlockPos(2, 2, 0), detector);
        helper.setBlock(new BlockPos(2, 1, 0), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        helper.setBlock(bottom, Blocks.CHEST);
        for (BlockPos pos : List.of(new BlockPos(1, 4, 0), secondPower)) {
            helper.setBlock(pos, QMBlocks.BASIC_GENERATOR.get());
            BasicGeneratorBlockEntity generator = helper.getBlockEntity(pos);
            generator.inventory().setStackInSlot(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
        }
        ChestBlockEntity input = helper.getBlockEntity(top);
        for (int slot = 0; slot < input.getContainerSize(); slot++) {
            input.setItem(slot, QMItems.QUBIT_CELL.toStack());
        }
        return helper.getBlockEntity(bottom);
    }

    private static MeasurementChamberBlockEntity chamber(GameTestHelper helper) {
        helper.setBlock(CHAMBER, QMBlocks.MEASUREMENT_CHAMBER.get());
        return helper.getBlockEntity(CHAMBER);
    }

    private static ItemStack cell(QubitState state) {
        ItemStack cell = QMItems.QUBIT_CELL.toStack();
        cell.set(QMDataComponents.QUBIT_STATE, state);
        return cell;
    }

    private static ItemStack pass(GameTestHelper helper, QubitMachineBlockEntity machine, ItemStack cell) {
        machine.energy().setEnergy(QubitMachineBlockEntity.CAPACITY);
        machine.inventory().setStackInSlot(INPUT, cell);
        tick(helper, machine);
        ItemStack out = machine.inventory().extractItem(OUTPUT, 1, false);
        helper.assertTrue(out.is(QMItems.QUBIT_CELL.get()) && machine.inventory().getStackInSlot(INPUT).isEmpty(), "the machine didn't pass the cell on");
        return out;
    }

    private static ItemStack measure(GameTestHelper helper, MeasurementChamberBlockEntity chamber, QubitState state) {
        return pass(helper, chamber, cell(state));
    }

    private static ItemStack prepareAndMeasure(GameTestHelper helper, QubitGeneratorBlockEntity generator, GateStationBlockEntity station,
            MeasurementChamberBlockEntity chamber, ItemStack cell) {
        return pass(helper, chamber, pass(helper, station, pass(helper, generator, cell)));
    }

    private static QubitMeasurementResult run(GameTestHelper helper, QubitBasis basis, BlochVector state, int count, long seed) {
        MeasurementChamberBlockEntity chamber = chamber(helper);
        chamber.selectBasis(basis);
        chamber.seedNextRun(seed);
        chamber.clear();
        for (int i = 0; i < count; i++) {
            measure(helper, chamber, QubitState.prepared(state));
        }
        return QubitMeasurementResult.of(chamber);
    }

    private static void tick(GameTestHelper helper, MachineBlockEntity machine) {
        MachineBlockEntity.serverTick(helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
    }

    private static void press(ServerPlayer player, int button) {
        MenuActionPayload.dispatch(new MenuButtonPayload(player.containerMenu.containerId, button), player);
    }

    private static void assertEmptyRun(GameTestHelper helper, MeasurementChamberBlockEntity chamber, QubitBasis basis) {
        helper.assertValueEqual(chamber.basis(), basis, "basis");
        helper.assertValueEqual(chamber.measurements(), 0L, "measurements in a new run");
        helper.assertValueEqual(chamber.lastOutcome(), MeasurementChamberBlockEntity.NO_OUTCOME, "last outcome in a new run");
    }

    private static void assertComparator(GameTestHelper helper, BlockPos comparator, int expected, String when) {
        ComparatorBlockEntity entity = helper.getBlockEntity(comparator);
        helper.assertValueEqual(entity.getOutputSignal(), expected, "comparator " + when);
    }

    private static void assertFailed(GameTestHelper helper, List<Check> checks, QMLang... failing) {
        Set<Component> failed = checks.stream().filter(check -> !check.passed()).map(Check::label).collect(Collectors.toSet());
        helper.assertValueEqual(failed, Arrays.stream(failing).map(label -> (Component) label.translate()).collect(Collectors.toSet()), "failed checks");
    }

    private static void assertParses(GameTestHelper helper, String json, boolean valid) {
        DataResult<ExperimentCriterion> parsed = ExperimentCriterion.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
        helper.assertValueEqual(parsed.result().isPresent(), valid, "whether " + json + " parses (" + parsed.error().map(Object::toString).orElse("no error") + ")");
    }

    private static ResearchDefinition definition(GameTestHelper helper, ResourceLocation id) {
        ResearchDefinition definition = Research.registry(helper.getLevel().registryAccess()).get(id);
        if (definition == null) {
            helper.fail("no research " + id);
        }
        return definition;
    }

    @Nullable
    private static ResearchData findData(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(QMItems.RESEARCH_DATA.get())) {
                return stack.get(QMDataComponents.RESEARCH_DATA);
            }
        }
        return null;
    }

    private static CompoundTag with(CompoundTag tag, String key, LongArrayTag value) {
        CompoundTag copy = tag.copy();
        copy.put(key, value);
        return copy;
    }

    private static CompoundTag withInt(CompoundTag tag, String key, int value) {
        CompoundTag copy = tag.copy();
        copy.putInt(key, value);
        return copy;
    }
}
