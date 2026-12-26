package qmech.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.energy.BasicGeneratorBlockEntity;
import qmech.common.energy.cable.CableBlock;
import qmech.common.energy.cable.CableNetworks;
import qmech.common.energy.cable.CableReading;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.machine.RelativeSide;
import qmech.common.machine.SideConfig;
import qmech.common.machine.SideMode;
import qmech.common.registries.QMBlocks;
import qmech.physics.electric.CableLine;

/**
 * An idle Laboratory Workbench is the receiver: it takes up to 200 FE per tick and spends none. Most tests push FE into
 * a cable's capability by hand, as a generator would, so the amount sent is exact.
 */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class CableGameTests {

    private static final int RUN = 100;

    private CableGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34, timeoutTicks = RUN + 40)
    public static void thirtyTwoBlocksDeliverTheGuidesShare(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = workbench(helper, new BlockPos(1, 1, 0));
        line(helper, 1, 1, 1, 32);
        IEnergyStorage entry = entry(helper, new BlockPos(1, 1, 32), Direction.SOUTH);
        double transmission = transmission(32);
        int[] taken = new int[1];
        int start = 2;
        helper.onEachTick(() -> {
            if (helper.getTick() >= start && helper.getTick() < start + RUN) {
                taken[0] += entry.receiveEnergy(40, false);
            }
        });
        helper.runAfterDelay(start + 60, () -> {
            CableReading reading = CableNetworks.reading(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 16)));
            helper.assertValueEqual(reading.cables(), 32, "cables in the reading");
            helper.assertValueEqual(reading.connected(), 1, "blocks connected");
            helper.assertTrue(reading.flow() != null, "a reading after a full second");
            helper.assertTrue(Math.abs(reading.flow().carried() - 40) < 1e-9, "carried " + reading.flow().carried());
            helper.assertTrue(Math.abs(reading.flow().lost() - 40 * (1 - transmission)) < 1e-6, "lost " + reading.flow().lost());
            String text = reading.describe().getString();
            helper.assertTrue(text.contains("carrying 40.0 of 200 FE/t") && text.contains("losing 1.3 FE/t (3.2 %)"), "reading: " + text);
        });
        helper.runAfterDelay(start + RUN + 5, () -> {
            helper.assertValueEqual(taken[0], 40 * RUN, "FE taken in");
            // The guide: 32 blocks deliver 96.8 %, so 40 FE/t arrives as 38.7.
            helper.assertTrue(Math.abs(40 * transmission - 38.7) < 0.05, "40 FE/t over 32 blocks: " + 40 * transmission);
            assertDelivered(helper, workbench, 40 * RUN * transmission);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34, timeoutTicks = RUN + 40)
    public static void theShareLostDoesNotDependOnTheLoad(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity light = workbench(helper, new BlockPos(0, 1, 0));
        LaboratoryWorkbenchBlockEntity heavy = workbench(helper, new BlockPos(2, 1, 0));
        line(helper, 0, 1, 1, 32);
        line(helper, 2, 1, 1, 32);
        IEnergyStorage lightEntry = entry(helper, new BlockPos(0, 1, 32), Direction.SOUTH);
        IEnergyStorage heavyEntry = entry(helper, new BlockPos(2, 1, 32), Direction.SOUTH);
        int start = 2;
        int heavyTicks = RUN / 2;
        helper.onEachTick(() -> {
            if (helper.getTick() >= start && helper.getTick() < start + RUN) {
                lightEntry.receiveEnergy(4, false);
            }
            if (helper.getTick() >= start && helper.getTick() < start + heavyTicks) {
                heavyEntry.receiveEnergy(200, false);
            }
        });
        helper.runAfterDelay(start + RUN + 5, () -> {
            double transmission = transmission(32);
            assertDelivered(helper, light, 4 * RUN * transmission);
            assertDelivered(helper, heavy, 200 * heavyTicks * transmission);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34, timeoutTicks = RUN + 40)
    public static void aNearerMachineGetsAnEvenShareAndLosesLess(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity near = workbench(helper, new BlockPos(1, 1, 0));
        LaboratoryWorkbenchBlockEntity far = workbench(helper, new BlockPos(1, 1, 33));
        line(helper, 1, 1, 1, 32);
        IEnergyStorage entry = entry(helper, new BlockPos(1, 1, 1), Direction.EAST);
        int start = 2;
        helper.onEachTick(() -> {
            if (helper.getTick() >= start && helper.getTick() < start + RUN) {
                entry.receiveEnergy(40, false);
            }
        });
        helper.runAfterDelay(start + RUN + 5, () -> {
            assertDelivered(helper, near, 20 * RUN * transmission(1));
            assertDelivered(helper, far, 20 * RUN * transmission(32));
            helper.assertTrue(near.energy().getEnergyStored() > far.energy().getEnergyStored(), "the nearer machine loses less");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 60)
    public static void whatANearlyFullMachineCantTakeGoesToTheOthers(GameTestHelper helper) {
        BlockPos center = new BlockPos(1, 1, 1);
        LaboratoryWorkbenchBlockEntity full = workbench(helper, center.west());
        LaboratoryWorkbenchBlockEntity empty = workbench(helper, center.east());
        cable(helper, center);
        full.energy().setEnergy(LaboratoryWorkbenchBlockEntity.CAPACITY - 10);
        IEnergyStorage entry = entry(helper, center, Direction.UP);
        int[] taken = new int[1];
        int start = 2;
        int ticks = 20;
        helper.onEachTick(() -> {
            if (helper.getTick() >= start && helper.getTick() < start + ticks) {
                taken[0] += entry.receiveEnergy(40, false);
            }
        });
        helper.runAfterDelay(start + ticks + 2, () -> {
            helper.assertValueEqual(full.energy().getEnergyStored(), LaboratoryWorkbenchBlockEntity.CAPACITY, "the nearly full machine fills up");
            double transmission = transmission(1);
            // Everything taken arrives but for the cable's share and less than a unit owed to each machine.
            double arrived = full.energy().getEnergyStored() - (LaboratoryWorkbenchBlockEntity.CAPACITY - 10) + empty.energy().getEnergyStored();
            helper.assertTrue(Math.abs(arrived - taken[0] * transmission) < 2, "arrived " + arrived + " of " + taken[0] + " taken");
            helper.assertTrue(taken[0] > 40 * ticks - 15, "the empty machine takes the rest: " + taken[0] + " taken");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aNetworkTakesInAtMostItsRatingPerTick(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = workbench(helper, new BlockPos(1, 1, 0));
        line(helper, 1, 1, 1, 2);
        IEnergyStorage first = entry(helper, new BlockPos(1, 1, 2), Direction.SOUTH);
        IEnergyStorage second = entry(helper, new BlockPos(1, 1, 1), Direction.EAST);
        helper.runAfterDelay(2, () -> {
            helper.assertValueEqual(first.receiveEnergy(500, true), CableBlock.COPPER_RATING, "simulated");
            helper.assertValueEqual(workbench.energy().getEnergyStored(), 0, "FE after a simulation");
            helper.assertValueEqual(first.receiveEnergy(150, false), 150, "first push");
            helper.assertValueEqual(second.receiveEnergy(150, false), CableBlock.COPPER_RATING - 150, "second push, the same tick, another cable");
            helper.assertValueEqual(first.receiveEnergy(150, false), 0, "third push, the same tick");
        });
        helper.runAfterDelay(3, () -> {
            helper.assertValueEqual(first.receiveEnergy(500, false), CableBlock.COPPER_RATING, "next tick");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void nothingGoesBackToTheFaceThatPushedIt(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = workbench(helper, new BlockPos(1, 1, 0));
        line(helper, 1, 1, 1, 1);
        helper.runAfterDelay(2, () -> {
            helper.assertValueEqual(entry(helper, new BlockPos(1, 1, 1), Direction.NORTH).receiveEnergy(40, false), 0, "from the workbench's side");
            helper.assertValueEqual(entry(helper, new BlockPos(1, 1, 1), Direction.SOUTH).receiveEnergy(40, false), 40, "from the other side");
            helper.assertValueEqual(workbench.energy().getEnergyStored(), 39, "39.96 FE arrive, the fraction owed");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void cablesConnectToCablesAndToFacesThatTakePower(GameTestHelper helper) {
        BlockPos center = new BlockPos(1, 1, 1);
        LaboratoryWorkbenchBlockEntity workbench = workbench(helper, center.north());
        helper.setBlock(center.east(), Blocks.STONE);
        cable(helper, center);
        cable(helper, center.south());
        helper.assertBlockProperty(center, PipeBlock.NORTH, true);
        helper.assertBlockProperty(center, PipeBlock.SOUTH, true);
        helper.assertBlockProperty(center, PipeBlock.EAST, false);
        helper.assertBlockProperty(center, PipeBlock.WEST, false);
        helper.assertBlockProperty(center, PipeBlock.UP, false);
        helper.assertBlockProperty(center.south(), PipeBlock.NORTH, true);
        // The cable is behind the workbench, which faces north.
        workbench.sideConfig().setMode(SideConfig.Type.ENERGY, RelativeSide.BACK, SideMode.NONE);
        helper.assertBlockProperty(center, PipeBlock.NORTH, false);
        helper.runAfterDelay(1, () -> {
            helper.assertValueEqual(entry(helper, center.south(), Direction.SOUTH).receiveEnergy(40, false), 0, "into a face set to Off");
            workbench.sideConfig().setMode(SideConfig.Type.ENERGY, RelativeSide.BACK, SideMode.INPUT);
            helper.assertBlockProperty(center, PipeBlock.NORTH, true);
            helper.assertValueEqual(entry(helper, center.south(), Direction.SOUTH).receiveEnergy(40, false), 40, "after the face is set to In");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void breakingACableSplitsTheNetwork(GameTestHelper helper) {
        workbench(helper, new BlockPos(1, 1, 0));
        line(helper, 1, 1, 1, 5);
        BlockPos gap = new BlockPos(1, 1, 3);
        helper.runAfterDelay(1, () -> {
            helper.assertValueEqual(entry(helper, new BlockPos(1, 1, 5), Direction.SOUTH).receiveEnergy(40, false), 40, "whole line");
            helper.getLevel().destroyBlock(helper.absolutePos(gap), true);
            helper.assertValueEqual(entry(helper, new BlockPos(1, 1, 5), Direction.SOUTH).receiveEnergy(40, false), 0, "cut off");
            CableReading cutOff = CableNetworks.reading(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 5)));
            CableReading fed = CableNetworks.reading(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)));
            helper.assertValueEqual(cutOff.cables(), 2, "cables past the gap");
            helper.assertValueEqual(cutOff.connected(), 0, "blocks connected past the gap");
            helper.assertValueEqual(fed.cables(), 2, "cables before the gap");
            helper.assertValueEqual(fed.connected(), 1, "blocks connected before the gap");
            helper.assertValueEqual(CableNetworks.reading(helper.getLevel(), helper.absolutePos(gap)), CableReading.NONE, "no cable, no reading");
            cable(helper, gap);
            helper.assertValueEqual(entry(helper, new BlockPos(1, 1, 5), Direction.SOUTH).receiveEnergy(40, false), 40, "mended");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aMachineSetInPlaceOfACableJoinsBothHalves(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity end = workbench(helper, new BlockPos(1, 1, 0));
        line(helper, 1, 1, 1, 5);
        BlockPos middle = new BlockPos(1, 1, 3);
        helper.runAfterDelay(1, () -> {
            helper.assertValueEqual(entry(helper, new BlockPos(1, 1, 5), Direction.SOUTH).receiveEnergy(40, false), 40, "whole line");
            int before = end.energy().getEnergyStored();
            // Its neighbours keep their connections, since a workbench takes FE on every face, so only the removed
            // cable itself can tell the network.
            LaboratoryWorkbenchBlockEntity middleBench = workbench(helper, middle);
            helper.assertBlockProperty(new BlockPos(1, 1, 4), PipeBlock.NORTH, true);
            helper.assertValueEqual(entry(helper, new BlockPos(1, 1, 5), Direction.SOUTH).receiveEnergy(40, false), 40, "into the far half");
            helper.assertValueEqual(end.energy().getEnergyStored(), before, "FE past the machine that replaced the cable");
            helper.assertTrue(middleBench.energy().getEnergyStored() > 0, "the new machine gets the far half's FE");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 80)
    public static void theFirstReadingWaitsForAWholeWindow(GameTestHelper helper) {
        workbench(helper, new BlockPos(1, 1, 0));
        line(helper, 1, 1, 1, 2);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 2));
        IEnergyStorage entry = entry(helper, new BlockPos(1, 1, 2), Direction.SOUTH);
        long[] firstWhole = {-1};
        helper.onEachTick(() -> {
            long now = helper.getLevel().getGameTime();
            entry.receiveEnergy(40, false);
            if (firstWhole[0] < 0) {
                // The network was built part way through this window; the next one is its first whole window.
                firstWhole[0] = (Math.floorDiv(now, 20) + 1) * 20;
            } else if (now == firstWhole[0]) {
                CableReading.Flow flow = CableNetworks.reading(helper.getLevel(), pos).flow();
                helper.assertTrue(flow == null, "a reading from the part window: " + flow);
            } else if (now == firstWhole[0] + 20) {
                CableReading.Flow flow = CableNetworks.reading(helper.getLevel(), pos).flow();
                helper.assertTrue(flow != null && Math.abs(flow.carried() - 40) < 1e-9, "the first whole window: " + flow);
                helper.succeed();
            }
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34, timeoutTicks = 200)
    public static void aBasicGeneratorPowersAWorkbenchThroughCable(GameTestHelper helper) {
        // A generator facing north pushes out of its back, into the first cable.
        helper.setBlock(new BlockPos(1, 1, 0), QMBlocks.BASIC_GENERATOR.get());
        BasicGeneratorBlockEntity generator = helper.getBlockEntity(new BlockPos(1, 1, 0));
        generator.inventory().setStackInSlot(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL, 4));
        line(helper, 1, 1, 1, 8);
        LaboratoryWorkbenchBlockEntity workbench = workbench(helper, new BlockPos(1, 1, 9));
        int[] before = new int[1];
        helper.runAfterDelay(20, () -> before[0] = workbench.energy().getEnergyStored());
        helper.runAfterDelay(20 + RUN, () -> {
            double expected = BasicGeneratorBlockEntity.GENERATION * RUN * transmission(8);
            int gained = workbench.energy().getEnergyStored() - before[0];
            helper.assertTrue(Math.abs(gained - expected) <= 2, "gained " + gained + " FE, expected " + expected);
            helper.assertValueEqual(generator.energy().getEnergyStored(), 0, "the generator keeps nothing");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aReadingSaysWhenItIsIdleOrStillMeasuring(GameTestHelper helper) {
        workbench(helper, new BlockPos(1, 1, 0));
        line(helper, 1, 1, 1, 2);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 2));
        Component first = CableNetworks.reading(helper.getLevel(), pos).describe();
        helper.assertTrue(first.getString().equals("2 cables, 1 connected · measuring…"), "new network: " + first.getString());
        helper.runAfterDelay(45, () -> {
            String idle = CableNetworks.reading(helper.getLevel(), pos).describe().getString();
            helper.assertTrue(idle.equals("2 cables, 1 connected · idle"), "after a quiet second: " + idle);
            helper.succeed();
        });
    }

    private static LaboratoryWorkbenchBlockEntity workbench(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, QMBlocks.LABORATORY_WORKBENCH.get());
        return helper.getBlockEntity(pos);
    }

    /** Placed as a player would, so each cable looks at its neighbours. */
    private static void line(GameTestHelper helper, int x, int y, int z0, int z1) {
        for (int z = z0; z <= z1; z++) {
            cable(helper, new BlockPos(x, y, z));
        }
    }

    private static void cable(GameTestHelper helper, BlockPos pos) {
        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(pos);
        level.setBlock(absolute, Block.updateFromNeighbourShapes(QMBlocks.COPPER_CABLE.get().defaultBlockState(), level, absolute), Block.UPDATE_ALL);
    }

    private static IEnergyStorage entry(GameTestHelper helper, BlockPos cable, Direction side) {
        IEnergyStorage storage = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(cable), side);
        if (storage == null) {
            throw new IllegalStateException("no FE capability on the cable at " + cable);
        }
        return storage;
    }

    private static double transmission(int blocks) {
        return CableLine.transmission(blocks * CableLine.attenuation(CableBlock.COPPER_LOSS_PER_BLOCK));
    }

    /**
     * FE arrives in whole units, with the fraction owed carried to the next delivery, so a run delivers the exact sum
     * rounded down.
     */
    private static void assertDelivered(GameTestHelper helper, LaboratoryWorkbenchBlockEntity workbench, double exact) {
        int stored = workbench.energy().getEnergyStored();
        helper.assertTrue(Math.abs(stored - exact) < 1 + 1e-6, "delivered " + stored + " FE, expected " + exact);
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theLastUnitArrivesThroughALossyCable(GameTestHelper helper) {
        BlockPos center = new BlockPos(1, 1, 1);
        LaboratoryWorkbenchBlockEntity bench = workbench(helper, center.north());
        cable(helper, center);
        bench.energy().setEnergy(LaboratoryWorkbenchBlockEntity.CAPACITY - 1);
        IEnergyStorage source = entry(helper, center, Direction.UP);
        helper.onEachTick(() -> source.receiveEnergy(40, false));
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(bench.energy().room(), 0, "room left after 20 offers");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aBlockOnTwoFacesTakesOnlyWhatItHasRoomFor(GameTestHelper helper) {
        BlockPos center = new BlockPos(1, 1, 1);
        LaboratoryWorkbenchBlockEntity bench = workbench(helper, center);
        cable(helper, center.north());
        cable(helper, center.north().east());
        cable(helper, center.east());
        bench.energy().setEnergy(LaboratoryWorkbenchBlockEntity.CAPACITY - 10);
        IEnergyStorage entry = entry(helper, center.north().east(), Direction.UP);
        helper.runAfterDelay(2, () -> {
            // 10 FE of room, plus the copper's loss on the way.
            int received = entry.receiveEnergy(40, false);
            helper.assertTrue(received <= 11, received + " FE taken for 10 FE of room behind two faces, " + bench.energy().room() + " FE of room left");
            helper.succeed();
        });
    }
}
