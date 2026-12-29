package qmech.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.beamline.DetectionScreenBlockEntity;
import qmech.common.beamline.LaserEmitterBlockEntity;
import qmech.common.beamline.LightFilter;
import qmech.common.beamline.LightSetup;
import qmech.common.beamline.PhotoelectricCellBlockEntity;
import qmech.common.beamline.SinglePhotonDetectorBlockEntity;
import qmech.common.beamline.SpinDetectorBlockEntity;
import qmech.common.beamline.SpinSetup;
import qmech.common.energy.BasicGeneratorBlockEntity;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.materials.MineralDigesterBlockEntity;
import qmech.common.materials.MineralDigestingRecipe;
import qmech.common.qubit.BellTestApparatusBlockEntity;
import qmech.common.qubit.QubitMachineBlockEntity;
import qmech.common.qubit.QubitState;
import qmech.common.qubit.QubitStorageBlockEntity;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.research.ResearchStationBlockEntity;
import qmech.common.scanner.ProbeMagazine;
import qmech.common.scanner.ScannerDockBlockEntity;
import qmech.compat.jade.JadeReading;
import qmech.physics.quantum.BlochVector;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class JadeGameTests {

    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    private static final BlockPos BESIDE = new BlockPos(2, 1, 1);

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void jadeReadsUnsidedEnergyAndKeepsPausedRecipeProgress(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.LABORATORY_WORKBENCH.get());
        LaboratoryWorkbenchBlockEntity bench = helper.getBlockEntity(CENTER);
        bench.inventory().setStackInSlot(0, new ItemStack(Items.SAND, 2));
        bench.inventory().setStackInSlot(1, new ItemStack(Items.COAL));
        bench.energy().setEnergy(LaboratoryWorkbenchBlockEntity.CAPACITY);
        IEnergyStorage energy = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, bench.getBlockPos(), null);
        helper.assertTrue(energy == bench.energy(), "Jade must see the same FE buffer as the menu");
        check(helper, CENTER, new CompoundTag());
        tick(bench, LaboratoryRecipe.DEFAULT_TIME / 4);
        bench.energy().setEnergy(0);
        tick(bench, 1);
        check(helper, CENTER, number(JadeReading.PROGRESS, 25));

        helper.setBlock(BESIDE, QMBlocks.MINERAL_DIGESTER.get());
        MineralDigesterBlockEntity digester = helper.getBlockEntity(BESIDE);
        digester.inventory().setStackInSlot(MineralDigesterBlockEntity.MINERAL_SLOT, new ItemStack(Items.RAW_COPPER, 4));
        digester.energy().setEnergy(MineralDigesterBlockEntity.CAPACITY);
        tick(digester, MineralDigestingRecipe.DEFAULT_TIME / 2);
        check(helper, BESIDE, number(JadeReading.PROGRESS, 50));
        tick(digester, MineralDigestingRecipe.DEFAULT_TIME / 2);
        check(helper, BESIDE, new CompoundTag());
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void fuelCountsDownWhileResearchCountsUp(GameTestHelper helper) {
        ResearchStationBlockEntity station = ResearchStationGameTests.station(helper, null);
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, QMItems.RESEARCH_DATA.toStack());
        tick(station, ResearchStationBlockEntity.ANALYSE_TIME / 4);
        check(helper, CENTER, number(JadeReading.PROGRESS, 25));

        helper.setBlock(BESIDE, QMBlocks.BASIC_GENERATOR.get());
        BasicGeneratorBlockEntity generator = helper.getBlockEntity(BESIDE);
        generator.inventory().setStackInSlot(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
        tick(generator, 160);
        check(helper, BESIDE, number(JadeReading.FUEL, 90));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void storageRevealsOnlyThePreparedTotalAndLeavesClocksAlone(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.QUBIT_STORAGE.get());
        QubitStorageBlockEntity storage = helper.getBlockEntity(CENTER);
        ItemStack first = prepared();
        storage.inventory().setStackInSlot(0, first);
        storage.inventory().setStackInSlot(1, prepared());
        storage.inventory().setStackInSlot(2, prepared());
        ItemStack cartridge = QMItems.QUBIT_CARTRIDGE.toStack();
        cartridge.set(QMDataComponents.QUBIT_STATE, QubitState.prepared(BlochVector.MIXED, 1));
        storage.inventory().setStackInSlot(3, cartridge);
        QubitState state = first.get(QMDataComponents.QUBIT_STATE);
        helper.runAfterDelay(3, () -> {
            check(helper, CENTER, number(JadeReading.PREPARED, 39));
            helper.assertTrue(storage.inventory().getStackInSlot(0).get(QMDataComponents.QUBIT_STATE) == state, "looking settled or replaced a cell");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void dockCountsLooseCellsAndTheMagazineWithoutSendingEither(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.SCANNER_DOCK.get());
        ScannerDockBlockEntity dock = helper.getBlockEntity(CENTER);
        ItemStack scanner = QMItems.QUANTUM_SCANNER.toStack();
        QubitState state = QubitState.prepared(BlochVector.MIXED, 1);
        scanner.set(QMDataComponents.PROBE_MAGAZINE, new ProbeMagazine(List.of(state, state.collapse(new BlochVector(0, 0, 1))), 3));
        dock.inventory().setStackInSlot(ScannerDockBlockEntity.SCANNER, scanner);
        dock.inventory().setStackInSlot(ScannerDockBlockEntity.INPUT, prepared());
        dock.inventory().setStackInSlot(ScannerDockBlockEntity.OUTPUT, new ItemStack(QMItems.QUBIT_CELL.get(), 7));
        CompoundTag expected = number(JadeReading.PREPARED, 3);
        expected.putLong(JadeReading.EMPTY.name(), 10);
        check(helper, CENTER, expected);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theBellTestShowsHowFarItsBatchIs(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.BELL_TEST_APPARATUS.get());
        BellTestApparatusBlockEntity apparatus = helper.getBlockEntity(CENTER);
        CompoundTag saved = apparatus.saveWithoutMetadata(helper.getLevel().registryAccess());
        saved.putIntArray("equal", new int[]{30, 20, 10, 0});
        saved.putIntArray("different", new int[]{0, 10, 20, 10});
        apparatus.loadWithComponents(saved, helper.getLevel().registryAccess());
        check(helper, CENTER, number(JadeReading.PROGRESS, 25));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyFreshMeasurementsCountOnTheChamberAndViewer(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.MEASUREMENT_CHAMBER.get());
        helper.setBlock(BESIDE, QMBlocks.BLOCH_VIEWER.get());
        for (BlockPos pos : List.of(CENTER, BESIDE)) {
            QubitMachineBlockEntity machine = helper.getBlockEntity(pos);
            machine.energy().setEnergy(QubitMachineBlockEntity.CAPACITY);
            machine.inventory().setStackInSlot(QubitMachineBlockEntity.INPUT, prepared());
            tick(machine, 1);
            ItemStack measured = machine.inventory().extractItem(QubitMachineBlockEntity.OUTPUT, 1, false);
            machine.inventory().setStackInSlot(QubitMachineBlockEntity.INPUT, measured);
            tick(machine, 1);
            helper.assertTrue(!machine.inventory().getStackInSlot(QubitMachineBlockEntity.OUTPUT).isEmpty(), "repeat measurement never ran");
            CompoundTag expected = number(JadeReading.MEASUREMENTS, 1);
            expected.putLong(JadeReading.PREPARED.name(), 1);
            check(helper, pos, expected);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theAnalyzerFollowsItsScreensHitsAndClear(GameTestHelper helper) {
        helper.setBlock(BESIDE, QMBlocks.QUANTUM_ANALYZER.get());
        check(helper, BESIDE, new CompoundTag());
        helper.setBlock(CENTER, QMBlocks.DETECTION_SCREEN.get());
        DetectionScreenBlockEntity screen = helper.getBlockEntity(CENTER);
        screen.receive(helper.getLevel(), ResearchStationGameTests.redLaser(), 37);
        check(helper, CENTER, number(JadeReading.HITS, 37));
        check(helper, BESIDE, number(JadeReading.HITS, 37));
        screen.clear(helper.getLevel());
        check(helper, BESIDE, number(JadeReading.HITS, 0));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void lightAndSpinReadTheirOwnRunCounts(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.PHOTOELECTRIC_CELL.get());
        PhotoelectricCellBlockEntity cell = helper.getBlockEntity(CENTER);
        cell.receive(helper.getLevel(), new LightSetup(LightFilter.ULTRAVIOLET, 100), 200);
        CompoundTag light = number(JadeReading.PHOTONS, 200);
        light.putLong(JadeReading.ELECTRONS.name(), cell.electrons());
        check(helper, CENTER, light);

        helper.setBlock(BESIDE, QMBlocks.SPIN_DETECTOR.get());
        SpinDetectorBlockEntity detector = helper.getBlockEntity(BESIDE);
        detector.receive(helper.getLevel(), new SpinSetup(List.of()), 123);
        check(helper, BESIDE, number(JadeReading.ATOMS, 123));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void eachPortShowsItsOwnHitsAndTheSharedEmissionCount(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = InterferometerGameTests.square(helper);
        InterferometerGameTests.send(laser, 30);
        check(helper, InterferometerGameTests.SOURCE, number(JadeReading.SENT, 30));
        for (BlockPos pos : List.of(InterferometerGameTests.EAST, InterferometerGameTests.SOUTH)) {
            SinglePhotonDetectorBlockEntity port = helper.getBlockEntity(pos);
            CompoundTag expected = number(JadeReading.SENT, 30);
            expected.putLong(JadeReading.HITS.name(), port.hits());
            check(helper, pos, expected);
        }
        helper.succeed();
    }

    private static ItemStack prepared() {
        ItemStack stack = QMItems.QUBIT_CELL.toStack();
        stack.set(QMDataComponents.QUBIT_STATE, QubitState.prepared(new BlochVector(1, 0, 0)));
        return stack;
    }

    private static void tick(MachineBlockEntity machine, int ticks) {
        for (int i = 0; i < ticks; i++) {
            MachineBlockEntity.serverTick(machine.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
        }
    }

    private static CompoundTag number(JadeReading reading, long value) {
        CompoundTag expected = new CompoundTag();
        expected.putLong(reading.name(), value);
        return expected;
    }

    private static void check(GameTestHelper helper, BlockPos pos, CompoundTag expected) {
        helper.assertValueEqual(JadeReading.read(helper.getLevel(), helper.absolutePos(pos)), expected, "Jade readings at " + pos);
    }
}
