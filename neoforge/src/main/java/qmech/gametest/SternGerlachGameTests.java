package qmech.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.advancements.critereon.MinMaxBounds;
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
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.QMLang;
import qmech.common.beamline.AtomOvenBlockEntity;
import qmech.common.beamline.AtomOvenMenu;
import qmech.common.beamline.BeamParticle;
import qmech.common.beamline.BeamStatus;
import qmech.common.beamline.BeamTrace;
import qmech.common.beamline.Beamline;
import qmech.common.beamline.BeamlineComponentBlock;
import qmech.common.beamline.MagnetPort;
import qmech.common.beamline.MagnetSetting;
import qmech.common.beamline.SpinDetectorBlockEntity;
import qmech.common.beamline.SpinDetectorMenu;
import qmech.common.beamline.SpinSetup;
import qmech.common.beamline.SternGerlachMagnetBlockEntity;
import qmech.common.beamline.SternGerlachMagnetMenu;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.WideContainerData;
import qmech.common.network.MenuActionPayload;
import qmech.common.network.MenuButtonPayload;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMResearch;
import qmech.common.research.Check;
import qmech.common.research.ExperimentCriterion;
import qmech.common.research.Research;
import qmech.common.research.ResearchData;
import qmech.common.research.ResearchDataItem;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.ResearchStationBlockEntity;
import qmech.common.research.SternGerlachCriterion;
import qmech.common.research.SternGerlachResult;
import qmech.physics.quantum.SternGerlachSequence;
import qmech.physics.quantum.SternGerlachSequence.Outcome;
import qmech.physics.sim.ResumableRandom;

/**
 * The standard line runs south along x = 1, y = 1: the oven at z = 0, magnets at z = 2, 4 and 6 as a test needs them,
 * and the detector at z = 8, facing the oven.
 */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class SternGerlachGameTests {

    private static final BlockPos OVEN = new BlockPos(1, 1, 0);
    private static final BlockPos DETECTOR = new BlockPos(1, 1, 8);
    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    private static final long SEED = 20261222L;
    private static final ResourceLocation MATTER_WAVES = QMResearch.MATTER_WAVES.location();
    private static final ResourceLocation SPIN = QMResearch.SPIN.location();

    private static final MagnetSetting Z_UP = new MagnetSetting(0, MagnetPort.UP);
    private static final MagnetSetting Z_DOWN = new MagnetSetting(0, MagnetPort.DOWN);
    private static final MagnetSetting Z_SPLIT = new MagnetSetting(0, MagnetPort.BOTH);
    private static final MagnetSetting X_UP = new MagnetSetting(90, MagnetPort.UP);
    private static final MagnetSetting X_DOWN = new MagnetSetting(90, MagnetPort.DOWN);
    private static final MagnetSetting X_SPLIT = new MagnetSetting(90, MagnetPort.BOTH);

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void atomsPassMagnetsToTheFirstSpinDetector(GameTestHelper helper) {
        place(helper, DETECTOR, QMBlocks.SPIN_DETECTOR.get(), Direction.NORTH);
        BeamTrace bare = traceAtoms(helper, OVEN);
        assertAtoms(helper, bare, BeamStatus.ATOMS_DETECTED, 8);
        helper.assertValueEqual(bare.target(), helper.absolutePos(DETECTOR), "the detector");
        helper.assertValueEqual(Beamline.magnets(helper.getLevel(), bare), new SpinSetup(List.of()), "magnets on a bare line");

        // Either way along the beam will do for a magnet; the settings come in order from the oven.
        magnet(helper, 2, X_UP, Direction.SOUTH);
        magnet(helper, 4, Z_SPLIT, Direction.NORTH);
        BeamTrace beam = traceAtoms(helper, OVEN);
        assertAtoms(helper, beam, BeamStatus.ATOMS_DETECTED, 8);
        helper.assertValueEqual(Beamline.magnets(helper.getLevel(), beam), new SpinSetup(List.of(X_UP, Z_SPLIT)), "magnets in order");

        helper.setBlock(new BlockPos(1, 1, 6), Blocks.GLASS);
        assertAtoms(helper, traceAtoms(helper, OVEN), BeamStatus.ATOMS_DETECTED, 8);
        helper.setBlock(new BlockPos(1, 1, 6), Blocks.STONE);
        assertAtoms(helper, traceAtoms(helper, OVEN), BeamStatus.BLOCKED, 6);
        helper.setBlock(new BlockPos(1, 1, 6), Blocks.AIR);

        magnet(helper, 4, Z_SPLIT, Direction.EAST);
        assertAtoms(helper, traceAtoms(helper, OVEN), BeamStatus.MISALIGNED, 4);
        magnet(helper, 4, Z_SPLIT, Direction.SOUTH);
        place(helper, DETECTOR, QMBlocks.SPIN_DETECTOR.get(), Direction.SOUTH);
        assertAtoms(helper, traceAtoms(helper, OVEN), BeamStatus.MISALIGNED, 8);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void atomsReachThirtyTwoBlocks(GameTestHelper helper) {
        place(helper, new BlockPos(0, 1, Beamline.MAX_LENGTH), QMBlocks.SPIN_DETECTOR.get(), Direction.NORTH);
        place(helper, new BlockPos(2, 1, Beamline.MAX_LENGTH + 1), QMBlocks.SPIN_DETECTOR.get(), Direction.NORTH);
        assertAtoms(helper, traceAtoms(helper, new BlockPos(0, 1, 0)), BeamStatus.ATOMS_DETECTED, Beamline.MAX_LENGTH);
        assertAtoms(helper, traceAtoms(helper, new BlockPos(2, 1, 0)), BeamStatus.NO_DETECTOR, Beamline.MAX_LENGTH);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void atomsAndLightKeepToTheirOwnComponents(GameTestHelper helper) {
        // Atoms stop at the double-slit parts; light stops at a magnet and isn't seen by a Spin Detector.
        place(helper, new BlockPos(1, 1, 2), QMBlocks.SLIT_PLATE.get(), Direction.SOUTH);
        place(helper, DETECTOR, QMBlocks.SPIN_DETECTOR.get(), Direction.NORTH);
        assertAtoms(helper, traceAtoms(helper, OVEN), BeamStatus.BLOCKED, 2);
        BeamTrace laser = Beamline.trace(helper.getLevel(), helper.absolutePos(OVEN), Direction.SOUTH);
        helper.assertValueEqual(laser.status(), BeamStatus.BLOCKED, "a laser beam into a Spin Detector");
        helper.assertValueEqual(laser.distance(), 8, "where the laser beam stops");

        magnet(helper, 4, Z_SPLIT, Direction.SOUTH);
        laser = Beamline.trace(helper.getLevel(), helper.absolutePos(OVEN), Direction.SOUTH);
        helper.assertValueEqual(laser.status(), BeamStatus.BLOCKED, "a laser beam into a magnet");
        helper.assertValueEqual(laser.distance(), 4, "where the laser beam stops");
        BeamTrace lamp = Beamline.traceLight(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 3)), Direction.SOUTH);
        helper.assertValueEqual(lamp.status(), BeamStatus.BLOCKED, "a lamp's light into a magnet");

        helper.setBlock(new BlockPos(1, 1, 2), Blocks.AIR);
        place(helper, DETECTOR, QMBlocks.DETECTION_SCREEN.get(), Direction.NORTH);
        assertAtoms(helper, traceAtoms(helper, OVEN), BeamStatus.BLOCKED, 8);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void theOvenSendsFourAtomsATickWhileItHasEnergy(GameTestHelper helper) {
        AtomOvenBlockEntity oven = build(helper);
        SpinDetectorBlockEntity detector = helper.getBlockEntity(DETECTOR);
        helper.assertValueEqual(oven.status(), BeamStatus.OFF, "status before any power");
        oven.energy().setEnergy(10 * AtomOvenBlockEntity.ENERGY_PER_TICK);

        helper.startSequence()
                .thenExecuteAfter(15, () -> {
                    helper.assertValueEqual(detector.emitted(), 10L * AtomOvenBlockEntity.ATOMS_PER_TICK, "atoms from ten ticks");
                    helper.assertValueEqual(detector.count(Outcome.UNSPLIT), detector.emitted(), "atoms in one spot");
                    helper.assertValueEqual(detector.setup(), new SpinSetup(List.of()), "the run's magnets");
                    helper.assertValueEqual(oven.energy().getEnergyStored(), 0, "energy left");
                    helper.assertValueEqual(oven.status(), BeamStatus.OFF, "status once the energy ran out");
                    oven.energy().setEnergy(10 * AtomOvenBlockEntity.ENERGY_PER_TICK);
                })
                .thenExecuteAfter(1, () -> {
                    helper.assertValueEqual(oven.status(), BeamStatus.ATOMS_DETECTED, "status while sending atoms");
                    AtomOvenMenu menu = new AtomOvenMenu(1, oven);
                    helper.assertValueEqual(menu.status(), BeamStatus.ATOMS_DETECTED, "status in the menu");
                    helper.assertValueEqual(menu.distance(), 8, "distance in the menu");
                })
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aChangedMagnetStartsANewRun(GameTestHelper helper) {
        AtomOvenBlockEntity oven = build(helper, Z_SPLIT);
        SternGerlachMagnetBlockEntity magnet = helper.getBlockEntity(magnetPos(0));
        SpinDetectorBlockEntity detector = helper.getBlockEntity(DETECTOR);
        helper.onEachTick(() -> oven.energy().setEnergy(AtomOvenBlockEntity.CAPACITY));
        int[] run = new int[1];

        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    run[0] = detector.run();
                    helper.assertTrue(detector.emitted() >= 3 * AtomOvenBlockEntity.ATOMS_PER_TICK, "only " + detector.emitted() + " atoms in 5 ticks");
                    magnet.stepAngle(6);
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertValueEqual(detector.run(), run[0] + 1, "run after turning the magnet");
                    helper.assertTrue(detector.emitted() <= 3L * AtomOvenBlockEntity.ATOMS_PER_TICK, detector.emitted() + " atoms in a run 3 ticks old");
                    helper.assertValueEqual(detector.setup(), new SpinSetup(List.of(X_SPLIT)), "magnets of the new run");
                    magnet.cyclePort();
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertValueEqual(detector.run(), run[0] + 2, "run after setting the magnet to another beam");
                    helper.assertValueEqual(detector.setup(), new SpinSetup(List.of(X_UP)), "magnets of the new run");
                    magnet(helper, magnetPos(1).getZ(), Z_SPLIT, Direction.SOUTH);
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertValueEqual(detector.run(), run[0] + 3, "run after adding a magnet");
                    helper.assertValueEqual(detector.setup(), new SpinSetup(List.of(X_UP, Z_SPLIT)), "magnets of the new run");
                })
                .thenExecuteAfter(5, () -> helper.assertValueEqual(detector.run(), run[0] + 3, "run with nothing changed"))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aNewRunSendsItsAtomsThroughItsOwnMagnets(GameTestHelper helper) {
        SpinDetectorBlockEntity detector = detectorAt(helper);
        detector.receive(helper.getLevel(), new SpinSetup(List.of(Z_SPLIT)), 100);
        detector.receive(helper.getLevel(), new SpinSetup(List.of(Z_UP, Z_SPLIT)), 1_000);
        helper.assertValueEqual(detector.count(Outcome.DOWN), 0L, "atoms found spin down behind a spin-up filter");
        helper.assertTrue(detector.count(Outcome.ABSORBED) > 0, "the new run's filter stopped no atom");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aDetectorKeepsItsRunThroughSaveAndLoad(GameTestHelper helper) {
        AtomOvenBlockEntity oven = build(helper, Z_UP, X_UP, Z_SPLIT);
        SpinDetectorBlockEntity detector = helper.getBlockEntity(DETECTOR);
        oven.energy().setEnergy(10 * AtomOvenBlockEntity.ENERGY_PER_TICK);

        helper.runAfterDelay(15, () -> {
            ServerLevel level = helper.getLevel();
            helper.assertValueEqual(detector.emitted(), 40L, "atoms before saving");
            CompoundTag saved = detector.saveWithFullMetadata(level.registryAccess());
            SpinDetectorBlockEntity reloaded = load(helper, detector, saved);
            helper.assertValueEqual(reloaded.run(), detector.run(), "run");
            helper.assertValueEqual(reloaded.setup(), detector.setup(), "magnets");
            for (Outcome outcome : Outcome.values()) {
                helper.assertValueEqual(reloaded.count(outcome), detector.count(outcome), "atoms " + outcome);
            }

            // The loaded run carries on atom for atom as the one that was never saved.
            reloaded.receive(level, reloaded.setup(), 1_000);
            detector.receive(level, detector.setup(), 1_000);
            helper.assertValueEqual(reloaded.run(), detector.run(), "run after carrying on");
            for (Outcome outcome : Outcome.values()) {
                helper.assertValueEqual(reloaded.count(outcome), detector.count(outcome), "atoms " + outcome + " of the loaded and the unsaved run");
            }

            CompoundTag broken = saved.copy();
            broken.putLongArray("counts", new long[] {7, 8});
            SpinDetectorBlockEntity cleared = load(helper, detector, broken);
            helper.assertValueEqual(cleared.emitted(), 0L, "atoms of an impossible saved run");

            SternGerlachMagnetBlockEntity magnet = helper.getBlockEntity(magnetPos(1));
            BlockEntity magnetCopy = BlockEntity.loadStatic(magnet.getBlockPos(), magnet.getBlockState(), magnet.saveWithFullMetadata(level.registryAccess()),
                    level.registryAccess());
            helper.assertTrue(magnetCopy instanceof SternGerlachMagnetBlockEntity loaded && loaded.setting().equals(X_UP),
                    "the magnet loads as " + magnetCopy);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aRunSavedWithoutItsDrawsCarriesOnFromItsCount(GameTestHelper helper) {
        SpinDetectorBlockEntity detector = detectorAt(helper);
        SpinSetup setup = new SpinSetup(List.of(Z_UP, X_SPLIT));
        detector.receive(helper.getLevel(), setup, 500);
        CompoundTag saved = detector.saveWithFullMetadata(helper.getLevel().registryAccess());
        saved.remove("draws");
        SpinDetectorBlockEntity reloaded = load(helper, detector, saved);
        reloaded.receive(helper.getLevel(), setup, 1000);

        long[] expected = Arrays.stream(Outcome.values()).mapToLong(detector::count).toArray();
        ResumableRandom random = new ResumableRandom(SEED ^ (500 * 0x9E3779B97F4A7C15L));
        SternGerlachSequence sequence = setup.sequence();
        for (int i = 0; i < 1000; i++) {
            expected[sequence.sendAtom(random).ordinal()]++;
        }
        for (Outcome outcome : Outcome.values()) {
            helper.assertValueEqual(reloaded.count(outcome), expected[outcome.ordinal()], outcome + " atoms");
        }
        helper.assertValueEqual(reloaded.run(), detector.run(), "run");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aRepeatedMeasurementGivesTheSameAnswer(GameTestHelper helper) {
        measure(helper, 2_000, result -> {
            // The filter passes half the atoms, and the second magnet finds every one of them spin up again.
            assertNear(helper, result.split(), 1_000, Math.sqrt(2_000 * 0.25), "atoms past the filter");
            helper.assertValueEqual(result.down(), 0L, "atoms the second magnet finds spin down");
            helper.assertValueEqual(result.polarization(), 1.0, "polarization");
        }, Z_UP, Z_SPLIT);
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void measuringAcrossTheBeamMakesTheFirstAnswerRandomAgain(GameTestHelper helper) {
        measure(helper, 4_000, result -> {
            assertNear(helper, result.split(), 1_000, Math.sqrt(4_000 * 0.25 * 0.75), "atoms past both filters");
            helper.assertTrue(result.up() > 0 && result.down() > 0, "only one spot after z, x, z: " + result);
            assertNear(helper, result.polarization(), 0, result.standardError(), "polarization after z, x, z");
        }, Z_UP, X_UP, Z_SPLIT);
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aMagnetPassingBothBeamsStillMeasures(GameTestHelper helper) {
        // The middle magnet stops nothing, yet it measures along x, and z is random afterwards.
        measure(helper, 4_000, result -> {
            assertNear(helper, result.split(), 2_000, Math.sqrt(4_000 * 0.25), "atoms past the filter");
            assertNear(helper, result.polarization(), 0, result.standardError(), "polarization after z, x unfiltered, z");
        }, Z_UP, X_SPLIT, Z_SPLIT);
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void anAnalyzerTurnedByThetaReadsCosTheta(GameTestHelper helper) {
        measure(helper, 4_000, result -> {
            double expected = Math.cos(Math.toRadians(60));
            assertNear(helper, result.polarization(), expected, result.standardError(), "polarization 60° from the filter");
        }, Z_UP, new MagnetSetting(60, MagnetPort.BOTH));
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theDetectorMenuCarriesCountsAndMagnetsPastSixteenBits(GameTestHelper helper) {
        SpinDetectorBlockEntity detector = detectorAt(helper);
        List<MagnetSetting> magnets = new ArrayList<>();
        for (int i = 0; i < SpinDetectorBlockEntity.MAX_MAGNETS; i++) {
            magnets.add(new MagnetSetting((i * 15) % MagnetSetting.HALF_TURN, MagnetPort.byId(i % 3)));
        }
        CompoundTag tag = detector.saveWithoutMetadata(helper.getLevel().registryAccess());
        tag.put("setup", new SpinSetup(magnets).save());
        tag.putLongArray("counts", new long[] {5_000_000_000L, 70_000L, 123_456L, 0L});
        detector.loadWithComponents(tag, helper.getLevel().registryAccess());
        helper.assertValueEqual(detector.emitted(), 5_000_193_456L, "atoms loaded");

        // What the menu-data packets carry: each 16-bit half, as a short.
        ContainerData server = new WideContainerData(detector.menuData());
        SpinDetectorMenu client = new SpinDetectorMenu(1, null, null);
        helper.assertTrue(client.magnets() == null, "magnets before any data: " + client.magnets());
        for (int slot = 0; slot < server.getCount(); slot++) {
            client.setData(slot, (short) server.get(slot));
        }
        helper.assertValueEqual(client.magnets(), magnets, "magnets");
        for (Outcome outcome : Outcome.values()) {
            helper.assertValueEqual(client.count(outcome), detector.count(outcome), "atoms " + outcome);
        }
        helper.assertValueEqual(client.result(), SternGerlachResult.of(detector), "the run the client judges");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theMagnetMenuStepsTheAngleAndCyclesThePort(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.STERN_GERLACH_MAGNET.get().defaultBlockState().setValue(BeamlineComponentBlock.FACING, Direction.SOUTH));
        SternGerlachMagnetBlockEntity magnet = helper.getBlockEntity(CENTER);
        helper.assertValueEqual(magnet.setting(), Z_SPLIT, "a new magnet");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            BlockPos pos = helper.absolutePos(CENTER);
            player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5);
            SternGerlachMagnetMenu menu = (SternGerlachMagnetMenu) magnet.createMenu(4, player.getInventory(), player);
            player.containerMenu = menu;

            int epoch = Beamline.componentEpoch();
            press(player, 4, SternGerlachMagnetMenu.BUTTON_ANGLE_UP);
            helper.assertValueEqual(magnet.angle(), 15, "angle after one step up");
            helper.assertValueEqual(menu.angle(), 15, "angle shown in the menu");
            helper.assertTrue(Beamline.componentEpoch() != epoch, "turning the magnet doesn't make the ovens trace again");
            press(player, 4, SternGerlachMagnetMenu.BUTTON_ANGLE_DOWN);
            press(player, 4, SternGerlachMagnetMenu.BUTTON_ANGLE_DOWN);
            helper.assertValueEqual(magnet.angle(), 0, "angle stepped down past 0°");
            for (int i = 0; i < 12; i++) {
                press(player, 4, SternGerlachMagnetMenu.BUTTON_ANGLE_UP);
            }
            helper.assertValueEqual(magnet.angle(), 165, "angle stepped up past 165°");

            List<MagnetPort> ports = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                press(player, 4, SternGerlachMagnetMenu.BUTTON_PORT);
                ports.add(menu.port());
            }
            helper.assertValueEqual(ports, List.of(MagnetPort.UP, MagnetPort.DOWN, MagnetPort.BOTH), "ports in turn");
        } finally {
            player.containerMenu = player.inventoryMenu;
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void recordGivesTheRecorderTheRunAsResearchData(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SpinDetectorBlockEntity detector = detectorAt(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            BlockPos pos = helper.absolutePos(CENTER);
            player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5);
            int containerId = 7;
            player.containerMenu = new SpinDetectorMenu(containerId, detector);
            press(player, containerId, SpinDetectorMenu.BUTTON_RECORD);
            helper.assertValueEqual(player.getInventory().countItem(QMItems.RESEARCH_DATA.get()), 0, "Research Data before the first atom");

            detector.receive(level, new SpinSetup(List.of(Z_UP, Z_SPLIT)), 1_000);
            SternGerlachResult expected = SternGerlachResult.of(detector);
            press(player, containerId, SpinDetectorMenu.BUTTON_RECORD);
            ResearchData data = findData(player);
            helper.assertTrue(data != null, "no Research Data in the inventory after Record");
            helper.assertValueEqual(data.result(), expected, "the recorded result");
            helper.assertValueEqual(data.recorder(), player.getUUID(), "the recorder");

            int run = detector.run();
            press(player, containerId, SpinDetectorMenu.BUTTON_CLEAR);
            helper.assertValueEqual(detector.run(), run + 1, "run after Clear");
            helper.assertValueEqual(detector.emitted(), 0L, "atoms after Clear");
            helper.assertValueEqual(detector.setup(), new SpinSetup(List.of(Z_UP, Z_SPLIT)), "magnets after Clear");
            press(player, containerId, SpinDetectorMenu.BUTTON_RECORD);
            helper.assertValueEqual(player.getInventory().countItem(QMItems.RESEARCH_DATA.get()), 1, "Research Data after recording a cleared run");
        } finally {
            player.containerMenu = player.inventoryMenu;
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void spinDataKeepsItsResultThroughSavingAndSyncing(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        SternGerlachResult result = new SternGerlachResult(List.of(Z_UP, X_DOWN, Z_SPLIT), 4_000_000_000L, 501_234L, 498_766L, 0);
        ItemStack data = ResearchDataItem.create(new ResearchData(result, UUID.randomUUID(), "test"));
        ItemStack loaded = ItemStack.parseOptional(server.registryAccess(), (CompoundTag) data.save(server.registryAccess()));
        helper.assertValueEqual(loaded.get(QMDataComponents.RESEARCH_DATA), data.get(QMDataComponents.RESEARCH_DATA), "after saving and loading");
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess(), ConnectionType.NEOFORGE);
        ItemStack.STREAM_CODEC.encode(buf, data);
        helper.assertValueEqual(ItemStack.STREAM_CODEC.decode(buf).get(QMDataComponents.RESEARCH_DATA), data.get(QMDataComponents.RESEARCH_DATA),
                "after the network");

        List<Component> lines = new ArrayList<>();
        result.describe(lines);
        helper.assertValueEqual(lines.size(), 5, "tooltip lines: magnets, atoms, spin up, spin down, polarization");
        lines.clear();
        new SternGerlachResult(List.of(), 1_000, 0, 0, 1_000).describe(lines);
        helper.assertValueEqual(lines.size(), 3, "tooltip lines without a magnet: magnets, atoms, arrived");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void spinWantsAnAnswerThatRepeatsAndOneThatIsLost(GameTestHelper helper) {
        List<ExperimentCriterion> criteria = definition(helper, SPIN).criteria();
        ExperimentCriterion repeats = criteria.get(0);
        ExperimentCriterion lost = criteria.get(1);

        SternGerlachResult zz = run(helper, 2_000, Z_UP, Z_SPLIT);
        SternGerlachResult zxz = run(helper, 4_000, Z_UP, X_UP, Z_SPLIT);
        helper.assertTrue(repeats.test(zz), "z, z doesn't count as a repeated answer: " + zz);
        helper.assertFalse(lost.test(zz), "z, z counts as a lost answer: " + zz);
        helper.assertTrue(lost.test(zxz), "z, x, z doesn't count as a lost answer: " + zxz);
        helper.assertFalse(repeats.test(zxz), "z, x, z counts as a repeated answer: " + zxz);
        assertFailed(helper, repeats.checks(zxz), QMLang.CHECK_MAGNETS, QMLang.CHECK_POLARIZATION);

        // Only the angles between the magnets count, and either beam will do.
        helper.assertTrue(repeats.test(run(helper, 2_000, X_UP, X_SPLIT)), "x, x doesn't count as a repeated answer");
        helper.assertTrue(repeats.test(run(helper, 2_000, Z_DOWN, Z_SPLIT)), "z down, z doesn't count as a repeated answer");
        helper.assertTrue(lost.test(run(helper, 4_000, X_DOWN, Z_UP, X_SPLIT)), "x, z, x doesn't count as a lost answer");

        assertFailed(helper, repeats.checks(new SternGerlachResult(List.of(Z_UP, X_SPLIT), 2_000, 500, 500, 0)), QMLang.CHECK_MAGNETS,
                QMLang.CHECK_POLARIZATION);
        assertFailed(helper, repeats.checks(new SternGerlachResult(List.of(Z_UP, Z_UP), 2_000, 1_000, 0, 0)), QMLang.CHECK_MAGNETS);
        assertFailed(helper, repeats.checks(new SternGerlachResult(List.of(Z_SPLIT), 2_000, 1_000, 1_000, 0)), QMLang.CHECK_MAGNETS,
                QMLang.CHECK_POLARIZATION);
        assertFailed(helper, repeats.checks(new SternGerlachResult(List.of(Z_UP, Z_SPLIT), 1_000, 499, 0, 0)), QMLang.CHECK_ATOMS);
        assertFailed(helper, repeats.checks(new SternGerlachResult(List.of(Z_UP, Z_SPLIT), 1_400, 600, 40, 0)), QMLang.CHECK_POLARIZATION);
        assertFailed(helper, lost.checks(new SternGerlachResult(List.of(Z_UP, X_UP, Z_SPLIT), 4_000, 625, 375, 0)), QMLang.CHECK_POLARIZATION);
        assertFailed(helper, lost.checks(new SternGerlachResult(List.of(Z_UP, X_UP, X_SPLIT), 4_000, 1_000, 0, 0)), QMLang.CHECK_MAGNETS,
                QMLang.CHECK_POLARIZATION);
        helper.assertTrue(lost.test(new SternGerlachResult(List.of(Z_UP, X_UP, Z_SPLIT), 4_000, 550, 450, 0)), "|P| = 0.1 doesn't count");

        helper.assertFalse(repeats.test(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true)), "a double-slit run counts");
        ExperimentCriterion fringes = definition(helper, QMResearch.WAVE_PARTICLE_DUALITY.location()).criteria().getFirst();
        helper.assertFalse(fringes.test(zz), "a Stern–Gerlach run counts as fringes");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aSpinCriterionCountsAnglesFromTheFirstFilter(GameTestHelper helper) {
        MinMaxBounds.Doubles small = MinMaxBounds.Doubles.atMost(0.2);
        SternGerlachCriterion fromZ = new SternGerlachCriterion(List.of(0, 90), 0, 500, small);
        SternGerlachCriterion fromX = new SternGerlachCriterion(List.of(90, 0), 90, 500, small);
        helper.assertValueEqual(fromX.describe(), fromZ.describe(), "the same apparatus turned about the beam");
        SternGerlachResult xzx = new SternGerlachResult(List.of(X_UP, Z_UP, X_SPLIT), 4_000, 500, 500, 0);
        SternGerlachResult zxz = new SternGerlachResult(List.of(Z_UP, X_UP, Z_SPLIT), 4_000, 500, 500, 0);
        helper.assertTrue(fromZ.test(xzx) && fromZ.test(zxz) && fromX.test(xzx) && fromX.test(zxz), "turning the apparatus changes what counts");
        // A magnet turned by a half turn is the same magnet: 165° and −15° are one axis.
        SternGerlachCriterion tilted = new SternGerlachCriterion(List.of(165), 15, 0, MinMaxBounds.Doubles.ANY);
        helper.assertTrue(tilted.test(new SternGerlachResult(List.of(Z_UP, new MagnetSetting(30, MagnetPort.BOTH)), 100, 50, 0, 0)),
                "the angle between 165° and 15° isn't 30°");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aPolarizationRangeNeedsEnoughAtomsToSettleIt(GameTestHelper helper) {
        assertParses(helper, "{\"type\": \"qmech:stern_gerlach\", \"filters\": [0], \"polarization\": {\"min\": 0.9}}", false);
        assertParses(helper, "{\"type\": \"qmech:stern_gerlach\", \"filters\": [0], \"min_atoms\": 99, \"polarization\": {\"min\": 0.9}}", false);
        assertParses(helper, "{\"type\": \"qmech:stern_gerlach\", \"filters\": [0], \"min_atoms\": 100, \"polarization\": {\"min\": 0.9}}", true);
        assertParses(helper, "{\"type\": \"qmech:stern_gerlach\", \"filters\": [0], \"min_atoms\": 10}", true);
        assertParses(helper, "{\"type\": \"qmech:stern_gerlach\", \"filters\": [180]}", false);
        assertParses(helper, "{\"type\": \"qmech:stern_gerlach\", \"analyzer\": -15}", false);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void twoRunsCompleteSpinOnceMatterWavesIsDone(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UUID player = UUID.randomUUID();
        SternGerlachResult repeated = new SternGerlachResult(List.of(Z_UP, Z_SPLIT), 1_200, 600, 0, 0);
        SternGerlachResult lost = new SternGerlachResult(List.of(Z_UP, X_UP, Z_SPLIT), 2_400, 310, 290, 0);
        helper.assertFalse(Research.isAvailable(server, player, SPIN), "Spin is open before Matter Waves");
        helper.assertValueEqual(Research.submit(server, player, repeated), List.of(), "credits before Matter Waves");

        Research.grant(server, player, MATTER_WAVES);
        helper.assertTrue(Research.isAvailable(server, player, SPIN), "Spin isn't open after Matter Waves");
        helper.assertValueEqual(Research.submit(server, player, repeated), List.of(new Research.Credit(SPIN, 0, false)), "credits for a repeated answer");
        helper.assertValueEqual(Research.submit(server, player, lost), List.of(new Research.Credit(SPIN, 1, true)), "credits for a lost answer");
        helper.assertTrue(Research.isComplete(helper.getLevel(), player, SPIN), "Spin isn't complete");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 400)
    public static void theStationCountsSpinData(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        Research.grant(helper.getLevel().getServer(), owner, MATTER_WAVES);
        helper.setBlock(CENTER, QMBlocks.RESEARCH_STATION.get());
        ResearchStationBlockEntity station = helper.getBlockEntity(CENTER);
        station.energy().setEnergy(ResearchStationBlockEntity.CAPACITY);
        station.setOwner(owner);
        SternGerlachResult repeated = new SternGerlachResult(List.of(Z_UP, Z_SPLIT), 1_200, 600, 0, 0);
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, ResearchDataItem.create(new ResearchData(repeated, owner, "test")));

        helper.succeedWhen(() -> {
            helper.assertValueEqual(station.outcome(), ResearchStationBlockEntity.Outcome.COUNTED, "the station's outcome");
            helper.assertValueEqual(station.outcomeResearch(), SPIN, "the outcome's research");
            helper.assertValueEqual(Research.progress(helper.getLevel().getServer(), owner).metCriteria(SPIN), Set.of(0), "criteria met");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void theAtomOvenNeedsMatterWaves(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        helper.setBlock(CENTER, QMBlocks.LABORATORY_WORKBENCH.get());
        LaboratoryWorkbenchBlockEntity workbench = helper.getBlockEntity(CENTER);
        workbench.energy().setEnergy(LaboratoryWorkbenchBlockEntity.CAPACITY);
        workbench.setOwner(owner);
        ItemStack[] ingredients = {QMItems.ELECTRON_GUN.toStack(), new ItemStack(Items.FURNACE)};
        for (int slot = 0; slot < ingredients.length; slot++) {
            workbench.inventory().setStackInSlot(slot, ingredients[slot]);
        }

        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertValueEqual(workbench.progress(), 0, "progress without the research");
                    helper.assertValueEqual(workbench.missingResearch(), MATTER_WAVES, "the research the workbench waits for");
                    Research.grant(helper.getLevel().getServer(), owner, MATTER_WAVES);
                })
                .thenWaitUntil(() -> {
                    ItemStack output = workbench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT);
                    helper.assertTrue(output.is(QMItems.ATOM_OVEN.get()), "output is " + output);
                })
                .thenSucceed();
    }

    private static AtomOvenBlockEntity build(GameTestHelper helper, MagnetSetting... magnets) {
        helper.setBlock(OVEN, QMBlocks.ATOM_OVEN.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
        for (int i = 0; i < magnets.length; i++) {
            magnet(helper, magnetPos(i).getZ(), magnets[i], Direction.SOUTH);
        }
        SpinDetectorBlockEntity detector = place(helper, DETECTOR, QMBlocks.SPIN_DETECTOR.get(), Direction.NORTH);
        detector.seedNextRun(SEED);
        return helper.getBlockEntity(OVEN);
    }

    /** Runs the oven for five ticks first, so the detector takes its magnets from the real line. */
    private static void measure(GameTestHelper helper, int atoms, Consumer<SternGerlachResult> check, MagnetSetting... magnets) {
        AtomOvenBlockEntity oven = build(helper, magnets);
        SpinDetectorBlockEntity detector = helper.getBlockEntity(DETECTOR);
        oven.energy().setEnergy(5 * AtomOvenBlockEntity.ENERGY_PER_TICK);
        helper.runAfterDelay(10, () -> {
            long sent = 5L * AtomOvenBlockEntity.ATOMS_PER_TICK;
            helper.assertValueEqual(detector.emitted(), sent, "atoms from the oven");
            helper.assertValueEqual(detector.setup(), new SpinSetup(List.of(magnets)), "the run's magnets");
            detector.receive(helper.getLevel(), detector.setup(), (int) (atoms - sent));
            check.accept(SternGerlachResult.of(detector));
            helper.succeed();
        });
    }

    private static SternGerlachResult run(GameTestHelper helper, int atoms, MagnetSetting... magnets) {
        SpinDetectorBlockEntity detector = detectorAt(helper);
        detector.receive(helper.getLevel(), new SpinSetup(List.of(magnets)), atoms);
        return SternGerlachResult.of(detector);
    }

    private static SpinDetectorBlockEntity detectorAt(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.AIR);
        SpinDetectorBlockEntity detector = place(helper, CENTER, QMBlocks.SPIN_DETECTOR.get(), Direction.NORTH);
        detector.seedNextRun(SEED);
        return detector;
    }

    private static BlockPos magnetPos(int index) {
        return new BlockPos(1, 1, 2 + 2 * index);
    }

    private static void magnet(GameTestHelper helper, int z, MagnetSetting setting, Direction facing) {
        SternGerlachMagnetBlockEntity magnet = place(helper, new BlockPos(1, 1, z), QMBlocks.STERN_GERLACH_MAGNET.get(), facing);
        magnet.setAngle(setting.angle());
        magnet.setPort(setting.port());
        helper.assertValueEqual(magnet.setting(), setting, "the magnet at z = " + z);
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> T place(GameTestHelper helper, BlockPos pos, Block block, Direction facing) {
        helper.setBlock(pos, block.defaultBlockState().setValue(BeamlineComponentBlock.FACING, facing));
        return (T) helper.getBlockEntity(pos);
    }

    private static SpinDetectorBlockEntity load(GameTestHelper helper, SpinDetectorBlockEntity detector, CompoundTag saved) {
        ServerLevel level = helper.getLevel();
        BlockEntity loaded = BlockEntity.loadStatic(detector.getBlockPos(), detector.getBlockState(), saved, level.registryAccess());
        if (!(loaded instanceof SpinDetectorBlockEntity reloaded)) {
            throw new IllegalStateException("loading the saved data gave " + loaded);
        }
        return reloaded;
    }

    private static BeamTrace traceAtoms(GameTestHelper helper, BlockPos source) {
        return Beamline.traceAtoms(helper.getLevel(), helper.absolutePos(source), Direction.SOUTH);
    }

    private static void assertAtoms(GameTestHelper helper, BeamTrace trace, BeamStatus status, int distance) {
        helper.assertValueEqual(trace.status(), status, "atoms' status");
        helper.assertValueEqual(trace.distance(), distance, "distance for " + status);
    }

    /** Five standard errors: the fixed seed makes the run repeatable, and any other seed fails but once in millions. */
    private static void assertNear(GameTestHelper helper, double actual, double expected, double standardError, String what) {
        helper.assertTrue(Math.abs(actual - expected) < 5 * standardError, what + ": " + actual + ", expected " + expected + " ± " + standardError);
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

    private static void press(ServerPlayer player, int containerId, int button) {
        MenuActionPayload.dispatch(new MenuButtonPayload(containerId, button), player);
    }
}
