package qmech.gametest;

import static qmech.gametest.InterferometerGameTests.PLATE;
import static qmech.gametest.InterferometerGameTests.detector;
import static qmech.gametest.InterferometerGameTests.laser;
import static qmech.gametest.InterferometerGameTests.place;
import static qmech.gametest.InterferometerGameTests.send;
import static qmech.gametest.QuantumEraserGameTests.MARKER;
import static qmech.gametest.QuantumEraserGameTests.markedSquare;
import static qmech.gametest.QuantumEraserGameTests.polarizer;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.beamline.AtomOvenBlockEntity;
import qmech.common.beamline.BeamDisplay;
import qmech.common.beamline.BeamDisplay.Segment;
import qmech.common.beamline.BeamProjectorBlockEntity;
import qmech.common.beamline.ElectronGunBlockEntity;
import qmech.common.beamline.LaserEmitterBlockEntity;
import qmech.common.beamline.LightFilter;
import qmech.common.beamline.LightSourceBlockEntity;
import qmech.common.beamline.MagnetPort;
import qmech.common.beamline.PhaseShifterBlockEntity;
import qmech.common.beamline.PolarizerBlockEntity;
import qmech.common.beamline.SternGerlachMagnetBlockEntity;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.RedstoneControl;
import qmech.common.registries.QMBlocks;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class BeamDisplayGameTests {

    private static final BlockPos START = new BlockPos(1, 1, 0);

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void slitBeamsReachFromSourceToScreenOnlyWhileWorking(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = laser(helper, START, Direction.SOUTH);
        place(helper, START.south(32), QMBlocks.DETECTION_SCREEN.get(), Direction.NORTH);
        send(laser, 1);
        helper.assertValueEqual(laser.display(), BeamDisplay.EMPTY, "missing slit plate");
        place(helper, START.south(5), QMBlocks.SLIT_PLATE.get(), Direction.SOUTH);
        helper.setBlock(START.south(10), Blocks.GLASS);
        send(laser, 1);
        BeamDisplay first = laser.display();
        helper.assertValueEqual(first, new BeamDisplay(650, List.of(new Segment(0, 0, 0, 32, 255))), "full path through glass");
        send(laser, 10);
        helper.assertTrue(laser.display() == first, "steady emission rebuilt the display");
        laser.setSetting(500);
        send(laser, 1);
        helper.assertValueEqual(laser.display().wavelengthNm(), 500, "new wavelength");
        tick(laser);
        helper.assertValueEqual(laser.display(), BeamDisplay.EMPTY, "out of FE");
        send(laser, 1);
        helper.assertValueEqual(laser.display().wavelengthNm(), 500, "power restored");
        laser.setRedstoneControl(RedstoneControl.NEVER);
        send(laser, 1);
        helper.assertValueEqual(laser.display(), BeamDisplay.EMPTY, "redstone disabled");

        place(helper, START, QMBlocks.ELECTRON_GUN.get(), Direction.SOUTH);
        ElectronGunBlockEntity gun = helper.getBlockEntity(START);
        send(gun, 1);
        helper.assertValueEqual(gun.display(), new BeamDisplay(0, first.segments()), "electron beam");
        helper.setBlock(START.south(10), Blocks.STONE);
        send(gun, 1);
        helper.assertValueEqual(gun.display(), BeamDisplay.EMPTY, "obstructed beam");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void lightFollowsTheFilterAndIntensityAndNeedsAFacingCell(GameTestHelper helper) {
        BlockPos start = START.south(6);
        place(helper, start, QMBlocks.LIGHT_SOURCE.get(), Direction.NORTH);
        place(helper, START, QMBlocks.PHOTOELECTRIC_CELL.get(), Direction.SOUTH);
        LightSourceBlockEntity lamp = helper.getBlockEntity(start);
        lamp.energy().setEnergy(100);
        tick(lamp);
        helper.assertValueEqual(lamp.display(), new BeamDisplay(0, List.of(new Segment(0, 0, 0, -6, 255))), "all lines");
        lamp.setFilter(LightFilter.BLUE);
        lamp.setIntensity(20);
        tick(lamp);
        helper.assertValueEqual(lamp.display(), new BeamDisplay(436, List.of(new Segment(0, 0, 0, -6, 51))), "blue at 20%");
        place(helper, START, QMBlocks.PHOTOELECTRIC_CELL.get(), Direction.NORTH);
        tick(lamp);
        helper.assertValueEqual(lamp.display(), BeamDisplay.EMPTY, "cell faces away");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void theAtomBeamFadesAfterEachFilter(GameTestHelper helper) {
        place(helper, START, QMBlocks.ATOM_OVEN.get(), Direction.SOUTH);
        place(helper, START.south(2), QMBlocks.STERN_GERLACH_MAGNET.get(), Direction.NORTH);
        place(helper, START.south(4), QMBlocks.STERN_GERLACH_MAGNET.get(), Direction.NORTH);
        place(helper, START.south(6), QMBlocks.SPIN_DETECTOR.get(), Direction.NORTH);
        AtomOvenBlockEntity oven = helper.getBlockEntity(START);
        SternGerlachMagnetBlockEntity first = helper.getBlockEntity(START.south(2));
        SternGerlachMagnetBlockEntity second = helper.getBlockEntity(START.south(4));
        first.setPort(MagnetPort.UP);
        second.setPort(MagnetPort.DOWN);
        oven.energy().setEnergy(100);
        tick(oven);
        helper.assertValueEqual(oven.display().segments(), List.of(new Segment(0, 0, 0, 2, 255), new Segment(0, 2, 0, 4, 128)), "opposite filters");
        second.setAngle(90);
        tick(oven);
        helper.assertValueEqual(oven.display().segments().getLast(), new Segment(0, 4, 0, 6, 64), "quarter flux");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void bothArmsAreVisibleButTheDarkOutputIsAbsent(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = markedSquare(helper);
        send(laser, 1);
        assertPower(helper, laser, 6, 3, 0.5);
        assertPower(helper, laser, 4, 5, 0.5);
        helper.setBlock(MARKER, Blocks.AIR);
        send(laser, 1);
        assertPower(helper, laser, 1, 3, 0.5);
        assertPower(helper, laser, 4, 0, 0.5);
        helper.assertTrue(laser.display().segments().stream().anyMatch(s -> s.x1() == 1 && s.z1() == 3 && s.x2() == 4 && s.z2() == 3),
                "missing eastbound input to recombination");
        helper.assertTrue(laser.display().segments().stream().anyMatch(s -> s.x1() == 4 && s.z1() == 0 && s.x2() == 4 && s.z2() == 3),
                "missing southbound input to recombination");
        PhaseShifterBlockEntity phase = helper.getBlockEntity(PLATE);
        for (int step = 0; step <= 2; step++) {
            double south = step / 2.0;
            assertPower(helper, laser, 6, 3, 1 - south);
            assertPower(helper, laser, 4, 5, south);
            phase.stepPhase(6);
            send(laser, 1);
        }
        detector(helper, QuantumEraserGameTests.SOUTH, Direction.SOUTH);
        send(laser, 1);
        helper.assertValueEqual(laser.display(), BeamDisplay.EMPTY, "one backwards output pauses every branch");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aPolarizerDimsOnlyTheDownstreamGap(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = laser(helper, START, Direction.SOUTH);
        PolarizerBlockEntity plate = polarizer(helper, START.south(3), Direction.NORTH, 45);
        detector(helper, START.south(6), Direction.NORTH);
        send(laser, 1);
        assertPower(helper, laser, 0, 3, 1);
        assertPower(helper, laser, 0, 6, 0.5);
        plate.stepAxis(3);
        send(laser, 1);
        assertPower(helper, laser, 0, 3, 1);
        assertPower(helper, laser, 0, 6, 0);

        // Three 75° projections pass about 0.03%, less than a single step on the display.
        plate.stepAxis(-1);
        polarizer(helper, START.south(6), Direction.NORTH, 0);
        polarizer(helper, START.south(9), Direction.NORTH, 75);
        detector(helper, START.south(12), Direction.NORTH);
        send(laser, 1);
        helper.assertValueEqual(laser.display().segments().getLast(), new Segment(0, 9, 0, 12, 1), "faint output after three filters");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void aBurstOfChangesSendsTheFinalShutdownAndThenStaysQuiet(GameTestHelper helper) {
        place(helper, START, QMBlocks.LIGHT_SOURCE.get(), Direction.SOUTH);
        place(helper, START.south(6), QMBlocks.PHOTOELECTRIC_CELL.get(), Direction.NORTH);
        BlockPos pos = helper.absolutePos(START);
        class CountingLamp extends LightSourceBlockEntity {
            private int updates;
            private BeamDisplay last = BeamDisplay.EMPTY;

            CountingLamp() {
                super(pos, helper.getLevel().getBlockState(pos));
            }

            @Override
            protected void syncToClients() {
                updates++;
                last = display();
            }
        }
        CountingLamp lamp = new CountingLamp();
        lamp.setLevel(helper.getLevel());
        lamp.energy().setEnergy(120);
        for (int i = 0; i < 10; i++) {
            tick(lamp);
        }
        helper.assertValueEqual(lamp.updates, 1, "unchanged drawing");
        lamp.setFilter(LightFilter.BLUE);
        tick(lamp);
        lamp.setFilter(LightFilter.GREEN);
        tick(lamp);
        helper.assertValueEqual(lamp.updates, 2, "rapid filter changes coalesced");
        for (int i = 0; i < 20; i++) {
            tick(lamp);
        }
        helper.assertValueEqual(lamp.updates, 3, "one final update");
        helper.assertValueEqual(lamp.last, BeamDisplay.EMPTY, "last update clears the beam");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void aLateWatcherGetsTheWholeDrawingAndCanClearIt(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = markedSquare(helper);
        send(laser, 3);
        LaserEmitterBlockEntity watcher = new LaserEmitterBlockEntity(laser.getBlockPos(), laser.getBlockState());
        CompoundTag tag = laser.getUpdateTag(helper.getLevel().registryAccess());
        helper.assertTrue(!tag.contains("photonRun") && !tag.contains("energy"), "server data leaked");
        helper.assertTrue(!laser.saveWithoutMetadata(helper.getLevel().registryAccess()).contains("beamSegments"), "saved transient geometry");
        watcher.loadWithComponents(tag, helper.getLevel().registryAccess());
        helper.assertValueEqual(watcher.display(), laser.display(), "branch drawing round trip");
        Vec3 end = Vec3.atCenterOf(helper.absolutePos(QuantumEraserGameTests.SOUTH));
        helper.assertTrue(watcher.beamBounds().contains(end), "bounds miss the far output");
        tick(laser);
        watcher.loadWithComponents(laser.getUpdateTag(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        helper.assertValueEqual(watcher.display(), BeamDisplay.EMPTY, "stale drawing after shutdown");
        helper.assertTrue(!watcher.beamBounds().contains(end), "old bounds after shutdown");
        helper.succeed();
    }

    private static void assertPower(GameTestHelper helper, LaserEmitterBlockEntity laser, int x, int z, double expected) {
        List<Segment> ends = laser.display().segments().stream().filter(s -> s.x2() == x && s.z2() == z).toList();
        helper.assertValueEqual(ends.size(), expected == 0 ? 0 : 1, "segments ending at " + x + ", " + z);
        if (expected > 0) {
            helper.assertTrue(Math.abs(ends.getFirst().power() - 255 * expected) <= 0.51, "wrong intensity at " + x + ", " + z);
        }
    }

    private static void tick(BeamProjectorBlockEntity source) {
        MachineBlockEntity.serverTick(source.getLevel(), source.getBlockPos(), source.getBlockState(), source);
    }
}
