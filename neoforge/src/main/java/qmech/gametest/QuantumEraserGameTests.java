package qmech.gametest;

import static qmech.gametest.InterferometerGameTests.PLATE;
import static qmech.gametest.InterferometerGameTests.SOURCE;
import static qmech.gametest.InterferometerGameTests.detector;
import static qmech.gametest.InterferometerGameTests.laser;
import static qmech.gametest.InterferometerGameTests.place;
import static qmech.gametest.InterferometerGameTests.seed;
import static qmech.gametest.InterferometerGameTests.send;
import static qmech.gametest.MachZehnderGameTests.DARK;
import static qmech.gametest.MachZehnderGameTests.assertFailed;
import static qmech.gametest.MachZehnderGameTests.assertMenuCarries;
import static qmech.gametest.MachZehnderGameTests.assertParses;
import static qmech.gametest.MachZehnderGameTests.definition;
import static qmech.gametest.MachZehnderGameTests.press;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import qmech.QuantumMechanics;
import qmech.common.QMLang;
import qmech.common.beamline.BeamStatus;
import qmech.common.beamline.LaserEmitterBlockEntity;
import qmech.common.beamline.PhaseShifterBlockEntity;
import qmech.common.beamline.PolarizerBlockEntity;
import qmech.common.beamline.PolarizerMenu;
import qmech.common.beamline.SinglePhotonDetectorBlockEntity;
import qmech.common.beamline.SinglePhotonDetectorMenu;
import qmech.common.beamline.WavePlateBlockEntity;
import qmech.common.beamline.WavePlateMenu;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMResearch;
import qmech.common.research.ExperimentCriterion;
import qmech.common.research.ExperimentResult;
import qmech.common.research.InterferometerResult;
import qmech.common.research.Research;
import qmech.common.research.ResearchData;
import qmech.common.research.ResearchDataItem;
import qmech.common.research.ResearchDefinition;
import qmech.datagen.QMResearchProvider;

/**
 * The quantum eraser is the Laboratory Manual's square: a Half-Wave Plate marks one arm, and Polarizers in front of both
 * detectors erase the mark.
 */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class QuantumEraserGameTests {

    private static final ResourceLocation MACH_ZEHNDER = QMResearch.MACH_ZEHNDER.location();
    private static final ResourceLocation QUANTUM_ERASER = QMResearch.QUANTUM_ERASER.location();
    static final BlockPos MARKER = new BlockPos(3, 1, 1);
    static final BlockPos EAST_GAP = new BlockPos(5, 1, 4);
    static final BlockPos SOUTH_GAP = new BlockPos(4, 1, 5);
    static final BlockPos EAST = new BlockPos(6, 1, 4);
    static final BlockPos SOUTH = new BlockPos(4, 1, 6);
    /** The manual's marked square at 0°, recorded at a port, then the same with the eraser, recorded at its dark port. */
    private static final InterferometerResult MARKED = new InterferometerResult(650, 2, 2, 500, 251, 0, 1, false);
    private static final InterferometerResult ERASED = new InterferometerResult(650, 2, 2, 1_000, 0, 500, 1, true);

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void aPolarizerFollowsMalusAndReadsMirroredFromBehind(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = laser(helper, SOURCE, Direction.EAST);
        PolarizerBlockEntity first = polarizer(helper, new BlockPos(1, 1, 1), Direction.WEST, 60);
        SinglePhotonDetectorBlockEntity detector = detector(helper, new BlockPos(4, 1, 1), Direction.WEST);
        // The vertical laser light keeps cos² 60° = 1/4.
        send(laser, 1);
        seed(helper, laser);
        send(laser, 4_000);
        helper.assertTrue(Math.abs(detector.hits() / 4_000.0 - 0.25) < 0.03, "Malus at 60°: " + detector.hits());
        helper.assertValueEqual(detector.hits() + detector.absorbed(), 4_000L, "each photon counted or absorbed");

        // A second polarizer at 45° seen from the front passes the first one's light at 45°: no new loss at 0° apart, all of it at 90°.
        first.stepAxis(-1);
        polarizer(helper, new BlockPos(2, 1, 1), Direction.WEST, 45);
        send(laser, 1);
        seed(helper, laser);
        send(laser, 2_000);
        helper.assertTrue(Math.abs(detector.hits() / 2_000.0 - 0.5) < 0.04, "aligned pair: " + detector.hits());
        // Turned around, the second polarizer's 45° is mirrored to 135°, crossed with the first.
        polarizer(helper, new BlockPos(2, 1, 1), Direction.EAST, 45);
        send(laser, 400);
        helper.assertValueEqual(detector.hits(), 0L, "crossed pair");
        helper.assertValueEqual(detector.absorbed(), 400L, "crossed pair absorbs everything");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void wavePlatesTurnAndCirclePolarization(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = laser(helper, SOURCE, Direction.EAST);
        WavePlateBlockEntity plate = wavePlate(helper, new BlockPos(1, 1, 1), Direction.WEST, 45, true);
        PolarizerBlockEntity analyzer = polarizer(helper, new BlockPos(2, 1, 1), Direction.WEST, 90);
        SinglePhotonDetectorBlockEntity detector = detector(helper, new BlockPos(3, 1, 1), Direction.WEST);
        // A half-wave plate at 45° turns vertical into horizontal: all of it passes a horizontal polarizer.
        send(laser, 300);
        helper.assertValueEqual(detector.hits(), 300L, "half wave at 45° into a horizontal polarizer");
        analyzer.stepAxis(-6);
        send(laser, 300);
        helper.assertValueEqual(detector.hits(), 0L, "half wave at 45° into a vertical polarizer");

        // A quarter-wave plate at 45° makes circular light, which every polarizer halves.
        plate.toggleRetardance();
        for (int axis = 0; axis < 12; axis += 4) {
            send(laser, 1);
            seed(helper, laser);
            send(laser, 2_000);
            helper.assertTrue(Math.abs(detector.hits() / 2_000.0 - 0.5) < 0.04, "circular light at " + analyzer.axis() + "°: " + detector.hits());
            analyzer.stepAxis(4);
        }
        // A quarter-wave plate along the light's own polarization leaves it vertical.
        plate.stepAxis(-3);
        analyzer.stepAxis(-12);
        send(laser, 300);
        helper.assertValueEqual(detector.hits(), 300L, "quarter wave at 0° into a vertical polarizer");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void settingsSaveAndEveryChangeStartsANewRun(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = laser(helper, SOURCE, Direction.EAST);
        WavePlateBlockEntity plate = wavePlate(helper, new BlockPos(1, 1, 1), Direction.WEST, 30, true);
        PolarizerBlockEntity polarizer = polarizer(helper, new BlockPos(2, 1, 1), Direction.WEST, 15);
        SinglePhotonDetectorBlockEntity detector = detector(helper, new BlockPos(3, 1, 1), Direction.WEST);
        send(laser, 5);

        CompoundTag saved = plate.saveWithoutMetadata(helper.getLevel().registryAccess());
        plate.toggleRetardance();
        plate.stepAxis(4);
        plate.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertValueEqual(plate.axis(), 30, "the plate's saved axis");
        helper.assertTrue(plate.halfWave(), "the plate's saved retardance");
        saved.putInt("axis", 47);
        polarizer.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertValueEqual(polarizer.axis(), 45, "an off-scale axis snaps to the scale");
        polarizer.stepAxis(-2);
        send(laser, 2);
        helper.assertValueEqual(detector.emitted(), 7L, "the same settings again didn't continue the run");

        send(laser, 5);
        plate.toggleRetardance();
        send(laser, 1);
        helper.assertValueEqual(detector.emitted(), 1L, "a new retardance kept the run");
        send(laser, 5);
        polarizer.stepAxis(1);
        send(laser, 1);
        helper.assertValueEqual(detector.emitted(), 1L, "a new axis kept the run");
        send(laser, 5);
        // Turning the block around mirrors 30° to 150°, which is a new setup too. Its block entity keeps the dial.
        place(helper, new BlockPos(2, 1, 1), QMBlocks.POLARIZER.get(), Direction.EAST);
        helper.assertValueEqual(helper.<PolarizerBlockEntity>getBlockEntity(new BlockPos(2, 1, 1)).axis(), 30, "the dial after turning the block");
        send(laser, 1);
        helper.assertValueEqual(detector.emitted(), 1L, "a turned polarizer kept the run");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void theMenusStepClampAndToggle(GameTestHelper helper) {
        PolarizerBlockEntity polarizer = polarizer(helper, new BlockPos(1, 1, 1), Direction.WEST, 0);
        WavePlateBlockEntity plate = wavePlate(helper, new BlockPos(2, 1, 1), Direction.WEST, 165, false);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
            player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5);
            player.containerMenu = new PolarizerMenu(3, polarizer);
            press(player, 3, PolarizerMenu.BUTTON_DOWN);
            helper.assertValueEqual(polarizer.axis(), 0, "the polarizer below 0°");
            press(player, 3, PolarizerMenu.BUTTON_UP);
            press(player, 3, PolarizerMenu.BUTTON_UP);
            helper.assertValueEqual(polarizer.axis(), 30, "the polarizer after two steps");
            PolarizerMenu client = new PolarizerMenu(4, player.getInventory(), null);
            client.setData(0, polarizer.menuData().get(0));
            helper.assertValueEqual(client.axis(), 30, "the polarizer's axis across the wire");

            WavePlateMenu dial = new WavePlateMenu(5, plate);
            player.containerMenu = dial;
            press(player, 5, WavePlateMenu.BUTTON_UP);
            helper.assertValueEqual(plate.axis(), 165, "the plate above 165°");
            press(player, 5, WavePlateMenu.BUTTON_RETARDANCE);
            helper.assertTrue(plate.halfWave(), "the toggle didn't make a half-wave plate");
            press(player, 5, WavePlateMenu.BUTTON_DOWN);
            WavePlateMenu plateClient = new WavePlateMenu(6, player.getInventory(), null);
            for (int i = 0; i < 2; i++) {
                plateClient.setData(i, plate.menuData().get(i));
            }
            helper.assertValueEqual(plateClient.axis(), 150, "the plate's axis across the wire");
            helper.assertTrue(plateClient.halfWave(), "the plate's retardance across the wire");
        } finally {
            player.containerMenu = player.inventoryMenu;
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void polarizationPartsMustLieAlongTheBeam(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = laser(helper, SOURCE, Direction.EAST);
        polarizer(helper, new BlockPos(1, 1, 1), Direction.NORTH, 0);
        detector(helper, new BlockPos(3, 1, 1), Direction.WEST);
        send(laser, 1);
        helper.assertValueEqual(laser.status(), BeamStatus.MISALIGNED, "a crosswise polarizer");
        wavePlate(helper, new BlockPos(1, 1, 1), Direction.SOUTH, 0, true);
        send(laser, 1);
        helper.assertValueEqual(laser.status(), BeamStatus.MISALIGNED, "a crosswise wave plate");
        wavePlate(helper, new BlockPos(1, 1, 1), Direction.EAST, 0, true);
        send(laser, 1);
        helper.assertValueEqual(laser.status(), BeamStatus.PHOTONS, "a wave plate along the beam, back first");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void markingOneArmLightsBothPortsWhateverThePhase(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = markedSquare(helper);
        SinglePhotonDetectorBlockEntity east = helper.getBlockEntity(EAST);
        SinglePhotonDetectorBlockEntity south = helper.getBlockEntity(SOUTH);
        PhaseShifterBlockEntity phase = helper.getBlockEntity(PLATE);
        ExperimentCriterion marked = definition(helper, QUANTUM_ERASER).criteria().get(0);
        for (int step = 0; step < 3; step++) {
            send(laser, 1);
            seed(helper, laser);
            send(laser, 2_000);
            InterferometerResult result = InterferometerResult.of(south);
            helper.assertTrue(result.distinguishability() > 0.999_999, "marked arms at " + phase.phase() + "°: D = " + result.distinguishability());
            helper.assertFalse(result.eraser(), "an eraser without polarizers");
            helper.assertValueEqual(result.absorbed(), 0L, "absorbed photons without polarizers");
            helper.assertTrue(Math.abs(result.share() - 0.5) < 5 * result.standardError(), "south share at " + phase.phase() + "°: " + result.share());
            helper.assertTrue(marked.test(result), "south doesn't pass the marked result at " + phase.phase() + "°: " + marked.checks(result));
            helper.assertTrue(marked.test(InterferometerResult.of(east)), "east doesn't pass the marked result at " + phase.phase() + "°");
            phase.stepPhase(6);
        }

        // The plate at 0° leaves the vertical light alone: no mark, the dark port is back, and nothing passes as marked.
        helper.<WavePlateBlockEntity>getBlockEntity(MARKER).stepAxis(-3);
        phase.stepPhase(-18);
        send(laser, 500);
        InterferometerResult unmarked = InterferometerResult.of(south);
        helper.assertTrue(unmarked.distinguishability() < 1e-6, "an unmarked square: D = " + unmarked.distinguishability());
        helper.assertValueEqual(unmarked.hits(), 0L, "the dark port of the unmarked square");
        assertFailed(helper, marked.checks(unmarked), QMLang.CHECK_WHICH_PATH_MARKING, QMLang.CHECK_SHARE);
        // At 30° the plate turns the light by 60°: partly marked (D = sin 60°) and not enough.
        helper.<WavePlateBlockEntity>getBlockEntity(MARKER).stepAxis(2);
        send(laser, 1);
        helper.assertTrue(Math.abs(InterferometerResult.of(south).distinguishability() - Math.sqrt(0.75)) < 1e-9, "D at 30°");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void theEraserRestoresADarkPortAmongTheDetectedPhotons(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = markedSquare(helper);
        // Seen along each beam, the south output went through one more reflection, so its polarizer reads the mirrored angle.
        PolarizerBlockEntity eastFilter = polarizer(helper, EAST_GAP, Direction.WEST, 45);
        PolarizerBlockEntity southFilter = polarizer(helper, SOUTH_GAP, Direction.NORTH, 135);
        SinglePhotonDetectorBlockEntity east = helper.getBlockEntity(EAST);
        SinglePhotonDetectorBlockEntity south = helper.getBlockEntity(SOUTH);
        ExperimentCriterion erased = definition(helper, QUANTUM_ERASER).criteria().get(1);
        send(laser, 1);
        seed(helper, laser);
        // About 600 of 1,200 photons pass the polarizers, 6σ above the 500 the result needs.
        send(laser, 1_200);
        helper.assertTrue(InterferometerResult.of(south).eraser(), "the manual's polarizers aren't an eraser");
        helper.assertValueEqual(south.hits(), 0L, "the south port behind the eraser");
        helper.assertValueEqual(east.hits() + east.absorbed(), east.emitted(), "photons detected at east or absorbed");
        helper.assertTrue(Math.abs(east.absorbed() / (double) east.emitted() - 0.5) < 0.05, "half absorbed: " + east.absorbed());
        InterferometerResult result = InterferometerResult.of(south);
        helper.assertTrue(erased.test(result), "the eraser's dark port doesn't pass: " + erased.checks(result));
        assertFailed(helper, erased.checks(InterferometerResult.of(east)), QMLang.CHECK_DETECTED_SHARE);
        helper.assertTrue(definition(helper, QUANTUM_ERASER).criteria().get(0).checks(result).stream().anyMatch(check -> !check.passed()),
                "the eraser run passes as marked");

        // Both polarizers at the other diagonal pick the opposite fringe: now east is dark.
        eastFilter.stepAxis(6);
        southFilter.stepAxis(-6);
        send(laser, 400);
        helper.assertTrue(InterferometerResult.of(east).eraser(), "the other diagonal isn't an eraser");
        helper.assertValueEqual(east.hits(), 0L, "the east port behind the other diagonal");

        // The same dial on both is not the same polarization. At 45° each passes all of its own port's light: no eraser and no fringes.
        eastFilter.stepAxis(-6);
        send(laser, 1);
        seed(helper, laser);
        send(laser, 2_000);
        helper.assertFalse(InterferometerResult.of(south).eraser(), "polarizers at the same dial count as an eraser");
        helper.assertValueEqual(south.absorbed(), 0L, "photons absorbed by polarizers along each port's own polarization");
        helper.assertTrue(Math.abs(south.hits() - 1_000) < 120, "south behind its own polarization: " + south.hits());
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void oneFilteredPortCannotPassForAnEraser(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = markedSquare(helper);
        // The south output carries light at 135° in the beam's frame, which this polarizer blocks; east has no polarizer.
        polarizer(helper, SOUTH_GAP, Direction.NORTH, 135);
        SinglePhotonDetectorBlockEntity south = helper.getBlockEntity(SOUTH);
        ExperimentCriterion erased = definition(helper, QUANTUM_ERASER).criteria().get(1);
        send(laser, 1_600);
        InterferometerResult fake = InterferometerResult.of(south);
        helper.assertValueEqual(fake.hits(), 0L, "the filtered port");
        helper.assertTrue(fake.detected() >= QMResearchProvider.MIN_INTERFERENCE_PHOTONS, "detected photons: " + fake.detected());
        assertFailed(helper, erased.checks(fake), QMLang.CHECK_ERASER);

        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void aWavePlateAfterTheLastSplitterMeansNoEraser(GameTestHelper helper) {
        // The square one block further north leaves three blocks for the south output: wave plate, polarizer, detector.
        BlockPos north = new BlockPos(0, 0, -1);
        LaserEmitterBlockEntity laser = markedSquare(helper, north);
        polarizer(helper, EAST_GAP.offset(north), Direction.WEST, 45);
        wavePlate(helper, SOUTH_GAP.offset(north), Direction.NORTH, 0, false);
        polarizer(helper, SOUTH.offset(north), Direction.NORTH, 135);
        detector(helper, SOUTH, Direction.NORTH);
        send(laser, 1);
        helper.assertValueEqual(laser.status(), BeamStatus.PHOTONS, "the longer south output");
        helper.assertFalse(InterferometerResult.of(helper.getBlockEntity(SOUTH)).eraser(), "an eraser behind a wave plate");
        helper.setBlock(SOUTH_GAP.offset(north), Blocks.GLASS);
        send(laser, 1);
        helper.assertTrue(InterferometerResult.of(helper.getBlockEntity(SOUTH)).eraser(), "glass in place of the wave plate");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void theDetectorMenuCarriesMarkingAndEraser(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = markedSquare(helper);
        polarizer(helper, EAST_GAP, Direction.WEST, 45);
        polarizer(helper, SOUTH_GAP, Direction.NORTH, 135);
        send(laser, 20);
        SinglePhotonDetectorMenu client = new SinglePhotonDetectorMenu(1, null, null);
        for (BlockPos pos : List.of(SOUTH, EAST)) {
            assertMenuCarries(helper, client, helper.getBlockEntity(pos));
        }
        helper.assertTrue(client.result().eraser(), "the eraser across the wire");
        // A partial mark, whose D is no round number, crosses the wire exactly.
        helper.<WavePlateBlockEntity>getBlockEntity(MARKER).stepAxis(-1);
        send(laser, 3);
        assertMenuCarries(helper, client, helper.getBlockEntity(SOUTH));
        helper.assertTrue(client.result().distinguishability() > 0.5 && client.result().distinguishability() < 1, "a partial mark");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void aSavedRunKeepsItsMarkingAndRejectsABrokenOne(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = markedSquare(helper);
        polarizer(helper, EAST_GAP, Direction.WEST, 45);
        polarizer(helper, SOUTH_GAP, Direction.NORTH, 135);
        send(laser, 10);
        SinglePhotonDetectorBlockEntity south = helper.getBlockEntity(SOUTH);
        CompoundTag saved = laser.saveWithoutMetadata(helper.getLevel().registryAccess());
        laser.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertValueEqual(south.emitted(), 10L, "photons after loading");
        helper.assertTrue(south.eraser() && south.distinguishability() > 0.999_999, "marking after loading");
        saved.getCompound("photonRun").putDouble("distinguishability", 1.5);
        laser.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertValueEqual(south.outputs(), 0, "a run with an impossible distinguishability");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void quantumEraserWantsTheMarkAndItsErasure(GameTestHelper helper) {
        ResearchDefinition definition = definition(helper, QUANTUM_ERASER);
        helper.assertValueEqual(definition.prerequisites(), List.of(MACH_ZEHNDER), "Quantum Eraser's prerequisites");
        helper.assertValueEqual(definition.criteria().size(), 2, "results Quantum Eraser needs");
        ExperimentCriterion marked = definition.criteria().get(0);
        ExperimentCriterion erased = definition.criteria().get(1);
        helper.assertTrue(marked.test(MARKED), "a marked run doesn't pass");
        helper.assertTrue(erased.test(ERASED), "an erased run doesn't pass");
        helper.assertFalse(marked.test(ERASED), "the erased run passes as marked");
        helper.assertFalse(erased.test(MARKED), "the marked run passes as erased");
        helper.assertFalse(marked.test(DARK) || erased.test(DARK), "Mach–Zehnder's dark port counts for Quantum Eraser");

        assertFailed(helper, marked.checks(result(2, 500, 251, 0, 0.98, false)), QMLang.CHECK_WHICH_PATH_MARKING);
        assertFailed(helper, marked.checks(result(2, 500, 251, 0, 1, true)), QMLang.CHECK_ERASER);
        assertFailed(helper, marked.checks(result(3, 500, 251, 0, 1, false)), QMLang.CHECK_OUTPUTS);
        assertFailed(helper, marked.checks(result(2, 499, 250, 0, 1, false)), QMLang.CHECK_PHOTONS);
        assertFailed(helper, marked.checks(result(2, 500, 199, 0, 1, false)), QMLang.CHECK_SHARE);
        assertFailed(helper, marked.checks(result(2, 500, 301, 0, 1, false)), QMLang.CHECK_SHARE);
        assertFailed(helper, marked.checks(result(2, 500, 250, 1, 1, false)), QMLang.CHECK_ABSORBED);
        assertFailed(helper, erased.checks(result(2, 1_000, 0, 500, 0.98, true)), QMLang.CHECK_WHICH_PATH_MARKING);
        assertFailed(helper, erased.checks(result(2, 1_000, 0, 500, 1, false)), QMLang.CHECK_ERASER);
        assertFailed(helper, erased.checks(result(3, 1_000, 0, 500, 1, true)), QMLang.CHECK_OUTPUTS);
        assertFailed(helper, erased.checks(result(2, 999, 0, 500, 1, true)), QMLang.CHECK_DETECTED);
        assertFailed(helper, erased.checks(result(2, 1_000, 26, 500, 1, true)), QMLang.CHECK_DETECTED_SHARE);
        helper.assertTrue(erased.test(result(2, 1_000, 25, 500, 1, true)), "5% of 500 detected photons doesn't pass");
        // Without photons there is no share of detected photons.
        assertFailed(helper, erased.checks(result(2, 600, 0, 600, 1, true)), QMLang.CHECK_DETECTED, QMLang.CHECK_DETECTED_SHARE);

        helper.assertValueEqual(marked.describe().getString(),
                "Interferometer: 2 outputs, which-path marking ≥ 99%, no eraser, port share 40 to 60%, nothing absorbed, at least 500 photons",
                "the station's line for the marked result");
        helper.assertValueEqual(erased.describe().getString(),
                "Interferometer: 2 outputs, which-path marking ≥ 99%, eraser, share of detected photons ≤ 5%, at least 500 detected photons",
                "the station's line for the erased result");
        helper.assertValueEqual(marked.checks(result(2, 500, 251, 0, 0.98999, false)).get(1).value().getString(), "98.999%",
                "a marking just under the limit");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void detectedSharesAndMarkingsParseOnlyWhenTheyCanBeSettled(GameTestHelper helper) {
        assertParses(helper, "{\"type\": \"qmech:interferometer\", \"detected_share\": {\"max\": 0.05}}", false);
        assertParses(helper, "{\"type\": \"qmech:interferometer\", \"min_detected\": 99, \"detected_share\": {\"max\": 0.05}}", false);
        assertParses(helper, "{\"type\": \"qmech:interferometer\", \"min_detected\": 100, \"detected_share\": {\"max\": 0.05}}", true);
        assertParses(helper, "{\"type\": \"qmech:interferometer\", \"min_detected\": 100, \"detected_share\": {\"min\": 1.5}}", false);
        assertParses(helper, "{\"type\": \"qmech:interferometer\", \"distinguishability\": {\"min\": 0.99}, \"eraser\": true}", true);
        assertParses(helper, "{\"type\": \"qmech:interferometer\", \"distinguishability\": {\"max\": 2}}", false);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void markedDataKeepsItsResultAndOldDataReadsAsUnmarked(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        InterferometerResult result = new InterferometerResult(650, 2, 2, 1_000, 3, 500, 0.8660254037844387, true);
        ItemStack data = ResearchDataItem.create(new ResearchData(result, UUID.randomUUID(), "test"));
        ItemStack loaded = ItemStack.parseOptional(server.registryAccess(), (CompoundTag) data.save(server.registryAccess()));
        helper.assertValueEqual(loaded.get(QMDataComponents.RESEARCH_DATA), data.get(QMDataComponents.RESEARCH_DATA), "after saving and loading");
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess(), ConnectionType.NEOFORGE);
        ItemStack.STREAM_CODEC.encode(buf, data);
        helper.assertValueEqual(ItemStack.STREAM_CODEC.decode(buf).get(QMDataComponents.RESEARCH_DATA), data.get(QMDataComponents.RESEARCH_DATA),
                "after the network");

        String old = "{\"type\": \"qmech:interferometer\", \"wavelength_nm\": 650, \"splitters\": 2, \"outputs\": 2, \"emitted\": 600, \"hits\": 0, "
                + "\"absorbed\": 0}";
        ExperimentResult parsed = ExperimentResult.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(old)).getOrThrow();
        helper.assertValueEqual(parsed, DARK, "a result recorded before polarization optics");

        List<Component> lines = new ArrayList<>();
        result.describe(lines);
        helper.assertValueEqual(lines.get(1).getString(), "Which-path: 87% · eraser: on", "the marking line");
        helper.assertValueEqual(lines.get(6).getString(), "Share of detected photons: 0.60%", "the detected share line");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void bothResultsCompleteQuantumEraserAfterMachZehnder(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UUID player = UUID.randomUUID();
        Research.grant(server, player, QMResearch.MATTER_WAVES.location());
        helper.assertValueEqual(Research.submit(server, player, MARKED), List.of(), "credits before Mach–Zehnder");
        Research.grant(server, player, MACH_ZEHNDER);
        helper.assertValueEqual(Research.submit(server, player, MARKED), List.of(new Research.Credit(QUANTUM_ERASER, 0, false)), "credits for the mark");
        helper.assertFalse(Research.isComplete(helper.getLevel(), player, QUANTUM_ERASER), "complete after the mark alone");
        helper.assertValueEqual(Research.submit(server, player, ERASED), List.of(new Research.Credit(QUANTUM_ERASER, 1, true)), "credits for the eraser");
        helper.assertTrue(Research.isComplete(helper.getLevel(), player, QUANTUM_ERASER), "Quantum Eraser isn't complete");
        helper.succeed();
    }

    /** The manual's square with each detector one block further out, the east arm marked and the eraser's gaps empty. */
    static LaserEmitterBlockEntity markedSquare(GameTestHelper helper) {
        return markedSquare(helper, BlockPos.ZERO);
    }

    private static LaserEmitterBlockEntity markedSquare(GameTestHelper helper, BlockPos offset) {
        LaserEmitterBlockEntity laser = laser(helper, SOURCE.offset(offset), Direction.EAST);
        helper.setBlock(new BlockPos(1, 1, 1).offset(offset), QMBlocks.BEAM_SPLITTER.get());
        place(helper, PLATE.offset(offset), QMBlocks.PHASE_SHIFTER.get(), Direction.WEST);
        wavePlate(helper, MARKER.offset(offset), Direction.WEST, 45, true);
        helper.setBlock(new BlockPos(4, 1, 1).offset(offset), QMBlocks.MIRROR.get());
        helper.setBlock(new BlockPos(1, 1, 4).offset(offset), QMBlocks.MIRROR.get());
        helper.setBlock(new BlockPos(4, 1, 4).offset(offset), QMBlocks.BEAM_SPLITTER.get());
        detector(helper, SOUTH.offset(offset), Direction.NORTH);
        detector(helper, EAST.offset(offset), Direction.WEST);
        return laser;
    }

    /** A new Polarizer: a block turned in place would keep its old block entity and dial. */
    static PolarizerBlockEntity polarizer(GameTestHelper helper, BlockPos pos, Direction facing, int axis) {
        helper.setBlock(pos, Blocks.AIR);
        place(helper, pos, QMBlocks.POLARIZER.get(), facing);
        PolarizerBlockEntity polarizer = helper.getBlockEntity(pos);
        polarizer.stepAxis(axis / 15);
        return polarizer;
    }

    static WavePlateBlockEntity wavePlate(GameTestHelper helper, BlockPos pos, Direction facing, int axis, boolean halfWave) {
        helper.setBlock(pos, Blocks.AIR);
        place(helper, pos, QMBlocks.WAVE_PLATE.get(), facing);
        WavePlateBlockEntity plate = helper.getBlockEntity(pos);
        plate.stepAxis(axis / 15);
        if (halfWave) {
            plate.toggleRetardance();
        }
        return plate;
    }

    private static InterferometerResult result(int outputs, long emitted, long hits, long absorbed, double distinguishability, boolean eraser) {
        return new InterferometerResult(650, 2, outputs, emitted, hits, absorbed, distinguishability, eraser);
    }
}
