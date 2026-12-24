package qmech.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.beamline.BeamSourceBlockEntity;
import qmech.common.beamline.BeamSourceMenu;
import qmech.common.beamline.BeamStatus;
import qmech.common.beamline.BeamTrace;
import qmech.common.beamline.Beamline;
import qmech.common.beamline.LaserEmitterBlockEntity;
import qmech.common.beamline.PhaseShifterBlockEntity;
import qmech.common.beamline.PhaseShifterMenu;
import qmech.common.beamline.SinglePhotonDetectorBlockEntity;
import qmech.common.beamline.SinglePhotonDetectorMenu;
import qmech.common.energy.BasicGeneratorBlockEntity;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.RedstoneControl;
import qmech.common.machine.WideContainerData;
import qmech.common.network.MenuActionPayload;
import qmech.common.network.MenuButtonPayload;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMMenuTypes;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class InterferometerGameTests {

    static final BlockPos SOURCE = new BlockPos(0, 1, 1);
    static final BlockPos SPLITTER = new BlockPos(1, 1, 1);
    static final BlockPos PLATE = new BlockPos(2, 1, 1);
    static final BlockPos SOUTH = new BlockPos(4, 1, 5);
    static final BlockPos EAST = new BlockPos(5, 1, 4);

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void theManualsSquareHasADarkPortAndHalfATurnSwapsIt(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = square(helper);
        SinglePhotonDetectorBlockEntity east = helper.getBlockEntity(EAST);
        SinglePhotonDetectorBlockEntity south = helper.getBlockEntity(SOUTH);
        PhaseShifterBlockEntity plate = helper.getBlockEntity(PLATE);
        BlockPos power = new BlockPos(0, 1, 0);
        helper.setBlock(power, QMBlocks.BASIC_GENERATOR.get());
        BasicGeneratorBlockEntity generator = helper.getBlockEntity(power);
        generator.inventory().setStackInSlot(0, new ItemStack(Items.COAL));
        helper.startSequence().thenIdle(12).thenExecute(() -> {
            helper.assertValueEqual(laser.status(), BeamStatus.PHOTONS, "the connected laser");
            helper.assertTrue(east.emitted() >= 8, "generator did not power the square");
            helper.assertValueEqual(east.hits(), east.emitted(), "east at zero phase");
            helper.assertValueEqual(south.emitted(), east.emitted(), "same run at the dark port");
            helper.assertValueEqual(south.hits(), 0L, "south at zero phase");
            plate.stepPhase(12);
        }).thenIdle(6).thenExecute(() -> {
            helper.assertTrue(south.emitted() > 0 && south.emitted() < 8, "phase change did not start a new run");
            helper.assertValueEqual(east.hits(), 0L, "east at 180 degrees");
            helper.assertValueEqual(south.hits(), south.emitted(), "south at 180 degrees");
        }).thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void eachPhotonReachesExactlyOneDetectorAcrossTheFringe(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = square(helper);
        PhaseShifterBlockEntity plate = helper.getBlockEntity(PLATE);
        SinglePhotonDetectorBlockEntity south = helper.getBlockEntity(SOUTH);
        SinglePhotonDetectorBlockEntity east = helper.getBlockEntity(EAST);
        for (int step = 0; step < 3; step++) {
            plate.stepPhase(3);
            send(laser, 1);
            seed(helper, laser);
            for (int n = 1; n <= 2_000; n++) {
                send(laser, 1);
                helper.assertValueEqual(east.hits() + south.hits(), (long) n, "one hit per photon");
                helper.assertValueEqual(east.emitted(), (long) n, "laser total");
            }
            double expected = (1 - Math.cos(Math.toRadians(plate.phase()))) / 2;
            helper.assertTrue(Math.abs(south.hits() / 2_000.0 - expected) < 0.05, "south hits at " + plate.phase() + " degrees: " + south.hits());
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void rightClickTurnsBothKindsOfReflector(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = laser(helper, SOURCE, Direction.EAST);
        BlockPos north = SPLITTER.north();
        BlockPos south = SPLITTER.south();
        helper.setBlock(SPLITTER, QMBlocks.MIRROR.get());
        SinglePhotonDetectorBlockEntity a = detector(helper, north, Direction.SOUTH);
        SinglePhotonDetectorBlockEntity b = detector(helper, south, Direction.NORTH);
        send(laser, 4);
        helper.assertValueEqual(b.hits(), 4L, "east turns south");
        helper.useBlock(SPLITTER);
        send(laser, 5);
        helper.assertValueEqual(a.hits(), 5L, "east turns north");
        helper.setBlock(SPLITTER, QMBlocks.BEAM_SPLITTER.get());
        SinglePhotonDetectorBlockEntity straight = detector(helper, PLATE, Direction.WEST);
        send(laser, 7);
        helper.assertValueEqual(b.hits() + straight.hits(), 7L, "south and straight");
        helper.useBlock(SPLITTER);
        send(laser, 1);
        seed(helper, laser);
        send(laser, 2_000);
        helper.assertValueEqual(a.hits() + straight.hits(), 2_000L, "north and straight");
        helper.assertTrue(Math.abs(a.hits() - 1_000) < 120, "unbalanced splitter: " + a.hits());
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void aBlockedOrMisalignedBranchPausesBothPorts(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = square(helper);
        SinglePhotonDetectorBlockEntity east = helper.getBlockEntity(EAST);
        send(laser, 9);
        BeamTrace trace = laser.trace();
        send(laser, 1);
        helper.assertTrue(trace == laser.trace(), "a steady laser retraced");
        BlockPos arm = new BlockPos(1, 1, 2);
        helper.setBlock(arm, Blocks.STONE);
        send(laser, 1);
        helper.assertValueEqual(laser.status(), BeamStatus.BLOCKED, "second arm blocked");
        helper.setBlock(arm, Blocks.GLASS);
        detector(helper, SOUTH, Direction.SOUTH);
        send(laser, 1);
        helper.assertValueEqual(laser.status(), BeamStatus.MISALIGNED, "dark detector backwards");
        helper.assertValueEqual(east.emitted(), 10L, "a partial network sent photons");
        detector(helper, SOUTH, Direction.NORTH);
        place(helper, PLATE, QMBlocks.PHASE_SHIFTER.get(), Direction.SOUTH);
        send(laser, 1);
        helper.assertValueEqual(laser.status(), BeamStatus.MISALIGNED, "plate crosswise");
        place(helper, PLATE, QMBlocks.PHASE_SHIFTER.get(), Direction.EAST);
        send(laser, 1);
        helper.assertValueEqual(east.emitted(), 11L, "repaired optics and clear glass resume the run");
        laser.stepSetting(1);
        send(laser, 1);
        helper.assertValueEqual(east.emitted(), 1L, "wavelength changes the run");
        helper.setBlock(PLATE, Blocks.AIR);
        send(laser, 2);
        helper.assertValueEqual(east.emitted(), 2L, "removing the plate changes the run even at zero phase");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void theLaserDrawsTwentyFeAndItsRedstoneControlStopsCounting(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = laser(helper, SOURCE, Direction.EAST);
        SinglePhotonDetectorBlockEntity counter = detector(helper, PLATE, Direction.WEST);
        laser.energy().setEnergy(39);
        tick(laser);
        tick(laser);
        helper.assertValueEqual(laser.energy().getEnergyStored(), 19, "power after one photon");
        helper.assertValueEqual(counter.hits(), 1L, "straight path without a splitter");
        laser.setRedstoneControl(RedstoneControl.NEVER);
        send(laser, 1);
        helper.assertValueEqual(counter.hits(), 1L, "redstone stopped the laser");
        helper.assertValueEqual(laser.status(), BeamStatus.OFF, "redstone status");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void slitExperimentsAndOtherSourcesDoNotEnterTheNetwork(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = square(helper);
        helper.setBlock(SPLITTER, QMBlocks.SLIT_PLATE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        send(laser, 1);
        helper.assertValueEqual(laser.status(), BeamStatus.BLOCKED, "slits before the phase shifter");
        helper.setBlock(SPLITTER, QMBlocks.BEAM_SPLITTER.get());
        place(helper, SOURCE, QMBlocks.ELECTRON_GUN.get(), Direction.EAST);
        BeamSourceBlockEntity gun = helper.getBlockEntity(SOURCE);
        send(gun, 1);
        helper.assertValueEqual(gun.status(), BeamStatus.BLOCKED, "electron gun");
        BlockPos source = helper.absolutePos(SOURCE);
        helper.assertValueEqual(Beamline.traceLight(helper.getLevel(), source, Direction.EAST).status(), BeamStatus.BLOCKED, "mercury lamp");
        helper.assertValueEqual(Beamline.traceAtoms(helper.getLevel(), source, Direction.EAST).status(), BeamStatus.BLOCKED, "atom oven");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void feedbackIsRejectedBeforeSampling(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = laser(helper, new BlockPos(1, 1, 2), Direction.EAST);
        helper.setBlock(new BlockPos(2, 1, 2), QMBlocks.BEAM_SPLITTER.get());
        place(helper, new BlockPos(4, 1, 2), QMBlocks.MIRROR.get(), Direction.EAST);
        helper.setBlock(new BlockPos(4, 1, 1), QMBlocks.MIRROR.get());
        place(helper, new BlockPos(2, 1, 1), QMBlocks.MIRROR.get(), Direction.EAST);
        SinglePhotonDetectorBlockEntity counter = detector(helper, new BlockPos(2, 1, 3), Direction.NORTH);
        send(laser, 1);
        helper.assertValueEqual(laser.status(), BeamStatus.LOOP, "arm returned to the other splitter input");
        helper.assertValueEqual(counter.emitted(), 0L, "feedback sent a photon");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void theReachCountsTheTurnAndEveryBlockBeforeIt(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = laser(helper, new BlockPos(0, 1, 0), Direction.EAST);
        helper.setBlock(new BlockPos(1, 1, 0), QMBlocks.MIRROR.get());
        detector(helper, new BlockPos(1, 1, 32), Direction.NORTH);
        send(laser, 1);
        helper.assertValueEqual(laser.status(), BeamStatus.NO_PHOTON_DETECTOR, "33 blocks via mirror");
        SinglePhotonDetectorBlockEntity counter = detector(helper, new BlockPos(1, 1, 31), Direction.NORTH);
        send(laser, 1);
        helper.assertValueEqual(counter.hits(), 1L, "32 blocks via mirror");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void eightOutputsWorkAndANinthPausesAllOfThem(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = laser(helper, new BlockPos(1, 1, 0), Direction.SOUTH);
        for (int z = 1; z <= 7; z++) {
            helper.setBlock(new BlockPos(1, 1, z), QMBlocks.BEAM_SPLITTER.get());
            detector(helper, new BlockPos(2, 1, z), Direction.WEST);
        }
        SinglePhotonDetectorBlockEntity end = detector(helper, new BlockPos(1, 1, 9), Direction.NORTH);
        send(laser, 20);
        helper.assertValueEqual(end.emitted(), 20L, "eight outputs");
        helper.setBlock(new BlockPos(1, 1, 8), QMBlocks.BEAM_SPLITTER.get());
        detector(helper, new BlockPos(2, 1, 8), Direction.WEST);
        send(laser, 1);
        helper.assertValueEqual(laser.status(), BeamStatus.TOO_MANY_OUTPUTS, "ninth output");
        helper.assertValueEqual(end.emitted(), 20L, "paused at eight");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void reloadResumesTheExactSequenceAndRejectsBrokenCounts(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = square(helper);
        PhaseShifterBlockEntity plate = helper.getBlockEntity(PLATE);
        plate.stepPhase(6);
        SinglePhotonDetectorBlockEntity east = helper.getBlockEntity(EAST);
        send(laser, 1);
        seed(helper, laser);
        send(laser, 120);
        CompoundTag saved = laser.saveWithoutMetadata(helper.getLevel().registryAccess());
        CompoundTag address = east.saveWithoutMetadata(helper.getLevel().registryAccess());
        long[] observed = new long[100];
        for (int i = 0; i < observed.length; i++) {
            send(laser, 1);
            observed[i] = east.hits();
        }
        laser.loadWithComponents(saved, helper.getLevel().registryAccess());
        east.loadWithComponents(address, helper.getLevel().registryAccess());
        helper.assertValueEqual(east.emitted(), 120L, "saved totals");
        for (long hits : observed) {
            send(laser, 1);
            helper.assertValueEqual(east.hits(), hits, "same draw after reload");
        }
        saved.getCompound("photonRun").putLongArray("counts", new long[] {5, -2, 0});
        laser.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertValueEqual(east.emitted(), 0L, "rejected corrupt counts");
        send(laser, 1);
        helper.assertValueEqual(east.emitted(), 1L, "fresh run after bad save");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void thePhaseMenuClampsAndSavesItsDialAndClearResetsBothPorts(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = square(helper);
        PhaseShifterBlockEntity plate = helper.getBlockEntity(PLATE);
        SinglePhotonDetectorBlockEntity east = helper.getBlockEntity(EAST);
        SinglePhotonDetectorBlockEntity south = helper.getBlockEntity(SOUTH);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            BlockPos pos = helper.absolutePos(PLATE);
            player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            PhaseShifterMenu dial = new PhaseShifterMenu(1, plate);
            player.containerMenu = dial;
            MenuActionPayload.dispatch(new MenuButtonPayload(1, PhaseShifterMenu.BUTTON_DOWN), player);
            helper.assertValueEqual(dial.phase(), 0, "lower stop");
            MenuActionPayload.dispatch(new MenuButtonPayload(1, PhaseShifterMenu.BUTTON_UP), player);
            helper.assertValueEqual(dial.phase(), 15, "one step");
            CompoundTag saved = plate.saveWithoutMetadata(helper.getLevel().registryAccess());
            for (int i = 0; i < 24; i++) {
                MenuActionPayload.dispatch(new MenuButtonPayload(1, PhaseShifterMenu.BUTTON_UP), player);
            }
            helper.assertValueEqual(dial.phase(), 345, "upper stop");
            plate.loadWithComponents(saved, helper.getLevel().registryAccess());
            helper.assertValueEqual(dial.phase(), 15, "saved phase");
            send(laser, 6);
            SinglePhotonDetectorMenu menu = new SinglePhotonDetectorMenu(2, south);
            player.containerMenu = menu;
            helper.assertValueEqual(menu.emitted(), 6L, "detector menu");
            MenuActionPayload.dispatch(new MenuButtonPayload(2, SinglePhotonDetectorMenu.BUTTON_CLEAR), player);
            helper.assertValueEqual(menu.emitted(), 0L, "cleared from the south");
            helper.assertValueEqual(east.emitted(), 0L, "cleared on the east too");
            send(laser, 1);
            helper.assertValueEqual(east.hits() + south.hits(), 1L, "restarted");
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void thePhotonMenuCarriesLongCounts(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = square(helper);
        send(laser, 1);
        CompoundTag saved = laser.saveWithoutMetadata(helper.getLevel().registryAccess());
        saved.getCompound("photonRun").putLongArray("counts", new long[] {6_000_000_000L, 5_000_000_000L, 0});
        laser.loadWithComponents(saved, helper.getLevel().registryAccess());
        SinglePhotonDetectorBlockEntity east = helper.getBlockEntity(EAST);
        ContainerData server = new WideContainerData(east.menuData());
        SinglePhotonDetectorMenu client = new SinglePhotonDetectorMenu(1, null, null);
        for (int i = 0; i < server.getCount(); i++) {
            client.setData(i, (short) server.get(i));
        }
        helper.assertValueEqual(client.emitted(), 11_000_000_000L, "total across the wire");
        helper.assertValueEqual(client.hits(), 5_000_000_000L, "port hits across the wire");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_4X3X15)
    public static void theLongerArmSetsTheReachAndTheWavelengthSetsTheFringe(GameTestHelper helper) {
        // A 2 m arm with one mirror and a 28 m arm with three. They cross in air at (1, 1, 1).
        LaserEmitterBlockEntity laser = laser(helper, new BlockPos(0, 1, 0), Direction.EAST);
        helper.setBlock(new BlockPos(1, 1, 0), QMBlocks.BEAM_SPLITTER.get());
        helper.setBlock(new BlockPos(2, 1, 0), QMBlocks.MIRROR.get());
        place(helper, new BlockPos(1, 1, 13), QMBlocks.MIRROR.get(), Direction.EAST);
        helper.setBlock(new BlockPos(0, 1, 13), QMBlocks.MIRROR.get());
        place(helper, new BlockPos(0, 1, 1), QMBlocks.MIRROR.get(), Direction.EAST);
        helper.setBlock(new BlockPos(2, 1, 1), QMBlocks.BEAM_SPLITTER.get());
        SinglePhotonDetectorBlockEntity south = detector(helper, new BlockPos(2, 1, 4), Direction.NORTH);
        detector(helper, new BlockPos(3, 1, 1), Direction.WEST);
        send(laser, 100);
        BeamSourceMenu menu = new BeamSourceMenu(QMMenuTypes.LASER_EMITTER.get(), 1, laser);
        helper.assertValueEqual(menu.status(), BeamStatus.PHOTONS, "complete folded path");
        helper.assertValueEqual(menu.distance(), 32, "longest route includes the shared tail");
        // At 650 nm the extra 26 m is 40 million wavelengths. Two more reflections add π.
        helper.assertValueEqual(south.hits(), 100L, "bright at 650 nm");
        laser.setSetting(600);
        send(laser, 1);
        seed(helper, laser);
        send(laser, 2_000);
        // At 600 nm the extra third of a wave leaves (1 + cos(2π/3))/2 = 1/4 at this port.
        helper.assertTrue(Math.abs(south.hits() - 500) < 100, "south hits at 600 nm: " + south.hits());

        helper.setBlock(new BlockPos(1, 1, 13), Blocks.AIR);
        helper.setBlock(new BlockPos(0, 1, 13), Blocks.AIR);
        place(helper, new BlockPos(1, 1, 14), QMBlocks.MIRROR.get(), Direction.EAST);
        helper.setBlock(new BlockPos(0, 1, 14), QMBlocks.MIRROR.get());
        send(laser, 1);
        helper.assertValueEqual(menu.status(), BeamStatus.NO_PHOTON_DETECTOR, "31 m to splitter plus 3 m to detector");
        helper.assertValueEqual(south.emitted(), 2_000L, "long route paused both outputs");
        helper.succeed();
    }

    /** The Laboratory Manual's square: dark at {@link #SOUTH} and bright at {@link #EAST} at 0°. */
    static LaserEmitterBlockEntity square(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = laser(helper, SOURCE, Direction.EAST);
        helper.setBlock(SPLITTER, QMBlocks.BEAM_SPLITTER.get());
        place(helper, PLATE, QMBlocks.PHASE_SHIFTER.get(), Direction.WEST);
        helper.setBlock(new BlockPos(4, 1, 1), QMBlocks.MIRROR.get());
        helper.setBlock(new BlockPos(1, 1, 4), QMBlocks.MIRROR.get());
        helper.setBlock(new BlockPos(4, 1, 4), QMBlocks.BEAM_SPLITTER.get());
        detector(helper, SOUTH, Direction.NORTH);
        detector(helper, EAST, Direction.WEST);
        return laser;
    }

    static void place(GameTestHelper helper, BlockPos pos, Block block, Direction facing) {
        helper.setBlock(pos, block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
    }

    static LaserEmitterBlockEntity laser(GameTestHelper helper, BlockPos pos, Direction facing) {
        place(helper, pos, QMBlocks.LASER_EMITTER.get(), facing);
        return helper.getBlockEntity(pos);
    }

    static SinglePhotonDetectorBlockEntity detector(GameTestHelper helper, BlockPos pos, Direction facing) {
        place(helper, pos, QMBlocks.SINGLE_PHOTON_DETECTOR.get(), facing);
        return helper.getBlockEntity(pos);
    }

    static void seed(GameTestHelper helper, LaserEmitterBlockEntity laser) {
        CompoundTag saved = laser.saveWithoutMetadata(helper.getLevel().registryAccess());
        CompoundTag run = saved.getCompound("photonRun");
        run.putLong("seed", 20261222L);
        run.putLongArray("counts", new long[run.getLongArray("counts").length]);
        laser.loadWithComponents(saved, helper.getLevel().registryAccess());
    }

    static void send(BeamSourceBlockEntity source, int photons) {
        for (int i = 0; i < photons; i++) {
            source.energy().setEnergy(source.energyPerTick());
            tick(source);
        }
    }

    private static void tick(BeamSourceBlockEntity source) {
        MachineBlockEntity.serverTick(source.getLevel(), source.getBlockPos(), source.getBlockState(), source);
    }
}
