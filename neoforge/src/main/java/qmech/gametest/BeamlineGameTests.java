package qmech.gametest;

import java.util.Arrays;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.beamline.AnalyzerSnapshot;
import qmech.common.beamline.BeamParticle;
import qmech.common.beamline.BeamSetup;
import qmech.common.beamline.BeamSourceBlockEntity;
import qmech.common.beamline.BeamSourceMenu;
import qmech.common.beamline.BeamStatus;
import qmech.common.beamline.BeamTrace;
import qmech.common.beamline.Beamline;
import qmech.common.beamline.BeamlineComponentBlock;
import qmech.common.beamline.DetectionScreenBlockEntity;
import qmech.common.beamline.ElectronGunBlockEntity;
import qmech.common.beamline.LaserEmitterBlockEntity;
import qmech.common.beamline.QuantumAnalyzerBlock;
import qmech.common.beamline.QuantumAnalyzerMenu;
import qmech.common.beamline.SlitPlateBlockEntity;
import qmech.common.beamline.SlitPlateMenu;
import qmech.common.beamline.WhichPathDetectorBlockEntity;
import qmech.common.beamline.WhichPathDetectorMenu;
import qmech.common.machine.MachineBlock;
import qmech.common.network.MenuActionPayload;
import qmech.common.network.MenuButtonPayload;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMSoundEvents;
import qmech.physics.optics.Complementarity;
import qmech.physics.optics.DeBroglie;
import qmech.physics.optics.ScreenGeometry;
import qmech.physics.optics.SlitAperture;
import qmech.physics.optics.SlitExperiment;
import qmech.physics.optics.VisibilityEstimate;

/**
 * The standard beamline runs south along x = 1, y = 1: source at z = 0, Slit Plate at z = 2, Which-Path Detector (where
 * a test needs one) at z = 4, and the Detection Screen at z = 10, eight blocks behind the slits.
 */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class BeamlineGameTests {

    private static final BlockPos SOURCE = new BlockPos(1, 1, 0);
    private static final BlockPos SLITS = new BlockPos(1, 1, 2);
    private static final BlockPos DETECTOR = new BlockPos(1, 1, 4);
    private static final BlockPos SCREEN = new BlockPos(1, 1, 10);
    private static final BlockPos BESIDE_SCREEN = new BlockPos(0, 1, 10);
    private static final int SLIT_TO_SCREEN = 8;
    private static final long SEED = 20261222L;
    /** FE for exactly this many laser shots. */
    private static final int TEN_SHOTS = 10 * 20;

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aBeamReachesThirtyTwoBlocks(GameTestHelper helper) {
        // Two beamlines side by side: one screen at the end of the reach, one just beyond it.
        BlockPos nearSource = new BlockPos(0, 1, 0);
        place(helper, new BlockPos(0, 1, 2), QMBlocks.SLIT_PLATE.get(), Direction.SOUTH);
        place(helper, new BlockPos(0, 1, Beamline.MAX_LENGTH), QMBlocks.DETECTION_SCREEN.get(), Direction.NORTH);
        BlockPos farSource = new BlockPos(2, 1, 0);
        place(helper, new BlockPos(2, 1, 2), QMBlocks.SLIT_PLATE.get(), Direction.SOUTH);
        place(helper, new BlockPos(2, 1, Beamline.MAX_LENGTH + 1), QMBlocks.DETECTION_SCREEN.get(), Direction.NORTH);

        assertTrace(helper, trace(helper, nearSource), BeamStatus.OK, Beamline.MAX_LENGTH - 2);
        assertTrace(helper, trace(helper, farSource), BeamStatus.NO_SCREEN, Beamline.MAX_LENGTH);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aBeamNeedsOneSlitPlate(GameTestHelper helper) {
        place(helper, SCREEN, QMBlocks.DETECTION_SCREEN.get(), Direction.NORTH);
        assertTrace(helper, trace(helper, SOURCE), BeamStatus.NO_SLIT_PLATE, 10);

        place(helper, SLITS, QMBlocks.SLIT_PLATE.get(), Direction.SOUTH);
        BeamTrace beam = trace(helper, SOURCE);
        assertTrace(helper, beam, BeamStatus.OK, SLIT_TO_SCREEN);
        helper.assertValueEqual(beam.target(), helper.absolutePos(SCREEN), "screen");
        helper.assertValueEqual(beam.aperture(), SlitAperture.doubleSlit(20e-6, 70e-6), "the default slits");

        place(helper, new BlockPos(1, 1, 6), QMBlocks.SLIT_PLATE.get(), Direction.SOUTH);
        assertTrace(helper, trace(helper, SOURCE), BeamStatus.EXTRA_SLIT_PLATE, 6);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void componentsMustFaceAlongTheBeam(GameTestHelper helper) {
        place(helper, SCREEN, QMBlocks.DETECTION_SCREEN.get(), Direction.NORTH);
        place(helper, SLITS, QMBlocks.SLIT_PLATE.get(), Direction.EAST);
        assertTrace(helper, trace(helper, SOURCE), BeamStatus.MISALIGNED, 2);

        // Either way along the beam will do for a plate.
        place(helper, SLITS, QMBlocks.SLIT_PLATE.get(), Direction.NORTH);
        assertTrace(helper, trace(helper, SOURCE), BeamStatus.OK, SLIT_TO_SCREEN);

        place(helper, DETECTOR, QMBlocks.WHICH_PATH_DETECTOR.get(), Direction.WEST);
        assertTrace(helper, trace(helper, SOURCE), BeamStatus.MISALIGNED, 4);
        place(helper, DETECTOR, QMBlocks.WHICH_PATH_DETECTOR.get(), Direction.SOUTH);
        assertTrace(helper, trace(helper, SOURCE), BeamStatus.OK, SLIT_TO_SCREEN);

        place(helper, SCREEN, QMBlocks.DETECTION_SCREEN.get(), Direction.SOUTH);
        assertTrace(helper, trace(helper, SOURCE), BeamStatus.MISALIGNED, 10);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void opaqueBlocksStopTheBeamAndClearGlassDoesNot(GameTestHelper helper) {
        place(helper, SLITS, QMBlocks.SLIT_PLATE.get(), Direction.SOUTH);
        place(helper, SCREEN, QMBlocks.DETECTION_SCREEN.get(), Direction.NORTH);
        BlockPos between = new BlockPos(1, 1, 5);

        helper.setBlock(between, Blocks.STONE);
        assertTrace(helper, trace(helper, SOURCE), BeamStatus.BLOCKED, 5);
        helper.setBlock(between, Blocks.TINTED_GLASS);
        assertTrace(helper, trace(helper, SOURCE), BeamStatus.BLOCKED, 5);
        helper.setBlock(between, Blocks.GLASS);
        assertTrace(helper, trace(helper, SOURCE), BeamStatus.OK, SLIT_TO_SCREEN);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void whichPathDetectorsCountOnlyBehindTheSlits(GameTestHelper helper) {
        place(helper, SLITS, QMBlocks.SLIT_PLATE.get(), Direction.SOUTH);
        place(helper, SCREEN, QMBlocks.DETECTION_SCREEN.get(), Direction.NORTH);

        // In front of the slits there is one path, so nothing to tell apart.
        place(helper, new BlockPos(1, 1, 1), QMBlocks.WHICH_PATH_DETECTOR.get(), Direction.SOUTH);
        helper.assertValueEqual(trace(helper, SOURCE).distinguishability(), 0.0, "distinguishability with a detector before the slits");

        WhichPathDetectorBlockEntity first = place(helper, DETECTOR, QMBlocks.WHICH_PATH_DETECTOR.get(), Direction.SOUTH);
        helper.assertValueEqual(trace(helper, SOURCE).distinguishability(), 1.0, "distinguishability with a full-strength detector");

        // Two half-strength detectors: their markers' overlaps multiply.
        first.stepStrength(-10);
        WhichPathDetectorBlockEntity second = place(helper, new BlockPos(1, 1, 6), QMBlocks.WHICH_PATH_DETECTOR.get(), Direction.SOUTH);
        second.stepStrength(-10);
        helper.assertValueEqual(first.strength(), 50, "first detector strength");
        double expected = Complementarity.combine(0.5, 0.5);
        double actual = trace(helper, SOURCE).distinguishability();
        helper.assertTrue(Math.abs(actual - expected) < 1e-12, "two half-strength detectors give D = " + actual + ", expected " + expected);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aLaserDeliversItsSetupToTheScreen(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = buildBeamline(helper, false);
        DetectionScreenBlockEntity screen = helper.getBlockEntity(SCREEN);
        helper.assertValueEqual(laser.status(), BeamStatus.OFF, "status before any power");
        laser.energy().setEnergy(TEN_SHOTS);

        helper.startSequence()
                .thenExecuteAfter(15, () -> {
                    helper.assertValueEqual(screen.hits(), 10L, "hits from ten shots");
                    helper.assertValueEqual(laser.energy().getEnergyStored(), 0, "energy left");
                    SlitExperiment experiment = new SlitExperiment(650e-9, SlitAperture.doubleSlit(20e-6, 70e-6),
                            new ScreenGeometry(SLIT_TO_SCREEN, DetectionScreenBlockEntity.WIDTH_METRES, DetectionScreenBlockEntity.BINS), 0);
                    BeamSetup expected = new BeamSetup(BeamParticle.PHOTON, DeBroglie.photonEnergyEv(650e-9), experiment);
                    helper.assertValueEqual(screen.setup(), expected, "setup");
                    helper.assertValueEqual(Arrays.stream(screen.histogram()).sum(), 10, "hits in the histogram");
                    helper.assertValueEqual(laser.status(), BeamStatus.OFF, "status once the energy ran out");
                    laser.energy().setEnergy(TEN_SHOTS);
                })
                .thenExecuteAfter(1, () -> helper.assertValueEqual(laser.status(), BeamStatus.OK, "status while emitting"))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void anElectronGunUsesTheDeBroglieWavelength(GameTestHelper helper) {
        helper.setBlock(SOURCE, QMBlocks.ELECTRON_GUN.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
        ElectronGunBlockEntity gun = helper.getBlockEntity(SOURCE);
        place(helper, SLITS, QMBlocks.SLIT_PLATE.get(), Direction.SOUTH);
        DetectionScreenBlockEntity screen = place(helper, SCREEN, QMBlocks.DETECTION_SCREEN.get(), Direction.NORTH);
        gun.setSetting(100);
        gun.energy().setEnergy(gun.energyPerTick() * 3);

        helper.runAfterDelay(5, () -> {
            BeamSetup setup = screen.setup();
            helper.assertTrue(setup != null, "no hits from the electron gun");
            helper.assertValueEqual(setup.particle(), BeamParticle.ELECTRON, "particle");
            helper.assertValueEqual(setup.energyEv(), 100.0, "energy");
            double expected = DeBroglie.electronWavelength(100);
            helper.assertTrue(Math.abs(setup.wavelength() / expected - 1) < 1e-12, "wavelength " + setup.wavelength() + " m, expected " + expected);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aChangedSetupStartsANewRun(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = buildBeamline(helper, false);
        SlitPlateBlockEntity plate = helper.getBlockEntity(SLITS);
        DetectionScreenBlockEntity screen = helper.getBlockEntity(SCREEN);
        helper.onEachTick(() -> laser.energy().setEnergy(BeamSourceBlockEntity.CAPACITY));
        int[] run = new int[1];

        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    run[0] = screen.run();
                    helper.assertTrue(screen.hits() >= 3, "only " + screen.hits() + " hits in 5 ticks");
                    laser.stepSetting(1);
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertValueEqual(screen.run(), run[0] + 1, "run after a wavelength change");
                    helper.assertTrue(screen.hits() <= 3, screen.hits() + " hits in a run 3 ticks old");
                    helper.assertValueEqual(screen.setup().wavelength(), 660e-9, "wavelength of the new run");
                    plate.stepWidth(1);
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertValueEqual(screen.run(), run[0] + 2, "run after a slit change");
                    helper.assertValueEqual(screen.setup().experiment().aperture().width(), 30e-6, "slit width of the new run");
                })
                .thenExecuteAfter(5, () -> helper.assertValueEqual(screen.run(), run[0] + 2, "run with nothing changed"))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aScreenKeepsItsRunThroughSaveAndLoad(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = buildBeamline(helper, false);
        DetectionScreenBlockEntity screen = helper.getBlockEntity(SCREEN);
        laser.energy().setEnergy(TEN_SHOTS);

        helper.runAfterDelay(15, () -> {
            ServerLevel level = helper.getLevel();
            BlockPos pos = helper.absolutePos(SCREEN);
            helper.assertValueEqual(screen.hits(), 10L, "hits before saving");
            CompoundTag saved = screen.saveWithFullMetadata(level.registryAccess());
            BlockEntity loaded = BlockEntity.loadStatic(pos, screen.getBlockState(), saved, level.registryAccess());
            if (!(loaded instanceof DetectionScreenBlockEntity reloaded)) {
                helper.fail("loading the saved data gave " + loaded);
                return;
            }
            helper.assertValueEqual(reloaded.run(), screen.run(), "run");
            helper.assertValueEqual(reloaded.hits(), screen.hits(), "hits");
            helper.assertValueEqual(reloaded.setup(), screen.setup(), "setup");
            helper.assertTrue(Arrays.equals(reloaded.histogram(), screen.histogram()), "histogram differs after loading");
            helper.assertTrue(Arrays.equals(reloaded.image(), screen.image()), "image differs after loading");

            // A loaded copy carries on hit for hit as the run that was never saved.
            DetectionScreenBlockEntity copy = (DetectionScreenBlockEntity) BlockEntity.loadStatic(pos, screen.getBlockState(), saved, level.registryAccess());
            copy.receive(level, copy.setup(), 500);
            screen.receive(level, screen.setup(), 500);
            helper.assertTrue(Arrays.equals(copy.histogram(), screen.histogram()), "the loaded run carried on with other hits than the unsaved one");

            level.setBlockEntity(reloaded);
            laser.energy().setEnergy(TEN_SHOTS);
            int run = screen.run();
            helper.runAfterDelay(15, () -> {
                helper.assertTrue(level.getBlockEntity(pos) == reloaded, "the reloaded block entity was replaced");
                helper.assertValueEqual(reloaded.run(), run, "run after more hits");
                helper.assertValueEqual(reloaded.hits(), 20L, "hits after more shots");
                helper.assertValueEqual(Arrays.stream(reloaded.histogram()).sum(), 20, "hits in the histogram");
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void theScreenClicksOnceForEveryHit(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = buildBeamline(helper, false);
        DetectionScreenBlockEntity screen = helper.getBlockEntity(SCREEN);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 at = Vec3.atCenterOf(helper.absolutePos(SCREEN));
        player.moveTo(at.x, at.y, at.z + 1.5);
        SoundPackets.heard(player);
        laser.energy().setEnergy(TEN_SHOTS);

        helper.runAfterDelay(15, () -> {
            helper.assertValueEqual(screen.hits(), 10L, "hits from the laser");
            helper.assertValueEqual(SoundPackets.count(helper, SoundPackets.heard(player), QMSoundEvents.DETECTOR_CLICK.get(), at), 10L, "clicks at the screen");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void fringesShowWithoutWhichPathInformation(GameTestHelper helper) {
        measureVisibility(helper, null, 2_000, estimate -> helper.assertTrue(estimate.visibility() > 0.9,
                "visibility " + estimate.visibility() + " ± " + estimate.standardError() + " with no detector"));
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void fullWhichPathInformationWashesTheFringesOut(GameTestHelper helper) {
        measureVisibility(helper, 100, 2_000, estimate -> helper.assertTrue(estimate.visibility() < 0.1,
                "visibility " + estimate.visibility() + " ± " + estimate.standardError() + " with a full-strength detector"));
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void partialWhichPathInformationLeavesComplementaryFringes(GameTestHelper helper) {
        // D = 0.8 leaves V = √(1 − 0.64) = 0.6.
        measureVisibility(helper, 80, 5_000, estimate -> {
            double error = estimate.standardError();
            helper.assertTrue(error < 0.05, "standard error " + error + " from 5,000 hits");
            helper.assertTrue(Math.abs(estimate.visibility() - 0.6) < 3 * error,
                    "visibility " + estimate.visibility() + " ± " + error + " with D = 0.8, expected 0.6");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void theQuantumAnalyzerShowsAndClearsTheScreensRun(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = buildBeamline(helper, false);
        DetectionScreenBlockEntity screen = helper.getBlockEntity(SCREEN);
        helper.setBlock(BESIDE_SCREEN, QMBlocks.QUANTUM_ANALYZER.get());
        laser.energy().setEnergy(TEN_SHOTS);

        // Wait until the laser has stopped and the screen has sent its hits: the mock player below can't receive them.
        helper.runAfterDelay(10 + 2 * DetectionScreenBlockEntity.SYNC_INTERVAL, () -> {
            ServerLevel level = helper.getLevel();
            BlockPos analyzer = helper.absolutePos(BESIDE_SCREEN);
            helper.assertTrue(QuantumAnalyzerBlock.findScreen(level, analyzer) == screen, "the analyzer doesn't find the screen beside it");

            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            try {
                player.moveTo(analyzer.getX() + 0.5, analyzer.getY(), analyzer.getZ() - 1.5);
                int containerId = 9;
                QuantumAnalyzerMenu menu = new QuantumAnalyzerMenu(containerId, player.getInventory(), ContainerLevelAccess.create(level, analyzer), screen);
                player.containerMenu = menu;

                AnalyzerSnapshot snapshot = menu.createSnapshot();
                helper.assertValueEqual(snapshot.hits(), 10L, "hits in the snapshot");
                helper.assertValueEqual(snapshot.setup(), screen.setup(), "setup in the snapshot");
                helper.assertTrue(Arrays.equals(snapshot.bins(), screen.histogram()), "the snapshot's bins differ from the screen's");
                VisibilityEstimate estimate = screen.estimateVisibility();
                helper.assertValueEqual(snapshot.visibility(), estimate.visibility(), "visibility in the snapshot");

                int run = screen.run();
                MenuActionPayload.dispatch(new MenuButtonPayload(containerId, QuantumAnalyzerMenu.BUTTON_CLEAR), player);
                helper.assertValueEqual(screen.run(), run + 1, "run after Clear");
                helper.assertValueEqual(screen.hits(), 0L, "hits after Clear");
                helper.assertValueEqual(Arrays.stream(screen.histogram()).sum(), 0, "histogram after Clear");
                helper.assertTrue(Arrays.equals(screen.image(), new byte[DetectionScreenBlockEntity.BINS * DetectionScreenBlockEntity.ROWS]),
                        "the image isn't blank after Clear");
            } finally {
                player.containerMenu = player.inventoryMenu;
                helper.getLevel().getServer().getPlayerList().remove(player);
            }
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void menuButtonsChangeComponentSettings(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = buildBeamline(helper, true);
        SlitPlateBlockEntity plate = helper.getBlockEntity(SLITS);
        WhichPathDetectorBlockEntity detector = helper.getBlockEntity(DETECTOR);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            BlockPos near = helper.absolutePos(new BlockPos(0, 1, 2));
            player.moveTo(near.getX() + 0.5, near.getY(), near.getZ() + 0.5);

            SlitPlateMenu plateMenu = (SlitPlateMenu) plate.createMenu(1, player.getInventory(), player);
            player.containerMenu = plateMenu;
            press(player, 1, SlitPlateMenu.BUTTON_TOGGLE_SLITS);
            helper.assertValueEqual(plate.slitCount(), 1, "slits after one toggle");
            press(player, 1, SlitPlateMenu.BUTTON_TOGGLE_SLITS);
            helper.assertValueEqual(plate.slitCount(), 2, "slits after two toggles");
            press(player, 1, SlitPlateMenu.BUTTON_WIDTH_UP);
            press(player, 1, SlitPlateMenu.BUTTON_SEPARATION_DOWN);
            helper.assertValueEqual(plateMenu.widthNm(), 30_000, "width shown in the menu");
            helper.assertValueEqual(plateMenu.separationNm(), 50_000, "separation shown in the menu");
            // 50 µm wide slits 50 µm apart would overlap: refused.
            press(player, 1, SlitPlateMenu.BUTTON_WIDTH_UP);
            helper.assertValueEqual(plate.widthNm(), 30_000, "width after a step that would make the slits overlap");

            WhichPathDetectorMenu detectorMenu = (WhichPathDetectorMenu) detector.createMenu(2, player.getInventory(), player);
            player.containerMenu = detectorMenu;
            press(player, 2, WhichPathDetectorMenu.BUTTON_STRENGTH_DOWN);
            helper.assertValueEqual(detector.strength(), 95, "detector strength");
            for (int i = 0; i < 25; i++) {
                press(player, 2, WhichPathDetectorMenu.BUTTON_STRENGTH_DOWN);
            }
            helper.assertValueEqual(detector.strength(), 0, "detector strength at the bottom of the scale");
            helper.assertValueEqual(detectorMenu.strength(), 0, "strength shown in the menu");
            press(player, 2, WhichPathDetectorMenu.BUTTON_STRENGTH_UP);
            helper.assertValueEqual(detector.strength(), 5, "detector strength one step up from 0");

            BeamSourceMenu laserMenu = (BeamSourceMenu) laser.createMenu(3, player.getInventory(), player);
            player.containerMenu = laserMenu;
            press(player, 3, BeamSourceMenu.BUTTON_SETTING_UP);
            helper.assertValueEqual(laser.setting(), 660, "laser wavelength");
            helper.assertValueEqual(laserMenu.setting(), 660, "wavelength shown in the menu");
        } finally {
            player.containerMenu = player.inventoryMenu;
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    private static LaserEmitterBlockEntity buildBeamline(GameTestHelper helper, boolean detector) {
        helper.setBlock(SOURCE, QMBlocks.LASER_EMITTER.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
        place(helper, SLITS, QMBlocks.SLIT_PLATE.get(), Direction.SOUTH);
        if (detector) {
            place(helper, DETECTOR, QMBlocks.WHICH_PATH_DETECTOR.get(), Direction.SOUTH);
        }
        place(helper, SCREEN, QMBlocks.DETECTION_SCREEN.get(), Direction.NORTH);
        return helper.getBlockEntity(SOURCE);
    }

    /** Fires a few photons first, so the screen takes its setup from the real beam; a null {@code strength} means no detector. */
    private static void measureVisibility(GameTestHelper helper, @Nullable Integer strength, int hits, Consumer<VisibilityEstimate> check) {
        LaserEmitterBlockEntity laser = buildBeamline(helper, strength != null);
        if (strength != null) {
            WhichPathDetectorBlockEntity detector = helper.getBlockEntity(DETECTOR);
            detector.stepStrength((strength - detector.strength()) / 5);
            helper.assertValueEqual(detector.strength(), (int) strength, "detector strength");
        }
        DetectionScreenBlockEntity screen = helper.getBlockEntity(SCREEN);
        screen.seedNextRun(SEED);
        laser.energy().setEnergy(TEN_SHOTS);

        helper.runAfterDelay(15, () -> {
            helper.assertValueEqual(screen.hits(), 10L, "hits from the laser");
            double expected = strength == null ? 0 : strength / 100.0;
            helper.assertValueEqual(screen.setup().experiment().distinguishability(), expected, "distinguishability of the run");
            screen.receive(helper.getLevel(), screen.setup(), hits - 10);
            check.accept(screen.estimateVisibility());
            helper.succeed();
        });
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> T place(GameTestHelper helper, BlockPos pos, Block block, Direction facing) {
        helper.setBlock(pos, block.defaultBlockState().setValue(BeamlineComponentBlock.FACING, facing));
        return (T) helper.getBlockEntity(pos);
    }

    private static BeamTrace trace(GameTestHelper helper, BlockPos source) {
        return Beamline.trace(helper.getLevel(), helper.absolutePos(source), Direction.SOUTH);
    }

    private static void assertTrace(GameTestHelper helper, BeamTrace trace, BeamStatus status, int distance) {
        helper.assertValueEqual(trace.status(), status, "beam status");
        helper.assertValueEqual(trace.distance(), distance, "distance for " + status);
    }

    private static void press(ServerPlayer player, int containerId, int button) {
        MenuActionPayload.dispatch(new MenuButtonPayload(containerId, button), player);
    }
}
