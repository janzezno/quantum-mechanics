package qmech.gametest;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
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
import qmech.common.qubit.EntanglementSourceBlockEntity;
import qmech.common.qubit.GateStationBlockEntity;
import qmech.common.qubit.MeasurementChamberBlockEntity;
import qmech.common.qubit.PairSavedData;
import qmech.common.qubit.QubitBasis;
import qmech.common.qubit.QubitCellItem;
import qmech.common.qubit.QubitGeneratorBlockEntity;
import qmech.common.qubit.QubitMachineBlockEntity;
import qmech.common.qubit.QubitState;
import qmech.common.qubit.QubitStorageBlockEntity;
import qmech.common.qubit.Qubits;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.physics.quantum.BellState;
import qmech.physics.quantum.BlochVector;
import qmech.physics.quantum.Chsh;
import qmech.physics.quantum.Concurrence;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.DensityMatrix;
import qmech.physics.thermal.ThermalCoupler;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class EntanglementSourceGameTests {

    private static final BlockPos CORE = new BlockPos(8, 2, 8);
    private static final BlockPos SOURCE = CORE.west();
    private static final BlockPos FIRST = new BlockPos(1, 1, 1);
    private static final BlockPos SECOND = new BlockPos(3, 1, 1);
    private static final int LAG = DilutionRefrigeratorBlockEntity.FORMATION_INTERVAL + 2;
    private static final int LOADED_LAG = LAG + DilutionRefrigeratorBlockEntity.SAMPLE_INTERVAL;
    private static final int PAIRS = 16;
    private static final double TOLERANCE = 1e-12;
    private static final Chsh STANDARD = new Chsh(0, Math.PI / 2, Math.PI / 4, -Math.PI / 4);

    private EntanglementSourceGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 200)
    public static void aColdRefrigeratorMakesNearlyPerfectPairs(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        DilutionRefrigeratorBlockEntity fridge = DilutionRefrigeratorGameTests.build(helper, CORE, Direction.NORTH);
        DilutionRefrigeratorGameTests.setTemperature(helper, fridge, Cryogenics.DILUTION_BASE_TEMPERATURE);
        helper.runAfterDelay(LOADED_LAG, () -> {
            EntanglementSourceBlockEntity source = source(helper);
            source.inventory().setStackInSlot(EntanglementSourceBlockEntity.INPUT, QMItems.QUBIT_CELL.toStack(3));
            fridge.energy().setEnergy(DilutionRefrigeratorBlockEntity.CAPACITY);
            long start = helper.getTick();
            helper.succeedWhen(() -> {
                ItemStack pair = source.inventory().getStackInSlot(EntanglementSourceBlockEntity.OUTPUT);
                helper.assertTrue(!pair.isEmpty(), "no pair yet");
                helper.assertValueEqual(pair.getCount(), 2, "cells in the pair's stack");
                helper.assertValueEqual(source.inventory().getStackInSlot(EntanglementSourceBlockEntity.INPUT).getCount(), 1, "empty cells left");
                long cooling = DilutionRefrigeratorBlockEntity.ENERGY_PER_TICK * (helper.getTick() - start);
                helper.assertValueEqual(DilutionRefrigeratorBlockEntity.CAPACITY - fridge.energy().getEnergyStored() - cooling,
                        (long) EntanglementSourceBlockEntity.ENERGY_PER_TICK * EntanglementSourceBlockEntity.TICKS_PER_PAIR, "FE drawn for the pair");
                QubitState shared = pair.get(QMDataComponents.QUBIT_STATE);
                helper.assertTrue(shared != null && shared.entangled() && shared.pair().half() == QubitState.PairHalf.UNASSIGNED,
                        "the stack names no half");
                helper.assertValueEqual(pair.get(QMDataComponents.PAIR_TAG), (int) (shared.pair().id().getMostSignificantBits() >>> 48), "pair tag");
                DensityMatrix made = PairSavedData.get(server).snapshot(shared.pair().id(), 0).state();
                DensityMatrix expected = ThermalCoupler.pair(BellState.PHI_PLUS, Environments.QUBIT_FREQUENCY, Cryogenics.DILUTION_BASE_TEMPERATURE);
                assertSame(helper, expected, made);
                helper.assertTrue(Concurrence.of(made) > 0.999_999, "concurrence at the base: " + Concurrence.of(made));
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 200)
    public static void aWarmRefrigeratorMakesPairsTooNoisyForABellTest(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        DilutionRefrigeratorGameTests.build(helper, CORE, Direction.NORTH);
        EntanglementSourceBlockEntity source = source(helper);
        source.inventory().setStackInSlot(EntanglementSourceBlockEntity.INPUT, QMItems.QUBIT_CELL.toStack(2));
        helper.succeedWhen(() -> {
            ItemStack pair = source.inventory().getStackInSlot(EntanglementSourceBlockEntity.OUTPUT);
            helper.assertTrue(!pair.isEmpty(), "no pair yet");
            helper.assertTrue(source.temperature() > 100, "the refrigerator only started precooling: " + source.temperature() + " K");
            helper.assertTrue(source.visibility() < 1e-4, "pair quality while precooling: " + source.visibility());
            DensityMatrix made = PairSavedData.get(server).snapshot(pair.get(QMDataComponents.QUBIT_STATE).pair().id(), 0).state();
            helper.assertValueEqual(Concurrence.of(made), 0.0, "concurrence");
            helper.assertTrue(STANDARD.expected(made).s() < 0.01, "S of a pair made while precooling: " + STANDARD.expected(made).s());
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 200)
    public static void aSourceWorksOnlyInAFormedRunningRefrigerator(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = DilutionRefrigeratorGameTests.build(helper, CORE, Direction.NORTH);
        fridge.energy().setEnergy(0);
        helper.setBlock(CORE, Blocks.TORCH);
        EntanglementSourceBlockEntity source = source(helper);
        source.inventory().setStackInSlot(EntanglementSourceBlockEntity.INPUT, QMItems.QUBIT_CELL.toStack(2));
        helper.runAfterDelay(LAG, () -> {
            helper.assertValueEqual(source.status(), EntanglementSourceBlockEntity.STATUS_UNLINKED, "status in an unformed refrigerator");
            helper.assertTrue(Double.isNaN(source.visibility()), "an unlinked source shows a pair quality");
            helper.setBlock(CORE, Blocks.AIR);
            helper.runAfterDelay(LAG, () -> {
                helper.assertValueEqual(source.status(), EntanglementSourceBlockEntity.STATUS_STOPPED, "status in an unpowered refrigerator");
                helper.assertValueEqual(source.progress(), 0, "progress while stopped");
                fridge.energy().setEnergy(DilutionRefrigeratorBlockEntity.CAPACITY);
                helper.runAfterDelay(2, () -> {
                    helper.assertValueEqual(source.status(), EntanglementSourceBlockEntity.STATUS_ENTANGLING, "status once the refrigerator runs");
                    helper.setBlock(CORE.east(), Blocks.AIR);
                    helper.runAfterDelay(LAG, () -> {
                        helper.assertValueEqual(source.status(), EntanglementSourceBlockEntity.STATUS_UNLINKED, "status after a casing broke");
                        helper.assertTrue(source.inventory().getStackInSlot(EntanglementSourceBlockEntity.OUTPUT).isEmpty(), "a pair from a broken cryostat");
                        helper.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 200)
    public static void anIdleSourceSaysWhatItNeeds(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = DilutionRefrigeratorGameTests.build(helper, CORE, Direction.NORTH);
        EntanglementSourceBlockEntity source = source(helper);
        for (Direction side : Direction.values()) {
            helper.assertTrue(source.energyCapability(side) == null, "the source offers FE on its " + side + " face");
        }
        source.inventory().setStackInSlot(EntanglementSourceBlockEntity.INPUT, QMItems.QUBIT_CELL.toStack());
        helper.runAfterDelay(LAG, () -> {
            helper.assertValueEqual(source.status(), EntanglementSourceBlockEntity.STATUS_NO_CELLS, "status with one cell");
            helper.assertValueEqual(source.menuData().get(MachineBlockEntity.DATA_ENERGY), fridge.energy().getEnergyStored(), "FE on the energy bar");
            source.inventory().setStackInSlot(EntanglementSourceBlockEntity.INPUT, QMItems.QUBIT_CELL.toStack(2));
            source.setRedstoneControl(RedstoneControl.NEVER);
            helper.runAfterDelay(2, () -> {
                helper.assertValueEqual(source.status(), EntanglementSourceBlockEntity.STATUS_PAUSED, "status when switched off");
                source.setRedstoneControl(RedstoneControl.IGNORED);
                source.inventory().setStackInSlot(EntanglementSourceBlockEntity.OUTPUT, QMItems.QUBIT_CELL.toStack());
                helper.runAfterDelay(2, () -> {
                    helper.assertValueEqual(source.status(), EntanglementSourceBlockEntity.STATUS_OUTPUT_FULL, "status with a full output");
                    helper.assertValueEqual(source.progress(), 0, "progress while idle");
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 200)
    public static void aSourceNeverTakesThePowerTheCoolingNeeds(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = DilutionRefrigeratorGameTests.build(helper, CORE, Direction.NORTH);
        EntanglementSourceBlockEntity source = source(helper);
        source.inventory().setStackInSlot(EntanglementSourceBlockEntity.INPUT, QMItems.QUBIT_CELL.toStack(2));
        int scarce = DilutionRefrigeratorBlockEntity.ENERGY_PER_TICK + EntanglementSourceBlockEntity.ENERGY_PER_TICK - 1;
        fridge.energy().setEnergy(scarce);
        helper.onEachTick(() -> fridge.energy().setEnergy(scarce));
        helper.runAfterDelay(LAG, () -> {
            helper.assertTrue(fridge.isRunning(), "the source stopped the cooling");
            helper.assertValueEqual(source.status(), EntanglementSourceBlockEntity.STATUS_NO_POWER, "status on scarce power");
            helper.assertValueEqual(source.progress(), 0, "progress on scarce power");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 200)
    public static void progressSurvivesAReload(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = DilutionRefrigeratorGameTests.build(helper, CORE, Direction.NORTH);
        DilutionRefrigeratorGameTests.setTemperature(helper, fridge, Cryogenics.DILUTION_BASE_TEMPERATURE);
        EntanglementSourceBlockEntity source = source(helper);
        source.inventory().setStackInSlot(EntanglementSourceBlockEntity.INPUT, QMItems.QUBIT_CELL.toStack(2));
        helper.succeedWhen(() -> {
            helper.assertTrue(source.progress() > 5, "no progress yet");
            CompoundTag saved = source.saveWithoutMetadata(helper.getLevel().registryAccess());
            EntanglementSourceBlockEntity loaded = new EntanglementSourceBlockEntity(source.getBlockPos(), source.getBlockState());
            loaded.loadWithComponents(saved, helper.getLevel().registryAccess());
            helper.assertValueEqual(loaded.progress(), source.progress(), "progress after a reload");
            helper.assertTrue(loaded.controller() == null, "the link was saved");
        });
    }

    /** A pair's stack names no half: the first cell read takes half 0, the second half 1, and a third copy is lost. */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theCellsOfAStackTakeTheirHalvesWhenFirstRead(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        for (QubitBasis basis : List.of(QubitBasis.Z, QubitBasis.X)) {
            MeasurementChamberBlockEntity alice = EntangledCellGameTests.chamber(helper, FIRST, basis, 21);
            MeasurementChamberBlockEntity bob = EntangledCellGameTests.chamber(helper, SECOND, basis, 22);
            int ones = 0;
            for (int i = 0; i < PAIRS; i++) {
                ItemStack stack = pairStack(helper, BellState.PHI_PLUS.werner(1));
                QubitState shared = stack.get(QMDataComponents.QUBIT_STATE);
                long now = helper.getLevel().getGameTime();
                QubitState first = Qubits.settle(server, shared, Decoherence.NONE, now);
                QubitState second = Qubits.settle(server, shared, Decoherence.NONE, now);
                QubitState third = Qubits.settle(server, shared, Decoherence.NONE, now);
                helper.assertTrue(first.entangled() && first.pair().half() == 0, "the first cell read didn't take half 0");
                helper.assertTrue(second.entangled() && second.pair().half() == 1, "the second cell read didn't take half 1");
                helper.assertTrue(!third.entangled() && third.measured() && third.vector().equals(BlochVector.MIXED), "a third copy kept a qubit");
                QubitState kept = Qubits.settle(server, first, Decoherence.NONE, now);
                helper.assertTrue(kept.entangled(), "a third copy took the first cell's half");
                EntangledCellGameTests.pass(helper, alice, cell(kept));
                EntangledCellGameTests.pass(helper, bob, cell(second));
                // Φ+ gives equal outcomes along z and along x.
                helper.assertValueEqual(bob.lastOutcome(), alice.lastOutcome(), basis + " outcomes of pair " + i);
                ones += alice.lastOutcome();
            }
            helper.assertTrue(ones > 0 && ones < PAIRS, basis + ": every pair gave the same outcome");
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aMachineSlotTakesOneCellOfAPair(GameTestHelper helper) {
        helper.setBlock(FIRST, QMBlocks.MEASUREMENT_CHAMBER.get());
        MeasurementChamberBlockEntity chamber = helper.getBlockEntity(FIRST);
        helper.setBlock(SECOND, QMBlocks.QUBIT_STORAGE.get());
        IItemHandler storage = helper.<QubitStorageBlockEntity>getBlockEntity(SECOND).inventory().automation();
        ItemStack stack = pairStack(helper, BellState.PHI_PLUS.werner(1));
        helper.assertValueEqual(stack.getMaxStackSize(), 2, "a pair's stack size");
        IItemHandler input = chamber.inventory().automation();
        helper.assertValueEqual(input.insertItem(QubitMachineBlockEntity.INPUT, stack.copy(), false).getCount(), 1, "cells left out of the chamber");
        helper.assertValueEqual(chamber.inventory().getStackInSlot(QubitMachineBlockEntity.INPUT).getCount(), 1, "cells in the chamber");
        helper.assertValueEqual(storage.insertItem(0, stack.copy(), false).getCount(), 1, "cells left out of a storage slot");
        ItemStack empties = QMItems.QUBIT_CELL.toStack(4);
        helper.assertTrue(chamber.inventory().getStackLimit(QubitMachineBlockEntity.INPUT, empties) > 1, "empty cells still stack in a machine");
        ItemStack single = stack.copyWithCount(1);
        single.remove(QMDataComponents.PAIR_TAG);
        helper.assertValueEqual(single.getMaxStackSize(), 1, "a prepared cell without a pair tag stacks");
        Qubits.discard(helper.getLevel().getServer(), stack.get(QMDataComponents.QUBIT_STATE));
        Qubits.discard(helper.getLevel().getServer(), stack.get(QMDataComponents.QUBIT_STATE));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void destroyingAPairsStackFreesBothHalves(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ItemStack whole = pairStack(helper, BellState.PHI_PLUS.werner(1));
        UUID id = whole.get(QMDataComponents.QUBIT_STATE).pair().id();
        drop(helper, whole).kill();
        helper.assertTrue(PairSavedData.get(server).snapshot(id, 0) == null && PairSavedData.get(server).snapshot(id, 1) == null,
                "a burnt stack kept a half");

        ItemStack split = pairStack(helper, BellState.PHI_PLUS.werner(1));
        UUID other = split.get(QMDataComponents.QUBIT_STATE).pair().id();
        ItemStack kept = split.split(1);
        drop(helper, split).discard();
        helper.assertTrue(PairSavedData.get(server).snapshot(other, 0) == null, "the destroyed cell didn't take a half");
        QubitState alone = Qubits.settle(server, kept.get(QMDataComponents.QUBIT_STATE), Decoherence.NONE, helper.getLevel().getGameTime());
        helper.assertTrue(!alone.entangled() && !alone.measured(), "the cell left over isn't a single unmeasured qubit");
        // Either half of Φ+ alone is maximally mixed.
        helper.assertTrue(distance(alone.vector(), BlochVector.MIXED) < TOLERANCE, "the cell left over: " + alone.vector());
        helper.assertTrue(PairSavedData.get(server).snapshot(other, 1) == null, "the pair outlived both cells");
        helper.succeed();
    }

    /** The tag goes with an action on its own cell, never because of what happens to the partner. */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyACellsOwnMeasurementOrResetRemovesItsTag(GameTestHelper helper) {
        MeasurementChamberBlockEntity chamber = EntangledCellGameTests.chamber(helper, FIRST, QubitBasis.Z, 3);
        helper.setBlock(SECOND, QMBlocks.GATE_STATION.get());
        GateStationBlockEntity station = helper.getBlockEntity(SECOND);
        ItemStack stack = pairStack(helper, BellState.PHI_PLUS.werner(1));
        ItemStack partner = stack.split(1);
        ItemStack measured = EntangledCellGameTests.pass(helper, chamber, stack);
        helper.assertFalse(measured.has(QMDataComponents.PAIR_TAG), "a measured cell kept its tag");
        ItemStack gated = EntangledCellGameTests.pass(helper, station, partner);
        helper.assertFalse(gated.get(QMDataComponents.QUBIT_STATE).entangled(), "the partner of a measured half is still entangled");
        helper.assertTrue(gated.has(QMDataComponents.PAIR_TAG), "the partner's measurement took the tag");

        BlockPos generatorPos = new BlockPos(1, 1, 2);
        helper.setBlock(generatorPos, QMBlocks.QUBIT_GENERATOR.get());
        QubitGeneratorBlockEntity generator = helper.getBlockEntity(generatorPos);
        helper.assertFalse(EntangledCellGameTests.pass(helper, generator, gated).has(QMDataComponents.PAIR_TAG), "a reset cell kept its tag");
        helper.succeed();
    }

    private static EntanglementSourceBlockEntity source(GameTestHelper helper) {
        helper.setBlock(SOURCE, QMBlocks.ENTANGLEMENT_SOURCE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.WEST));
        return helper.getBlockEntity(SOURCE);
    }

    private static ItemStack pairStack(GameTestHelper helper, DensityMatrix pair) {
        QubitState shared = Qubits.sharedPair(helper.getLevel().getServer(), pair, helper.getLevel().getGameTime());
        helper.assertTrue(shared != null, "no room for a pair");
        return QubitCellItem.pairOf(shared);
    }

    private static ItemStack cell(QubitState state) {
        ItemStack cell = QMItems.QUBIT_CELL.toStack();
        cell.set(QMDataComponents.QUBIT_STATE, state);
        return cell;
    }

    private static ItemEntity drop(GameTestHelper helper, ItemStack stack) {
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.5, 1.5));
        ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    private static void assertSame(GameTestHelper helper, DensityMatrix expected, DensityMatrix actual) {
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                double re = Math.abs(expected.get(row, col).re() - actual.get(row, col).re());
                double im = Math.abs(expected.get(row, col).im() - actual.get(row, col).im());
                helper.assertTrue(re <= TOLERANCE && im <= TOLERANCE, "entry " + row + ", " + col + ": expected " + expected.get(row, col) + ", got "
                        + actual.get(row, col));
            }
        }
    }

    private static double distance(BlochVector a, BlochVector b) {
        return Math.sqrt(Math.pow(a.x() - b.x(), 2) + Math.pow(a.y() - b.y(), 2) + Math.pow(a.z() - b.z(), 2));
    }
}
