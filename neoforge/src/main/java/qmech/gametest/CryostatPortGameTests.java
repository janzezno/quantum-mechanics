package qmech.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import qmech.QuantumMechanics;
import qmech.common.environment.DilutionRefrigeratorBlockEntity;
import qmech.common.environment.DilutionRefrigeratorMenu;
import qmech.common.qubit.QubitState;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.physics.quantum.BlochVector;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class CryostatPortGameTests {

    private static final BlockPos CORE = new BlockPos(8, 2, 8);
    private static final int LAG = DilutionRefrigeratorBlockEntity.FORMATION_INTERVAL + 2;

    private CryostatPortGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aPortPassesPowerAndCellsOnlyWhileTheRefrigeratorIsFormed(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = DilutionRefrigeratorGameTests.build(helper, CORE, Direction.NORTH);
        fridge.energy().setEnergy(0);
        BlockPos port = CORE.above();
        helper.setBlock(port, QMBlocks.CRYOSTAT_PORT.get());
        helper.setBlock(CORE, Blocks.TORCH);
        helper.runAfterDelay(LAG, () -> {
            helper.assertTrue(energy(helper, port) == null && items(helper, port) == null, "an unformed refrigerator's port offers nothing");
            helper.setBlock(CORE, Blocks.AIR);
            helper.runAfterDelay(LAG, () -> {
                IEnergyStorage energy = energy(helper, port);
                IItemHandler items = items(helper, port);
                helper.assertTrue(energy != null && items != null, "a formed refrigerator's port offers FE and cells");
                helper.assertValueEqual(energy.receiveEnergy(400, false), 400, "FE received");
                helper.assertValueEqual(fridge.energy().getEnergyStored(), 400, "FE in the controller");
                helper.assertValueEqual(energy.extractEnergy(100, false), 0, "a port gives no FE back");
                ItemStack rest = items.insertItem(0, cell(helper), false);
                helper.assertTrue(rest.isEmpty() && fridge.inventory().getStackInSlot(0).is(QMItems.QUBIT_CELL.get()), "a cell goes into the controller");
                helper.assertTrue(items.insertItem(1, QMItems.QUBIT_CELL.toStack(), true).getCount() == 1, "a blank cell stays out, as at the front");

                helper.setBlock(CORE.east().above(), Blocks.AIR);
                helper.runAfterDelay(LAG, () -> {
                    helper.assertTrue(energy(helper, port) == null && items(helper, port) == null, "a broken casing turns the port off");
                    helper.assertValueEqual(energy.receiveEnergy(400, false), 0, "a handler kept from before takes nothing either");
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 100)
    public static void aHopperUnderAPortTakesTheCellsOut(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = DilutionRefrigeratorGameTests.build(helper, CORE, Direction.NORTH);
        BlockPos port = CORE.below().east();
        helper.setBlock(port, QMBlocks.CRYOSTAT_PORT.get());
        helper.setBlock(port.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        fridge.inventory().setStackInSlot(0, cell(helper));
        helper.succeedWhen(() -> {
            HopperBlockEntity hopper = helper.getBlockEntity(port.below());
            helper.assertTrue(hopper.getItem(0).is(QMItems.QUBIT_CELL.get()), "the hopper holds the cell");
            helper.assertTrue(fridge.inventory().getStackInSlot(0).isEmpty(), "the controller gave it up");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aCableBesideAPortConnectsOnceTheRefrigeratorForms(GameTestHelper helper) {
        DilutionRefrigeratorGameTests.build(helper, CORE, Direction.NORTH);
        BlockPos port = CORE.west();
        helper.setBlock(port, QMBlocks.CRYOSTAT_PORT.get());
        helper.setBlock(CORE, Blocks.TORCH);
        BlockPos cable = port.west();
        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(cable);
        level.setBlock(absolute, Block.updateFromNeighbourShapes(QMBlocks.COPPER_CABLE.get().defaultBlockState(), level, absolute), Block.UPDATE_ALL);
        helper.runAfterDelay(LAG, () -> {
            helper.assertTrue(!connectsEast(helper, cable), "no connection to an unformed refrigerator's port");
            helper.setBlock(CORE, Blocks.AIR);
            helper.runAfterDelay(LAG, () -> {
                helper.assertTrue(connectsEast(helper, cable), "the cable connects once it forms");
                helper.setBlock(CORE, Blocks.TORCH);
                helper.runAfterDelay(LAG, () -> {
                    helper.assertTrue(!connectsEast(helper, cable), "and lets go when it breaks");
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void anyPartOpensTheControllersPanel(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = DilutionRefrigeratorGameTests.build(helper, CORE, Direction.SOUTH);
        helper.setBlock(CORE.above(), QMBlocks.CRYOSTAT_PORT.get());
        helper.setBlock(CORE, Blocks.TORCH);
        helper.setBlock(CORE.east(4), QMBlocks.CRYOSTAT_CASING.get());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(helper.absoluteVec(Vec3.atCenterOf(CORE.south(2))));
        for (BlockPos part : new BlockPos[] {CORE.above().east(), CORE.below().west(), CORE.south().below(), CORE.above(), CORE.north()}) {
            player.closeContainer();
            use(helper, player, part);
            helper.assertTrue(player.containerMenu instanceof DilutionRefrigeratorMenu menu && menu.stillValid(player),
                    "the panel opens from " + part + ", formed or not");
        }
        player.closeContainer();
        use(helper, player, CORE.east(4));
        helper.assertTrue(player.containerMenu instanceof InventoryMenu, "a lone casing opens nothing");
        helper.assertTrue(!fridge.isFormed(), "the blocked core kept it unformed");
        helper.succeed();
    }

    private static void use(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        BlockPos absolute = helper.absolutePos(pos);
        BlockState state = helper.getLevel().getBlockState(absolute);
        state.useWithoutItem(helper.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
    }

    private static boolean connectsEast(GameTestHelper helper, BlockPos cable) {
        return helper.getBlockState(cable).getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(Direction.EAST));
    }

    private static ItemStack cell(GameTestHelper helper) {
        ItemStack cell = QMItems.QUBIT_CELL.toStack();
        cell.set(QMDataComponents.QUBIT_STATE, QubitState.prepared(new BlochVector(0, 0, 1), helper.getLevel().getGameTime()));
        return cell;
    }

    private static IEnergyStorage energy(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(pos), Direction.UP);
    }

    private static IItemHandler items(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
    }
}
