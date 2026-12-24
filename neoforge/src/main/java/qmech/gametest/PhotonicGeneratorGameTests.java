package qmech.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import qmech.QuantumMechanics;
import qmech.common.QMConfig;
import qmech.common.beamline.PowerLaserBlockEntity;
import qmech.common.energy.PhotonicGeneratorBlockEntity;
import qmech.common.energy.SolarCell;
import qmech.common.energy.Sunlight;
import qmech.common.environment.CryocoolerBlockEntity;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.RelativeSide;
import qmech.common.machine.SideConfig;
import qmech.common.machine.SideMode;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMItems;

/**
 * Tests that need the sun run in batches of their own, which pin the time and weather. Each asks for sky access, or the
 * framework would roof it in with barriers.
 */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class PhotonicGeneratorGameTests {

    private static final String NOON = "photonic_noon";
    private static final String NIGHT = "photonic_night";
    private static final String RAIN = "photonic_rain";
    private static final String DOUBLED_NOON = "photonic_doubled_noon";
    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    /** Past the first reading of the sky, and the light engine's update after a block above changes. */
    private static final int SETTLE = PhotonicGeneratorBlockEntity.SAMPLE_INTERVAL + 5;
    private static final double SILICON = 45;
    private static final double SELENIUM = 31.2375;
    private static final double SELENIUM_OVER_SILICON = 58.296;

    private static double sunlightMultiplierBeforeBatch = 1;

    private PhotonicGeneratorGameTests() {
    }

    @BeforeBatch(batch = NOON)
    public static void clearNoon(ServerLevel level) {
        pin(level, 6_000, false);
    }

    @BeforeBatch(batch = NIGHT)
    public static void clearMidnight(ServerLevel level) {
        pin(level, 18_000, false);
    }

    @BeforeBatch(batch = RAIN)
    public static void rainyNoon(ServerLevel level) {
        pin(level, 6_000, true);
    }

    @AfterBatch(batch = RAIN)
    public static void clearAfterRain(ServerLevel level) {
        pin(level, 6_000, false);
    }

    @BeforeBatch(batch = DOUBLED_NOON)
    public static void doubledSunlightAtNoon(ServerLevel level) {
        pin(level, 6_000, false);
        sunlightMultiplierBeforeBatch = QMConfig.SERVER.sunlightMultiplier.get();
        QMConfig.SERVER.sunlightMultiplier.set(2.0);
    }

    @AfterBatch(batch = DOUBLED_NOON)
    public static void restoreSunlight(ServerLevel level) {
        QMConfig.SERVER.sunlightMultiplier.set(sunlightMultiplierBeforeBatch);
    }

    private static void pin(ServerLevel level, long dayTime, boolean rain) {
        level.setDayTime(dayTime);
        level.setWeatherParameters(rain ? 0 : 24_000, rain ? 24_000 : 0, rain, false);
        level.setRainLevel(rain ? 1 : 0);
        level.setThunderLevel(0);
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = NOON, skyAccess = true)
    public static void aSiliconCellAloneMakes45FePerTickAtAClearNoon(GameTestHelper helper) {
        PhotonicGeneratorBlockEntity generator = place(helper, CENTER, QMItems.SILICON_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        helper.runAfterDelay(SETTLE, () -> {
            assertOutput(helper, generator, SILICON);
            helper.assertValueEqual(generator.status(), PhotonicGeneratorBlockEntity.STATUS_GENERATING, "status");
            helper.assertBlockProperty(CENTER, MachineBlock.ACTIVE, true);
            generator.energy().setEnergy(PhotonicGeneratorBlockEntity.CAPACITY);
            helper.assertValueEqual(generator.energy().extractEnergy(Integer.MAX_VALUE, true), PhotonicGeneratorBlockEntity.MAX_OUTPUT,
                    "FE a neighbour may pull per call");
            helper.succeed();
        });
    }

    /**
     * Mekanism's Solar Generator makes 50 J/t at a clear noon (20 FE/t at 2.5 J per FE), times its biome factor, 0.88 in
     * plains: 17.6 FE/t, against the silicon cell's 45 FE/t. Placed this way it has its sides off, so it keeps what it makes
     * and is read through its unsided FE capability.
     */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = NOON, skyAccess = true, timeoutTicks = 300)
    public static void aSiliconCellMakesAboutTwoAndAHalfMekanismSolarGenerators(GameTestHelper helper) {
        Block mekanismSolar = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanismgenerators:solar_generator"));
        helper.assertTrue(mekanismSolar != Blocks.AIR, "Mekanism Generators is in the dev run");
        PhotonicGeneratorBlockEntity generator = place(helper, new BlockPos(0, 1, 1), QMItems.SILICON_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        BlockPos mekanismPos = new BlockPos(2, 1, 1);
        helper.setBlock(mekanismPos, mekanismSolar);
        int measured = 100;
        int[] start = new int[1];
        helper.runAfterDelay(SETTLE, () -> start[0] = mekanismEnergy(helper, mekanismPos));
        helper.runAfterDelay(SETTLE + measured, () -> {
            double mekanism = (mekanismEnergy(helper, mekanismPos) - start[0]) / (double) measured;
            assertOutput(helper, generator, SILICON);
            double ratio = generator.powerPerTick() / mekanism;
            helper.assertTrue(mekanism > 15 && mekanism < 20.5, "Mekanism's Solar Generator makes " + mekanism + " FE/t at noon, expected 17.6");
            helper.assertTrue(ratio > 2.2 && ratio < 3, "silicon makes " + ratio + " times Mekanism's Solar Generator, expected about 2.6");
            helper.succeed();
        });
    }

    private static int mekanismEnergy(GameTestHelper helper, BlockPos pos) {
        IEnergyStorage energy = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(pos), null);
        helper.assertTrue(energy != null, "Mekanism's Solar Generator offers FE without a side");
        return energy.getEnergyStored();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = NOON, skyAccess = true)
    public static void seleniumOverSiliconBeatsEitherAlone(GameTestHelper helper) {
        PhotonicGeneratorBlockEntity tandem = place(helper, new BlockPos(0, 1, 0), QMItems.SELENIUM_SOLAR_CELL.toStack(), QMItems.SILICON_SOLAR_CELL.toStack());
        // An empty top slot lets all the light through to the bottom one.
        PhotonicGeneratorBlockEntity selenium = place(helper, new BlockPos(2, 1, 0), ItemStack.EMPTY, QMItems.SELENIUM_SOLAR_CELL.toStack());
        helper.runAfterDelay(SETTLE, () -> {
            assertOutput(helper, tandem, SELENIUM_OVER_SILICON);
            assertOutput(helper, selenium, SELENIUM);
            helper.assertTrue(tandem.cellShare(PhotonicGeneratorBlockEntity.TOP_CELL_SLOT) > 0.29, "the selenium on top keeps its share");
            helper.assertTrue(tandem.cellShare(PhotonicGeneratorBlockEntity.BOTTOM_CELL_SLOT) > 0.26, "the silicon below gets the rest");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = NOON, skyAccess = true)
    public static void siliconOverSeleniumLeavesTheSeleniumDark(GameTestHelper helper) {
        PhotonicGeneratorBlockEntity generator = place(helper, CENTER, QMItems.SILICON_SOLAR_CELL.toStack(), QMItems.SELENIUM_SOLAR_CELL.toStack());
        helper.runAfterDelay(SETTLE, () -> {
            assertOutput(helper, generator, SILICON);
            helper.assertValueEqual(generator.cellShare(PhotonicGeneratorBlockEntity.BOTTOM_CELL_SLOT), 0.0, "the selenium's share");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = NOON, skyAccess = true, timeoutTicks = 200)
    public static void fractionsOfAnFeAddUpAndSurviveASave(GameTestHelper helper) {
        PhotonicGeneratorBlockEntity generator = place(helper, CENTER, QMItems.SELENIUM_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        // Neighbours take nothing, so the buffer keeps all of it.
        int[] before = new int[1];
        helper.runAfterDelay(SETTLE, () -> before[0] = generator.energy().getEnergyStored());
        helper.runAfterDelay(SETTLE + 100, () -> {
            int made = generator.energy().getEnergyStored() - before[0];
            helper.assertTrue(Math.abs(made - SELENIUM * 100) <= 3, "FE in 100 ticks at 20.825 FE/t: " + made);
            double fraction = generator.feFraction();
            helper.assertTrue(fraction >= 0 && fraction < 1, "carried fraction " + fraction);
            CompoundTag tag = generator.saveWithoutMetadata(helper.getLevel().registryAccess());
            PhotonicGeneratorBlockEntity copy = new PhotonicGeneratorBlockEntity(generator.getBlockPos(), generator.getBlockState());
            copy.loadWithComponents(tag, helper.getLevel().registryAccess());
            helper.assertValueEqual(copy.feFraction(), fraction, "fraction after a save");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = NOON, skyAccess = true)
    public static void glassAndCablesLetTheSunThroughAndStoneShadesIt(GameTestHelper helper) {
        PhotonicGeneratorBlockEntity underGlass = place(helper, new BlockPos(0, 1, 0), QMItems.SILICON_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        PhotonicGeneratorBlockEntity underStone = place(helper, new BlockPos(2, 1, 0), QMItems.SILICON_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        PhotonicGeneratorBlockEntity underCable = place(helper, new BlockPos(0, 1, 2), QMItems.SILICON_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        // A cable two blocks up: the sky light reaching the air between has to pass the cable undimmed.
        PhotonicGeneratorBlockEntity belowCable = place(helper, new BlockPos(2, 0, 2), QMItems.SILICON_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        helper.setBlock(new BlockPos(0, 2, 0), Blocks.GLASS);
        helper.setBlock(new BlockPos(2, 2, 0), Blocks.STONE);
        helper.setBlock(new BlockPos(0, 2, 2), QMBlocks.COPPER_CABLE.get());
        helper.setBlock(new BlockPos(2, 2, 2), QMBlocks.COPPER_CABLE.get());
        // The sky light under the new stone updates a tick after it is set, so the first reading may still see the sky.
        int[] before = new int[1];
        helper.runAfterDelay(SETTLE, () -> {
            assertOutput(helper, underGlass, SILICON);
            assertOutput(helper, underCable, SILICON);
            assertOutput(helper, belowCable, SILICON);
            // assertOutput scales by the light the generator read, so check that it read the sun.
            for (PhotonicGeneratorBlockEntity lit : new PhotonicGeneratorBlockEntity[] {underGlass, underCable, belowCable}) {
                helper.assertValueEqual(lit.status(), PhotonicGeneratorBlockEntity.STATUS_GENERATING, "status under glass or a cable");
                helper.assertTrue(lit.sunlight() > 0.97, "sunlight under glass or a cable: " + lit.sunlight());
            }
            assertOutput(helper, underStone, 0);
            helper.assertValueEqual(underStone.status(), PhotonicGeneratorBlockEntity.STATUS_NO_SKY, "status under stone");
            before[0] = underStone.energy().getEnergyStored();
        });
        helper.runAfterDelay(SETTLE + PhotonicGeneratorBlockEntity.SAMPLE_INTERVAL, () -> {
            helper.assertValueEqual(underStone.energy().getEnergyStored(), before[0], "FE made under stone");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = NOON, skyAccess = true)
    public static void itPushesFeOnlyOutOfItsEnergyOutputFaces(GameTestHelper helper) {
        PhotonicGeneratorBlockEntity generator = place(helper, CENTER, QMItems.SILICON_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        // A cryocooler without a storage takes FE and never spends it.
        BlockPos east = CENTER.east();
        helper.setBlock(east, QMBlocks.CRYOCOOLER.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST));
        CryocoolerBlockEntity cooler = helper.getBlockEntity(east);
        Direction facing = generator.facing();
        helper.runAfterDelay(SETTLE, () -> {
            helper.assertTrue(cooler.energy().getEnergyStored() > 0, "the cooler got FE");
            helper.assertValueEqual(generator.energy().getEnergyStored(), 0, "a generator that can push keeps nothing");
            generator.sideConfig().setMode(SideConfig.Type.ENERGY, RelativeSide.of(facing, Direction.EAST), SideMode.NONE);
            int received = cooler.energy().getEnergyStored();
            helper.runAfterDelay(20, () -> {
                helper.assertValueEqual(cooler.energy().getEnergyStored(), received, "FE through a face set to Off");
                helper.assertTrue(generator.energy().getEnergyStored() > 0, "the generator keeps what it can't push");
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = NOON, skyAccess = true)
    public static void sunlightAndALaserBeamAddUp(GameTestHelper helper) {
        PowerLaserBlockEntity laser = PowerLaserGameTests.laser(helper, new BlockPos(0, 1, 1), Direction.EAST, 630);
        PhotonicGeneratorBlockEntity generator = PowerLaserGameTests.generator(helper, new BlockPos(2, 1, 1), Direction.WEST,
                QMItems.SELENIUM_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        helper.onEachTick(() -> laser.energy().setEnergy(PowerLaserBlockEntity.CAPACITY));
        helper.runAfterDelay(SETTLE, () -> {
            double sun = SELENIUM * generator.sunlight();
            double beam = PowerLaserGameTests.beamOutput(630, 1.95);
            helper.assertTrue(Math.abs(generator.powerPerTick() - (sun + beam)) < 0.005,
                    "output " + generator.powerPerTick() + " FE/t, expected " + sun + " from the sun and " + beam + " from the beam");
            helper.assertTrue(generator.sunlight() > 0.97, "sunlight at noon " + generator.sunlight());
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = DOUBLED_NOON, skyAccess = true)
    public static void theSunlightMultiplierScalesSunlightButNeverABeam(GameTestHelper helper) {
        PhotonicGeneratorBlockEntity sunlit = place(helper, new BlockPos(1, 1, 0), QMItems.SILICON_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        // A beam-fed generator under stone: whatever it makes comes from the laser.
        PowerLaserBlockEntity laser = PowerLaserGameTests.laser(helper, new BlockPos(0, 1, 2), Direction.EAST, 630);
        PhotonicGeneratorBlockEntity beamed = PowerLaserGameTests.generator(helper, new BlockPos(2, 1, 2), Direction.WEST,
                QMItems.SELENIUM_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.STONE);
        helper.onEachTick(() -> laser.energy().setEnergy(PowerLaserBlockEntity.CAPACITY));
        helper.runAfterDelay(SETTLE, () -> {
            assertOutput(helper, sunlit, 2 * SILICON);
            double beam = PowerLaserGameTests.beamOutput(630, 1.95);
            helper.assertTrue(Math.abs(beamed.powerPerTick() - beam) < 1e-9,
                    "beam output " + beamed.powerPerTick() + " FE/t, expected " + beam + ", unscaled (sunlight " + beamed.sunlight() + ")");
            sunlit.energy().setEnergy(PhotonicGeneratorBlockEntity.CAPACITY);
            helper.assertValueEqual(sunlit.energy().extractEnergy(Integer.MAX_VALUE, true), 2 * PhotonicGeneratorBlockEntity.MAX_OUTPUT,
                    "FE a neighbour may pull per call");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = NIGHT, skyAccess = true)
    public static void atNightItMakesNothing(GameTestHelper helper) {
        PhotonicGeneratorBlockEntity generator = place(helper, CENTER, QMItems.SILICON_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        helper.runAfterDelay(SETTLE, () -> {
            assertOutput(helper, generator, 0);
            helper.assertValueEqual(generator.status(), PhotonicGeneratorBlockEntity.STATUS_NIGHT, "status at midnight");
            helper.assertValueEqual(generator.energy().getEnergyStored(), 0, "FE at midnight");
            helper.assertBlockProperty(CENTER, MachineBlock.ACTIVE, false);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, batch = RAIN, skyAccess = true)
    public static void rainCloudsLetThroughThirtyPercent(GameTestHelper helper) {
        helper.assertTrue(helper.getLevel().getBiome(helper.absolutePos(CENTER)).value().hasPrecipitation(), "the test biome has weather");
        PhotonicGeneratorBlockEntity generator = place(helper, CENTER, QMItems.SILICON_SOLAR_CELL.toStack(), ItemStack.EMPTY);
        helper.runAfterDelay(SETTLE, () -> {
            assertOutput(helper, generator, SILICON);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void cloudsAndTheSunsHeightScaleTheLight(GameTestHelper helper) {
        helper.assertValueEqual(Sunlight.of(1, 0, 0), 1.0, "clear, sun overhead");
        helper.assertValueEqual(Sunlight.of(0.5, 0, 0), 0.5, "clear, sun 30° up");
        helper.assertValueEqual(Sunlight.of(-0.2, 0, 0), 0.0, "sun below the horizon");
        helper.assertTrue(Math.abs(Sunlight.of(1, 1, 0) - 0.3) < 1e-12, "rain");
        helper.assertTrue(Math.abs(Sunlight.of(1, 1, 1) - 0.1) < 1e-12, "thunderstorm");
        helper.assertTrue(Math.abs(Sunlight.of(0.5, 0.5, 0) - 0.5 * 0.65) < 1e-12, "half rain, sun 30° up");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theNetherHasNoSunlight(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        helper.assertTrue(nether != null, "the test server has a Nether");
        helper.assertFalse(Sunlight.hasOpenSky(nether, new BlockPos(0, 200, 0)), "open sky in the Nether");
        helper.assertValueEqual(Sunlight.onTopOf(nether, new BlockPos(0, 200, 0)), 0.0, "sunlight in the Nether");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlySolarCellsGoInItsSlotsOneEach(GameTestHelper helper) {
        place(helper, CENTER, ItemStack.EMPTY, ItemStack.EMPTY);
        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CENTER), Direction.UP);
        helper.assertTrue(items != null, "the generator offers its slots");
        helper.assertValueEqual(items.insertItem(PhotonicGeneratorBlockEntity.TOP_CELL_SLOT, new ItemStack(Items.DIRT), false).getCount(), 1,
                "dirt left over");
        helper.assertValueEqual(items.insertItem(PhotonicGeneratorBlockEntity.TOP_CELL_SLOT, new ItemStack(QMItems.SILICON.get()), false).getCount(), 1,
                "raw silicon left over");
        helper.assertValueEqual(items.insertItem(PhotonicGeneratorBlockEntity.TOP_CELL_SLOT, new ItemStack(QMItems.SILICON_SOLAR_CELL.get(), 2), false)
                .getCount(), 1, "cells left over");
        helper.assertValueEqual(SolarCell.of(QMItems.SILICON_SOLAR_CELL.toStack()), new SolarCell(1.12), "silicon's band gap");
        helper.assertValueEqual(SolarCell.of(QMItems.SELENIUM_SOLAR_CELL.toStack()), new SolarCell(1.95), "selenium's band gap");
        helper.succeed();
    }

    private static PhotonicGeneratorBlockEntity place(GameTestHelper helper, BlockPos pos, ItemStack top, ItemStack bottom) {
        helper.setBlock(pos, QMBlocks.PHOTONIC_GENERATOR.get());
        PhotonicGeneratorBlockEntity generator = helper.getBlockEntity(pos);
        generator.inventory().setStackInSlot(PhotonicGeneratorBlockEntity.TOP_CELL_SLOT, top);
        generator.inventory().setStackInSlot(PhotonicGeneratorBlockEntity.BOTTOM_CELL_SLOT, bottom);
        return generator;
    }

    /** Scaled by the sunlight the generator read; the message gives the clock and the weather, to tell which one was off. */
    private static void assertOutput(GameTestHelper helper, PhotonicGeneratorBlockEntity generator, double inFullSun) {
        ServerLevel level = helper.getLevel();
        String conditions = " (sunlight " + generator.sunlight() + ", day time " + level.getDayTime() + ", rain " + level.getRainLevel(1.0F) + ")";
        helper.assertTrue(Math.abs(generator.powerPerTick() - inFullSun * generator.sunlight()) < 0.005,
                "output " + generator.powerPerTick() + " FE/t, expected " + inFullSun + " in a full sun" + conditions);
        String batch = level.isRaining() ? "rain" : level.getDayTime() % 24_000 < 12_000 ? "noon" : "night";
        double expectedLight = switch (batch) {
            case "rain" -> Sunlight.RAIN;
            case "noon" -> 1;
            default -> 0;
        };
        if (generator.status() != PhotonicGeneratorBlockEntity.STATUS_NO_SKY && generator.status() != PhotonicGeneratorBlockEntity.STATUS_NO_CELLS) {
            helper.assertTrue(Math.abs(generator.sunlight() - expectedLight) < 0.03, "sunlight in the " + batch + " batch" + conditions);
        }
    }
}
