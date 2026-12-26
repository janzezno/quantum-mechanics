package qmech.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.energy.cable.CableBlock;
import qmech.common.energy.cable.CableNetworks;
import qmech.common.energy.cable.CableReading;
import qmech.common.energy.cable.SuperconductingCableBlock;
import qmech.common.environment.CryocoolerBlockEntity;
import qmech.common.environment.Cryogenics;
import qmech.common.environment.Environments;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.RelativeSide;
import qmech.common.machine.SideConfig;
import qmech.common.machine.SideMode;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMItems;
import qmech.physics.electric.CableLine;
import qmech.physics.electric.SuperconductingLine;

/**
 * The coolers' fronts take no power, so every FE pushed in is counted at the receiving workbench. A cooler starts from a
 * saved cold-head temperature where a test doesn't need the whole cooldown.
 */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class SuperconductingCableGameTests {

    private static final int RUN = 100;
    private static final double ROOM = Environments.ROOM_TEMPERATURE;
    private static final double CRITICAL = SuperconductingLine.NIOBIUM_CRITICAL_TEMPERATURE;
    /** The cold head moves every sample interval, and the network reads it on the next use. */
    private static final int LAG = CryocoolerBlockEntity.SAMPLE_INTERVAL + 2;

    private SuperconductingCableGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34, timeoutTicks = RUN + 40)
    public static void warmNiobiumLosesMoreThanCopper(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = workbench(helper, new BlockPos(1, 1, 0));
        line(helper, QMBlocks.NIOBIUM_CABLE.get(), 1, 1, 32);
        IEnergyStorage entry = entry(helper, new BlockPos(1, 1, 32), Direction.SOUTH);
        double warm = warmTransmission(32);
        // The guide's table: 32 blocks deliver 74.9 % warm, 96.8 % in copper; 100 blocks 40.5 %.
        helper.assertTrue(Math.abs(warm - 0.749) < 5e-4, "32 warm blocks: " + warm);
        helper.assertTrue(Math.abs(warmTransmission(100) - 0.405) < 5e-4, "100 warm blocks: " + warmTransmission(100));
        helper.assertTrue(warm < CableLine.transmission(32 * CableLine.attenuation(CableBlock.COPPER_LOSS_PER_BLOCK)), "worse than copper");
        int start = 2;
        helper.onEachTick(() -> {
            if (helper.getTick() >= start && helper.getTick() < start + RUN) {
                entry.receiveEnergy(40, false);
            }
        });
        helper.runAfterDelay(start + RUN + 5, () -> {
            assertDelivered(helper, workbench, 40 * RUN * warm);
            CableReading reading = CableNetworks.reading(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 16)));
            helper.assertTrue(reading.cooling() != null && !reading.cooling().superconducting(), "the run isn't warm");
            String text = reading.describe().getString();
            helper.assertTrue(text.endsWith(" · warm (Cryocoolers below 9.2 K: 0, needed: 1)"), "reading: " + text);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34, timeoutTicks = RUN + 40)
    public static void aCooledRunLosesNothing(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = workbench(helper, new BlockPos(1, 1, 0));
        line(helper, QMBlocks.NIOBIUM_CABLE.get(), 1, 1, 32);
        coldCooler(helper, new BlockPos(0, 1, 16), Direction.EAST);
        IEnergyStorage entry = entry(helper, new BlockPos(1, 1, 32), Direction.SOUTH);
        int start = 2;
        helper.onEachTick(() -> {
            if (helper.getTick() >= start && helper.getTick() < start + RUN) {
                entry.receiveEnergy(40, false);
            }
        });
        helper.runAfterDelay(start + RUN + 5, () -> {
            helper.assertValueEqual(workbench.energy().getEnergyStored(), 40 * RUN, "FE delivered over 32 cold blocks");
            String text = CableNetworks.reading(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 5))).describe().getString();
            helper.assertTrue(text.endsWith("losing 0.0 FE/t (0.0 %) · superconducting (Cryocoolers below 9.2 K: 1, needed: 1)"), "reading: " + text);
            helper.succeed();
        });
    }

    /** The guide's comparison over 256 blocks, one cooler's share: niobium pays for its cooler above about 89 FE/t. */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theGuidesBreakEvenWithCopper(GameTestHelper helper) {
        int blocks = SuperconductingCableBlock.NIOBIUM_BLOCKS_PER_COLD_HEAD;
        double copper = CableLine.transmission(blocks * CableLine.attenuation(CableBlock.COPPER_LOSS_PER_BLOCK));
        helper.assertTrue(Math.abs((1 - copper) - 0.226) < 5e-4, "copper loses over 256 blocks: " + (1 - copper));
        double breakEven = CryocoolerBlockEntity.ENERGY_PER_TICK / (1 - copper);
        helper.assertTrue(Math.round(breakEven) == 89, "break-even: " + breakEven);
        helper.assertTrue(Math.abs(80 * copper - 61.9) < 0.05 && Math.abs(200 * copper - 154.8) < 0.05, "copper delivers " + 80 * copper + ", " + 200 * copper);
        helper.succeed();
    }

    /** 272 touching cables: one cold head keeps 256 blocks cold, so the run is warm until a second one joins. */
    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 120)
    public static void eachCoolerKeeps256BlocksCold(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = workbench(helper, new BlockPos(16, 2, 16));
        for (int x = 0; x <= 16; x++) {
            for (int z = 1; z <= 16; z++) {
                cable(helper, QMBlocks.NIOBIUM_CABLE.get(), new BlockPos(x, 1, z));
            }
        }
        coldCooler(helper, new BlockPos(3, 1, 0), Direction.SOUTH);
        IEnergyStorage entry = entry(helper, new BlockPos(0, 1, 1), Direction.WEST);
        BlockPos probe = helper.absolutePos(new BlockPos(8, 1, 8));
        helper.runAfterDelay(2, () -> {
            CableReading reading = CableNetworks.reading(helper.getLevel(), probe);
            helper.assertTrue(reading.cooling() != null && reading.cooling().blocks() == 272, "run: " + reading.cooling());
            helper.assertTrue(reading.describe().getString().endsWith("warm (Cryocoolers below 9.2 K: 1, needed: 2)"), "reading: " + reading.describe().getString());
        });
        helper.runAfterDelay(3, () -> {
            helper.assertValueEqual(entry.receiveEnergy(40, false), 40, "taken in");
            // Corner to corner: 31 steps, so 32 blocks counted.
            assertDelivered(helper, workbench, 40 * warmTransmission(32));
        });
        helper.runAfterDelay(4, () -> coldCooler(helper, new BlockPos(13, 1, 0), Direction.SOUTH));
        helper.runAfterDelay(4 + LAG, () -> {
            CableReading reading = CableNetworks.reading(helper.getLevel(), probe);
            helper.assertTrue(reading.describe().getString().endsWith("superconducting (Cryocoolers below 9.2 K: 2, needed: 2)"),
                    "reading: " + reading.describe().getString());
            int before = workbench.energy().getEnergyStored();
            helper.assertValueEqual(entry.receiveEnergy(40, false), 40, "taken in");
            helper.assertValueEqual(workbench.energy().getEnergyStored() - before, 40, "FE delivered over a cold run");
            helper.succeed();
        });
    }

    /** From 20 K the cold head reaches 9.2 K after 33.7 s ({@link Cryogenics#CRYOSTAT}); from room temperature, 2 minutes. */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 760)
    public static void aColdHeadReachesTheCriticalTemperatureAlongTheCryostatCurve(GameTestHelper helper) {
        helper.assertTrue(Cryogenics.CRYOSTAT.temperatureAfter(ROOM, ROOM, 1, 115) > CRITICAL
                && Cryogenics.CRYOSTAT.temperatureAfter(ROOM, ROOM, 1, 121) < CRITICAL, "the guide's 2 minutes from room temperature");
        line(helper, QMBlocks.NIOBIUM_CABLE.get(), 1, 0, 2);
        CryocoolerBlockEntity cooler = cooler(helper, new BlockPos(0, 1, 1), Direction.EAST, 20);
        BlockPos probe = helper.absolutePos(new BlockPos(1, 1, 1));
        // 10,000 FE last 500 ticks, and its front takes none from the cable.
        helper.onEachTick(() -> cooler.energy().setEnergy(CryocoolerBlockEntity.CAPACITY));
        // 30 s · ln(16 / 5.2) = 33.7 s = 674 ticks.
        helper.runAfterDelay(640, () -> {
            helper.assertFalse(cooler.hasColdHead(), "cold after 640 ticks at " + cooler.headTemperature() + " K");
            helper.assertFalse(CableNetworks.reading(helper.getLevel(), probe).cooling().superconducting(), "superconducting too soon");
            helper.assertValueEqual(cooler.menuData().get(CryocoolerBlockEntity.DATA_STATUS), CryocoolerBlockEntity.STATUS_COOLING, "status");
            helper.assertValueEqual(cooler.menuData().get(CryocoolerBlockEntity.DATA_LOAD), CryocoolerBlockEntity.LOAD_CABLE, "load");
            double coldest = Cryogenics.CRYOSTAT.temperatureAfter(20, ROOM, 1, 640 / 20.0);
            double warmest = Cryogenics.CRYOSTAT.temperatureAfter(20, ROOM, 1, (640 - LAG) / 20.0);
            double head = cooler.menuData().get(CryocoolerBlockEntity.DATA_TEMPERATURE) / 1000.0;
            helper.assertTrue(head >= coldest - 1e-3 && head <= warmest + 1e-3, "cold head: expected " + coldest + "–" + warmest + " K, got " + head);
            String text = CableNetworks.reading(helper.getLevel(), probe).describe().getString();
            helper.assertTrue(text.endsWith("warm, cooling down (Cryocoolers below 9.2 K: 0, needed: 1)"), "reading: " + text);
        });
        helper.runAfterDelay(674 + LAG, () -> {
            helper.assertTrue(cooler.hasColdHead(), "still warm at " + cooler.headTemperature() + " K");
            helper.assertTrue(CableNetworks.reading(helper.getLevel(), probe).cooling().superconducting(), "the run isn't superconducting");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 260)
    public static void halfPowerCoolsAHeadAsMuchWhicheverTickItArrives(GameTestHelper helper) {
        line(helper, QMBlocks.NIOBIUM_CABLE.get(), 1, 0, 2);
        CryocoolerBlockEntity first = cooler(helper, new BlockPos(0, 1, 1), Direction.EAST, 20);
        CryocoolerBlockEntity second = cooler(helper, new BlockPos(2, 1, 1), Direction.WEST, 20);
        // At 10 FE/t each runs every other tick, the two a tick apart.
        first.energy().setEnergy(0);
        second.energy().setEnergy(10);
        helper.onEachTick(() -> {
            first.energy().receiveEnergy(10, false);
            second.energy().receiveEnergy(10, false);
        });
        helper.runAfterDelay(200, () -> {
            double a = first.headTemperature();
            double b = second.headTemperature();
            double warmest = Cryogenics.CRYOSTAT.temperatureAfter(20, ROOM, 0, 200 / 20.0);
            helper.assertTrue(Math.abs(a - b) < 1, "200 ticks at 10 FE/t, a tick apart: " + a + " K and " + b + " K");
            helper.assertTrue(a < warmest && b < warmest, "the heads didn't cool at all: " + a + " K and " + b + " K");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 120)
    public static void aRunQuenchesSecondsAfterItsCoolerStops(GameTestHelper helper) {
        line(helper, QMBlocks.NIOBIUM_CABLE.get(), 1, 0, 2);
        CryocoolerBlockEntity cooler = coldCooler(helper, new BlockPos(0, 1, 1), Direction.EAST);
        BlockPos probe = helper.absolutePos(new BlockPos(1, 1, 1));
        int stop = 20;
        helper.runAfterDelay(stop, () -> {
            helper.assertTrue(CableNetworks.reading(helper.getLevel(), probe).cooling().superconducting(), "not superconducting while cooled");
            cooler.energy().setEnergy(0);
        });
        // Warming at τ = 120 s from 4 K crosses 9.2 K after 2.2 s = 44 ticks.
        helper.runAfterDelay(stop + 30, () -> {
            helper.assertValueEqual(cooler.menuData().get(CryocoolerBlockEntity.DATA_STATUS), CryocoolerBlockEntity.STATUS_STOPPED, "status");
            helper.assertTrue(CableNetworks.reading(helper.getLevel(), probe).cooling().superconducting(), "quenched within 1.5 s");
        });
        helper.runAfterDelay(stop + 44 + LAG, () -> {
            helper.assertFalse(CableNetworks.reading(helper.getLevel(), probe).cooling().superconducting(), "still superconducting 2.8 s after the stop");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 40)
    public static void breakingACoolerWarmsTheRunAtOnce(GameTestHelper helper) {
        line(helper, QMBlocks.NIOBIUM_CABLE.get(), 1, 0, 2);
        coldCooler(helper, new BlockPos(0, 1, 1), Direction.EAST);
        BlockPos probe = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(CableNetworks.reading(helper.getLevel(), probe).cooling().superconducting(), "not superconducting while cooled");
            helper.setBlock(new BlockPos(0, 1, 1), Blocks.AIR);
            helper.assertFalse(CableNetworks.reading(helper.getLevel(), probe).cooling().superconducting(), "superconducting without its cooler");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 40)
    public static void aCoolerCoolsOnlyTheRunAtItsColdHead(GameTestHelper helper) {
        cable(helper, QMBlocks.NIOBIUM_CABLE.get(), new BlockPos(0, 1, 1));
        cable(helper, QMBlocks.NIOBIUM_CABLE.get(), new BlockPos(2, 1, 1));
        coldCooler(helper, new BlockPos(1, 1, 1), Direction.EAST);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(CableNetworks.reading(helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 1))).cooling().superconducting(),
                    "the run at the cold head is warm");
            helper.assertFalse(CableNetworks.reading(helper.getLevel(), helper.absolutePos(new BlockPos(0, 1, 1))).cooling().superconducting(),
                    "the run behind the cooler is superconducting");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34, timeoutTicks = RUN + 40)
    public static void aMixedLineLosesOnlyInItsCopper(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = workbench(helper, new BlockPos(1, 1, 0));
        line(helper, QMBlocks.COPPER_CABLE.get(), 1, 1, 16);
        line(helper, QMBlocks.NIOBIUM_CABLE.get(), 1, 17, 32);
        coldCooler(helper, new BlockPos(0, 1, 24), Direction.EAST);
        IEnergyStorage entry = entry(helper, new BlockPos(1, 1, 32), Direction.SOUTH);
        int start = 2;
        helper.onEachTick(() -> {
            if (helper.getTick() >= start && helper.getTick() < start + RUN) {
                entry.receiveEnergy(40, false);
            }
        });
        helper.runAfterDelay(start + RUN + 5, () -> {
            CableReading reading = CableNetworks.reading(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 20)));
            helper.assertTrue(reading.cooling() != null && reading.cooling().blocks() == 16 && reading.cooling().superconducting(), "run: " + reading.cooling());
            helper.assertTrue(CableNetworks.reading(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 5))).cooling() == null, "copper has a run");
            assertDelivered(helper, workbench, 40 * RUN * CableLine.transmission(16 * CableLine.attenuation(CableBlock.COPPER_LOSS_PER_BLOCK)));
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aNiobiumNetworkTakesInUpTo1000FEPerTick(GameTestHelper helper) {
        line(helper, QMBlocks.NIOBIUM_CABLE.get(), 1, 1, 8);
        for (int z = 1; z <= 8; z++) {
            workbench(helper, new BlockPos(2, 1, z));
        }
        // Placing the workbenches changed the cables' connections.
        line(helper, QMBlocks.NIOBIUM_CABLE.get(), 1, 1, 8);
        helper.runAfterDelay(1, () -> {
            IEnergyStorage entry = entry(helper, new BlockPos(1, 1, 8), Direction.SOUTH);
            helper.assertValueEqual(entry.receiveEnergy(5000, true), SuperconductingCableBlock.NIOBIUM_RATING, "niobium rating");
            cable(helper, QMBlocks.COPPER_CABLE.get(), new BlockPos(1, 1, 1));
            helper.assertValueEqual(entry.receiveEnergy(5000, true), CableBlock.COPPER_RATING, "with one copper cable");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aCoolerPlacedAgainstANiobiumCableTurnsItsColdHeadOntoIt(GameTestHelper helper) {
        cable(helper, QMBlocks.NIOBIUM_CABLE.get(), new BlockPos(1, 1, 1));
        ServerLevel level = helper.getLevel();
        BlockPos cablePos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (Direction face : Direction.Plane.HORIZONTAL) {
            helper.assertValueEqual(placeAgainst(level, cablePos, face).getValue(MachineBlock.FACING), face.getOpposite(), "facing on the " + face + " face");
        }
        // Copper has no critical temperature: a cooler against it faces the placer and finds nothing to cool.
        cable(helper, QMBlocks.COPPER_CABLE.get(), new BlockPos(1, 1, 1));
        helper.assertValueEqual(placeAgainst(level, cablePos, Direction.EAST).getValue(MachineBlock.FACING), Direction.SOUTH, "facing against copper");
        CryocoolerBlockEntity cooler = cooler(helper, new BlockPos(0, 1, 1), Direction.EAST, Double.NaN);
        helper.runAfterDelay(3, () -> {
            helper.assertValueEqual(cooler.menuData().get(CryocoolerBlockEntity.DATA_STATUS), CryocoolerBlockEntity.STATUS_NO_LOAD, "status on copper");
            helper.assertValueEqual(cooler.energy().getEnergyStored(), CryocoolerBlockEntity.CAPACITY, "FE spent on copper");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 40)
    public static void theColdHeadIsSavedAndForgottenWithoutACable(GameTestHelper helper) {
        line(helper, QMBlocks.NIOBIUM_CABLE.get(), 1, 0, 2);
        CryocoolerBlockEntity cooler = coldCooler(helper, new BlockPos(0, 1, 1), Direction.EAST);
        helper.runAfterDelay(5, () -> {
            CompoundTag saved = cooler.saveWithoutMetadata(helper.getLevel().registryAccess());
            helper.assertTrue(saved.contains("head_temperature") && saved.getDouble("head_temperature") < 4.01, "saved: " + saved);
            helper.setBlock(new BlockPos(1, 1, 1), Blocks.AIR);
        });
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(Double.isNaN(cooler.headTemperature()), "head kept without a cable: " + cooler.headTemperature());
            helper.assertFalse(cooler.saveWithoutMetadata(helper.getLevel().registryAccess()).contains("head_temperature"), "head saved without a cable");
            helper.assertValueEqual(cooler.menuData().get(CryocoolerBlockEntity.DATA_LOAD), CryocoolerBlockEntity.LOAD_NONE, "load");
            helper.succeed();
        });
    }

    private static double warmTransmission(int blocks) {
        return CableLine.transmission(blocks * CableLine.attenuation(SuperconductingCableBlock.NIOBIUM_WARM_LOSS_PER_BLOCK));
    }

    private static CryocoolerBlockEntity coldCooler(GameTestHelper helper, BlockPos pos, Direction facing) {
        return cooler(helper, pos, facing, Cryogenics.BASE_TEMPERATURE);
    }

    /** Its front takes no power; a NaN {@code headTemperature} loads no cold head. */
    private static CryocoolerBlockEntity cooler(GameTestHelper helper, BlockPos pos, Direction facing, double headTemperature) {
        helper.setBlock(pos, QMBlocks.CRYOCOOLER.get().defaultBlockState().setValue(MachineBlock.FACING, facing));
        CryocoolerBlockEntity cooler = helper.getBlockEntity(pos);
        if (!Double.isNaN(headTemperature)) {
            CompoundTag saved = cooler.saveWithoutMetadata(helper.getLevel().registryAccess());
            saved.putDouble("head_temperature", headTemperature);
            cooler.loadWithComponents(saved, helper.getLevel().registryAccess());
        }
        cooler.energy().setEnergy(CryocoolerBlockEntity.CAPACITY);
        cooler.sideConfig().setMode(SideConfig.Type.ENERGY, RelativeSide.FRONT, SideMode.NONE);
        return cooler;
    }

    private static LaboratoryWorkbenchBlockEntity workbench(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, QMBlocks.LABORATORY_WORKBENCH.get());
        return helper.getBlockEntity(pos);
    }

    private static void line(GameTestHelper helper, Block block, int x, int z0, int z1) {
        for (int z = z0; z <= z1; z++) {
            cable(helper, block, new BlockPos(x, 1, z));
        }
    }

    private static void cable(GameTestHelper helper, Block block, BlockPos pos) {
        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(pos);
        level.setBlock(absolute, Block.updateFromNeighbourShapes(block.defaultBlockState(), level, absolute), Block.UPDATE_ALL);
    }

    private static IEnergyStorage entry(GameTestHelper helper, BlockPos cable, Direction side) {
        IEnergyStorage storage = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(cable), side);
        if (storage == null) {
            throw new IllegalStateException("no FE capability on the cable at " + cable);
        }
        return storage;
    }

    private static BlockState placeAgainst(ServerLevel level, BlockPos target, Direction face) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(target).relative(face, 0.5), face, target, false);
        BlockPlaceContext context = new BlockPlaceContext(level, null, InteractionHand.MAIN_HAND, QMItems.CRYOCOOLER.toStack(), hit);
        return QMBlocks.CRYOCOOLER.get().getStateForPlacement(context);
    }

    private static void assertDelivered(GameTestHelper helper, LaboratoryWorkbenchBlockEntity workbench, double exact) {
        int stored = workbench.energy().getEnergyStored();
        helper.assertTrue(Math.abs(stored - exact) < 1 + 1e-6, "delivered " + stored + " FE, expected " + exact);
    }
}
