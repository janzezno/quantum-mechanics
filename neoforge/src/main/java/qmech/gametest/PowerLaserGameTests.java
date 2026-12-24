package qmech.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.beamline.BeamStatus;
import qmech.common.beamline.PowerLaserBlockEntity;
import qmech.common.energy.BasicGeneratorBlockEntity;
import qmech.common.energy.PhotonicGeneratorBlockEntity;
import qmech.common.machine.MachineBlock;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMItems;
import qmech.physics.optics.DeBroglie;

/**
 * Pinned to midnight, so everything the generators make comes from the beam. The framework's barrier roof lets sky
 * light through, so it would not shade them.
 */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class PowerLaserGameTests {

    private static final double SILICON_GAP = 1.12;
    private static final double SELENIUM_GAP = 1.95;
    private static final String BATCH = "power_laser";
    private static final BlockPos LASER = new BlockPos(1, 1, 0);
    private static final BlockPos GENERATOR = new BlockPos(1, 1, 5);
    /** Long enough for the beam to be traced and handed over a few times. */
    private static final int SETTLE = 5;

    private PowerLaserGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void clearMidnight(ServerLevel level) {
        level.setDayTime(18_000);
        level.setWeatherParameters(24_000, 0, false, false);
        level.setRainLevel(0);
        level.setThunderLevel(0);
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7, batch = BATCH, timeoutTicks = 200)
    public static void a630NmBeamOnSeleniumReturnsHalfTheFe(GameTestHelper helper) {
        PowerLaserBlockEntity laser = laser(helper, LASER, Direction.SOUTH, 630);
        PhotonicGeneratorBlockEntity generator = generator(helper, GENERATOR, Direction.NORTH, QMItems.SELENIUM_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        helper.onEachTick(() -> laser.energy().setEnergy(PowerLaserBlockEntity.CAPACITY));
        double expected = beamOutput(630, SELENIUM_GAP);
        int[] before = new int[1];
        helper.runAfterDelay(SETTLE, () -> {
            helper.assertValueEqual(laser.status(), BeamStatus.POWERING, "laser status");
            helper.assertValueEqual(laser.trace().distance(), 5, "distance to the generator");
            assertOutput(helper, generator, expected);
            helper.assertTrue(Math.abs(expected - 39.634) < 0.001, "the guide's 39.6 FE/t: " + expected);
            helper.assertValueEqual(generator.status(), PhotonicGeneratorBlockEntity.STATUS_GENERATING, "generator status");
            helper.assertValueEqual(generator.beamWavelengthNm(), 630, "the beam's wavelength at the generator");
            helper.assertBlockProperty(GENERATOR, MachineBlock.ACTIVE, true);
            before[0] = generator.energy().getEnergyStored();
        });
        helper.runAfterDelay(SETTLE + 100, () -> {
            int made = generator.energy().getEnergyStored() - before[0];
            helper.assertTrue(Math.abs(made - expected * 100) <= 2, "FE in 100 ticks at " + expected + " FE/t: " + made);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7, batch = BATCH)
    public static void theGuidesTableOfWavelengthsAndCells(GameTestHelper helper) {
        int[] wavelengths = {630, 630, 640, 700};
        double[] gaps = {SELENIUM_GAP, SILICON_GAP, SILICON_GAP, SILICON_GAP};
        double[] guide = {39.6, 22.8, 23.1, 25.3};
        PhotonicGeneratorBlockEntity[] generators = new PhotonicGeneratorBlockEntity[4];
        PowerLaserBlockEntity[] lasers = new PowerLaserBlockEntity[4];
        for (int i = 0; i < 4; i++) {
            ItemStack cell = gaps[i] == SELENIUM_GAP ? QMItems.SELENIUM_SOLAR_CELL.toStack() : QMItems.SILICON_SOLAR_CELL.toStack();
            lasers[i] = laser(helper, new BlockPos(i, 1, 0), Direction.SOUTH, wavelengths[i]);
            generators[i] = generator(helper, new BlockPos(i, 1, 4), Direction.NORTH, cell, ItemStack.EMPTY);
        }
        helper.onEachTick(() -> {
            for (PowerLaserBlockEntity laser : lasers) {
                laser.energy().setEnergy(PowerLaserBlockEntity.CAPACITY);
            }
        });
        helper.runAfterDelay(SETTLE, () -> {
            for (int i = 0; i < 4; i++) {
                double expected = beamOutput(wavelengths[i], gaps[i]);
                assertOutput(helper, generators[i], expected);
                helper.assertTrue(Math.abs(expected - guide[i]) < 0.05, wavelengths[i] + " nm on " + gaps[i] + " eV: " + expected + ", guide " + guide[i]);
            }
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7, batch = BATCH)
    public static void aLineBelowTheTopGapPassesToTheCellBelow(GameTestHelper helper) {
        PowerLaserBlockEntity tandemLaser = laser(helper, new BlockPos(0, 1, 0), Direction.SOUTH, 640);
        PhotonicGeneratorBlockEntity tandem = generator(helper, new BlockPos(0, 1, 4), Direction.NORTH, QMItems.SELENIUM_SOLAR_CELL.toStack(),
                QMItems.SILICON_SOLAR_CELL.toStack());
        PowerLaserBlockEntity seleniumLaser = laser(helper, new BlockPos(2, 1, 0), Direction.SOUTH, 640);
        PhotonicGeneratorBlockEntity selenium = generator(helper, new BlockPos(2, 1, 4), Direction.NORTH, QMItems.SELENIUM_SOLAR_CELL.toStack(),
                ItemStack.EMPTY);
        helper.onEachTick(() -> {
            tandemLaser.energy().setEnergy(PowerLaserBlockEntity.CAPACITY);
            seleniumLaser.energy().setEnergy(PowerLaserBlockEntity.CAPACITY);
        });
        helper.runAfterDelay(SETTLE, () -> {
            assertOutput(helper, tandem, beamOutput(640, SILICON_GAP));
            helper.assertValueEqual(tandem.beamShare(PhotonicGeneratorBlockEntity.TOP_CELL_SLOT), 0.0, "the selenium's share of a 640 nm beam");
            assertOutput(helper, selenium, 0);
            helper.assertValueEqual(selenium.status(), PhotonicGeneratorBlockEntity.STATUS_BEAM_BELOW_GAP, "selenium alone at 640 nm");
            helper.assertValueEqual(selenium.energy().getEnergyStored(), 0, "FE from a beam below the gap");
            helper.assertBlockProperty(new BlockPos(2, 1, 4), MachineBlock.ACTIVE, false);
            seleniumLaser.setWavelength(630);
            helper.runAfterDelay(SETTLE, () -> {
                assertOutput(helper, selenium, beamOutput(630, SELENIUM_GAP));
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7, batch = BATCH)
    public static void onlyAirAndGlassCarryTheBeamToAGeneratorFacingIt(GameTestHelper helper) {
        PowerLaserBlockEntity throughGlass = laser(helper, new BlockPos(0, 1, 0), Direction.SOUTH, 630);
        PhotonicGeneratorBlockEntity behindGlass = generator(helper, new BlockPos(0, 1, 4), Direction.NORTH, QMItems.SELENIUM_SOLAR_CELL.toStack(),
                ItemStack.EMPTY);
        helper.setBlock(new BlockPos(0, 1, 2), Blocks.GLASS);
        PowerLaserBlockEntity blocked = laser(helper, new BlockPos(2, 1, 0), Direction.SOUTH, 630);
        PhotonicGeneratorBlockEntity behindStone = generator(helper, new BlockPos(2, 1, 4), Direction.NORTH, QMItems.SELENIUM_SOLAR_CELL.toStack(),
                ItemStack.EMPTY);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        PowerLaserBlockEntity misaligned = laser(helper, new BlockPos(4, 1, 0), Direction.SOUTH, 630);
        PhotonicGeneratorBlockEntity sideways = generator(helper, new BlockPos(4, 1, 4), Direction.EAST, QMItems.SELENIUM_SOLAR_CELL.toStack(),
                ItemStack.EMPTY);
        helper.onEachTick(() -> {
            for (PowerLaserBlockEntity laser : new PowerLaserBlockEntity[] {throughGlass, blocked, misaligned}) {
                laser.energy().setEnergy(PowerLaserBlockEntity.CAPACITY);
            }
        });
        helper.runAfterDelay(SETTLE, () -> {
            helper.assertValueEqual(throughGlass.status(), BeamStatus.POWERING, "through glass");
            assertOutput(helper, behindGlass, beamOutput(630, SELENIUM_GAP));
            helper.assertValueEqual(blocked.status(), BeamStatus.BLOCKED, "through stone");
            helper.assertValueEqual(blocked.trace().distance(), 2, "where the stone stops it");
            assertOutput(helper, behindStone, 0);
            helper.assertValueEqual(misaligned.status(), BeamStatus.MISALIGNED, "onto a generator's side");
            assertOutput(helper, sideways, 0);
            helper.assertValueEqual(behindStone.status(), PhotonicGeneratorBlockEntity.STATUS_NIGHT, "a generator without a beam at midnight");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34, batch = BATCH)
    public static void theBeamReaches32Blocks(GameTestHelper helper) {
        // The template holds the whole beam: 32 blocks ahead of a laser at z = 0 is z = 32, the template's last but one.
        PowerLaserBlockEntity inReach = laser(helper, new BlockPos(0, 1, 0), Direction.SOUTH, 630);
        PhotonicGeneratorBlockEntity atTheEnd = generator(helper, new BlockPos(0, 1, 32), Direction.NORTH, QMItems.SELENIUM_SOLAR_CELL.toStack(),
                ItemStack.EMPTY);
        PowerLaserBlockEntity outOfReach = laser(helper, new BlockPos(2, 1, 0), Direction.SOUTH, 630);
        PhotonicGeneratorBlockEntity past = generator(helper, new BlockPos(2, 1, 33), Direction.NORTH, QMItems.SELENIUM_SOLAR_CELL.toStack(),
                ItemStack.EMPTY);
        helper.onEachTick(() -> {
            inReach.energy().setEnergy(PowerLaserBlockEntity.CAPACITY);
            outOfReach.energy().setEnergy(PowerLaserBlockEntity.CAPACITY);
        });
        helper.runAfterDelay(SETTLE, () -> {
            helper.assertValueEqual(inReach.status(), BeamStatus.POWERING, "a generator 32 blocks ahead");
            helper.assertValueEqual(inReach.trace().distance(), 32, "its distance");
            assertOutput(helper, atTheEnd, beamOutput(630, SELENIUM_GAP));
            helper.assertValueEqual(outOfReach.status(), BeamStatus.NO_RECEIVER, "a generator 33 blocks ahead");
            helper.assertValueEqual(outOfReach.trace().distance(), 32, "the beam's reach");
            assertOutput(helper, past, 0);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7, batch = BATCH, timeoutTicks = 200)
    public static void aBasicGeneratorRunsTheLaserSteadilyAtHalfPower(GameTestHelper helper) {
        // A burning Basic Generator makes 40 FE/t, half the laser's rating: one laser beams to a generator, one into stone.
        BasicGeneratorBlockEntity feedingBeam = burningGenerator(helper, new BlockPos(1, 1, 0));
        PowerLaserBlockEntity beaming = laser(helper, new BlockPos(1, 1, 1), Direction.SOUTH, 630);
        PhotonicGeneratorBlockEntity receiver = generator(helper, new BlockPos(1, 1, 5), Direction.NORTH, QMItems.SELENIUM_SOLAR_CELL.toStack(),
                ItemStack.EMPTY);
        BasicGeneratorBlockEntity feedingBlocked = burningGenerator(helper, new BlockPos(4, 1, 0));
        PowerLaserBlockEntity blocked = laser(helper, new BlockPos(4, 1, 1), Direction.SOUTH, 630);
        helper.setBlock(new BlockPos(4, 1, 3), Blocks.STONE);
        double expected = beamOutput(630, SELENIUM_GAP) * BasicGeneratorBlockEntity.GENERATION / PowerLaserBlockEntity.ENERGY_PER_TICK;
        for (int tick = SETTLE; tick < SETTLE + 20; tick++) {
            int at = tick;
            helper.runAfterDelay(at, () -> {
                helper.assertTrue(feedingBeam.burnTime() > 0 && feedingBlocked.burnTime() > 0, "the Basic Generators burn");
                helper.assertValueEqual(beaming.status(), BeamStatus.POWERING, "status of the laser fed 40 FE/t, tick " + at);
                helper.assertValueEqual(blocked.status(), BeamStatus.BLOCKED, "status of the blocked laser fed 40 FE/t, tick " + at);
                helper.assertValueEqual(beaming.drawPerTick(), BasicGeneratorBlockEntity.GENERATION, "the laser's draw, tick " + at);
                assertOutput(helper, receiver, expected);
            });
        }
        helper.runAfterDelay(SETTLE + 20, helper::succeed);
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7, batch = BATCH)
    public static void belowItsThresholdTheLaserDrawsButDoesNotLase(GameTestHelper helper) {
        PowerLaserBlockEntity weak = laser(helper, new BlockPos(1, 1, 0), Direction.SOUTH, 630);
        PhotonicGeneratorBlockEntity dark = generator(helper, new BlockPos(1, 1, 4), Direction.NORTH, QMItems.SELENIUM_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        PowerLaserBlockEntity atThreshold = laser(helper, new BlockPos(4, 1, 0), Direction.SOUTH, 630);
        PhotonicGeneratorBlockEntity lit = generator(helper, new BlockPos(4, 1, 4), Direction.NORTH, QMItems.SELENIUM_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        int below = PowerLaserBlockEntity.LASING_THRESHOLD - 1;
        helper.onEachTick(() -> {
            weak.energy().setEnergy(below);
            atThreshold.energy().setEnergy(PowerLaserBlockEntity.LASING_THRESHOLD);
        });
        helper.runAfterDelay(SETTLE, () -> {
            helper.assertValueEqual(weak.status(), BeamStatus.BELOW_THRESHOLD, "status just below the threshold");
            helper.assertValueEqual(weak.drawPerTick(), below, "a laser below threshold still draws its FE, as heat");
            assertOutput(helper, dark, 0);
            helper.assertValueEqual(dark.beamWavelengthNm(), 0, "beam from a laser below threshold");
            helper.assertBlockProperty(new BlockPos(1, 1, 0), MachineBlock.ACTIVE, false);
            helper.assertValueEqual(atThreshold.status(), BeamStatus.POWERING, "status at the threshold");
            assertOutput(helper, lit, beamOutput(630, SELENIUM_GAP) * PowerLaserBlockEntity.LASING_THRESHOLD / PowerLaserBlockEntity.ENERGY_PER_TICK);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7, batch = BATCH)
    public static void theBeamStopsWithTheLasersPower(GameTestHelper helper) {
        PowerLaserBlockEntity laser = laser(helper, LASER, Direction.SOUTH, 630);
        PhotonicGeneratorBlockEntity generator = generator(helper, GENERATOR, Direction.NORTH, QMItems.SELENIUM_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        laser.energy().setEnergy(3 * PowerLaserBlockEntity.ENERGY_PER_TICK);
        helper.runAfterDelay(SETTLE, () -> {
            helper.assertValueEqual(laser.status(), BeamStatus.OFF, "laser status once its FE ran out");
            helper.assertValueEqual(laser.energy().getEnergyStored(), 0, "laser FE left");
            helper.assertValueEqual(generator.beamWavelengthNm(), 0, "beam at the generator");
            assertOutput(helper, generator, 0);
            // Three hand-overs, each used once; fractions of an FE carry over, so the buffer holds the whole FE.
            double made = 3 * beamOutput(630, SELENIUM_GAP);
            helper.assertValueEqual(generator.energy().getEnergyStored(), (int) made, "FE from three ticks of beam");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7, batch = BATCH, timeoutTicks = 200)
    public static void aLaserPoweredByTheGeneratorItFeedsRunsDown(GameTestHelper helper) {
        // Face to face: the generator pushes its FE into the laser, which beams it straight back.
        PowerLaserBlockEntity laser = laser(helper, new BlockPos(3, 1, 2), Direction.SOUTH, 630);
        PhotonicGeneratorBlockEntity generator = generator(helper, new BlockPos(3, 1, 3), Direction.NORTH, QMItems.SELENIUM_SOLAR_CELL.toStack(),
                ItemStack.EMPTY);
        laser.energy().setEnergy(PowerLaserBlockEntity.CAPACITY);
        int[] last = {PowerLaserBlockEntity.CAPACITY};
        for (int tick = 20; tick <= 100; tick += 20) {
            int at = tick;
            helper.runAfterDelay(at, () -> {
                int total = laser.energy().getEnergyStored() + generator.energy().getEnergyStored();
                helper.assertTrue(total < last[0], "FE in the loop after " + at + " ticks: " + total + ", before " + last[0]);
                last[0] = total;
            });
        }
        helper.runAfterDelay(101, () -> {
            helper.assertValueEqual(laser.status(), BeamStatus.POWERING, "laser status");
            // Each tick the laser spends 80 FE and gets back what the selenium keeps of its 40 FE/t of light.
            double expected = PowerLaserBlockEntity.CAPACITY - 100 * (PowerLaserBlockEntity.ENERGY_PER_TICK - beamOutput(630, SELENIUM_GAP));
            helper.assertTrue(Math.abs(last[0] - expected) <= 80, "FE in the loop after 100 ticks: " + last[0] + ", expected about " + expected);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = BATCH)
    public static void theWavelengthStepsWithinItsRangeAndSurvivesASave(GameTestHelper helper) {
        PowerLaserBlockEntity laser = laser(helper, new BlockPos(1, 1, 1), Direction.SOUTH, PowerLaserBlockEntity.DEFAULT_WAVELENGTH_NM);
        laser.stepWavelength(-2);
        helper.assertValueEqual(laser.wavelengthNm(), 630, "650 nm two steps down");
        laser.stepWavelength(100);
        helper.assertValueEqual(laser.wavelengthNm(), 700, "the longest wavelength");
        laser.setWavelength(633);
        helper.assertValueEqual(laser.wavelengthNm(), 630, "633 nm snapped to the scale");
        CompoundTag tag = laser.saveWithoutMetadata(helper.getLevel().registryAccess());
        PowerLaserBlockEntity copy = new PowerLaserBlockEntity(laser.getBlockPos(), laser.getBlockState());
        copy.loadWithComponents(tag, helper.getLevel().registryAccess());
        helper.assertValueEqual(copy.wavelengthNm(), 630, "wavelength after a save");
        helper.succeed();
    }

    /**
     * What a generator makes from the laser's beam with one cell of {@code gapEv} that the line clears: the beam's power
     * times the gap over the photon energy, worked out here from {@code hc/λ} rather than through the mod's own path.
     */
    static double beamOutput(int nm, double gapEv) {
        double photon = DeBroglie.HC_EV_METRES / (nm / 1e9);
        return photon >= gapEv ? PowerLaserBlockEntity.ENERGY_PER_TICK * 0.5 * gapEv / photon : 0;
    }

    private static BasicGeneratorBlockEntity burningGenerator(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, QMBlocks.BASIC_GENERATOR.get());
        BasicGeneratorBlockEntity generator = helper.getBlockEntity(pos);
        generator.inventory().setStackInSlot(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
        return generator;
    }

    static PowerLaserBlockEntity laser(GameTestHelper helper, BlockPos pos, Direction facing, int nm) {
        helper.setBlock(pos, QMBlocks.POWER_LASER.get().defaultBlockState().setValue(MachineBlock.FACING, facing));
        PowerLaserBlockEntity laser = helper.getBlockEntity(pos);
        laser.setWavelength(nm);
        return laser;
    }

    static PhotonicGeneratorBlockEntity generator(GameTestHelper helper, BlockPos pos, Direction facing, ItemStack top, ItemStack bottom) {
        helper.setBlock(pos, QMBlocks.PHOTONIC_GENERATOR.get().defaultBlockState().setValue(MachineBlock.FACING, facing));
        PhotonicGeneratorBlockEntity generator = helper.getBlockEntity(pos);
        generator.inventory().setStackInSlot(PhotonicGeneratorBlockEntity.TOP_CELL_SLOT, top);
        generator.inventory().setStackInSlot(PhotonicGeneratorBlockEntity.BOTTOM_CELL_SLOT, bottom);
        return generator;
    }

    private static void assertOutput(GameTestHelper helper, PhotonicGeneratorBlockEntity generator, double expected) {
        helper.assertTrue(Math.abs(generator.powerPerTick() - expected) < 1e-9,
                "output " + generator.powerPerTick() + " FE/t, expected " + expected + " (beam " + generator.beamLight() + " FE/t at "
                        + generator.beamWavelengthNm() + " nm, status " + generator.status() + ")");
    }
}
