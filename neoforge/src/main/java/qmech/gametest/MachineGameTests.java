package qmech.gametest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import qmech.QuantumMechanics;
import qmech.common.QMLang;
import qmech.common.energy.BasicGeneratorBlockEntity;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.RedstoneControl;
import qmech.common.network.MenuActionPayload;
import qmech.common.network.SetRedstoneControlPayload;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMItems;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class MachineGameTests {

    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    private static final BlockPos WEST = new BlockPos(0, 1, 1);
    /** The first main-inventory slot of a player's inventory; slots 0 to 8 are the hotbar. */
    private static final int PLAYER_MAIN_FIRST = 9;

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void basicGeneratorBurnsFuelIntoEnergy(GameTestHelper helper) {
        BasicGeneratorBlockEntity generator = placeGenerator(helper, CENTER);
        generator.inventory().insertItem(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL, 2), false);

        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(generator.inventory().getStackInSlot(BasicGeneratorBlockEntity.FUEL_SLOT).getCount(), 1, "coal left");
            int burnt = 1600 - generator.burnTime();
            helper.assertTrue(burnt >= 15, "only " + burnt + " ticks of coal burnt in 20 ticks");
            helper.assertValueEqual(generator.energy().getEnergyStored(), burnt * BasicGeneratorBlockEntity.GENERATION, "energy from " + burnt + " burnt ticks");
            helper.assertBlockProperty(CENTER, MachineBlock.ACTIVE, true);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void basicGeneratorKeepsItsFuelWhileFull(GameTestHelper helper) {
        BasicGeneratorBlockEntity generator = placeGenerator(helper, CENTER);
        // One FE short of room for a tick's output.
        generator.energy().setEnergy(BasicGeneratorBlockEntity.CAPACITY - BasicGeneratorBlockEntity.GENERATION + 1);
        generator.inventory().insertItem(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL), false);

        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(generator.inventory().getStackInSlot(BasicGeneratorBlockEntity.FUEL_SLOT).getCount(), 1, "coal left");
            helper.assertValueEqual(generator.burnTime(), 0, "burn time");
            helper.assertBlockProperty(CENTER, MachineBlock.ACTIVE, false);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void basicGeneratorPowersAnAdjacentMachine(GameTestHelper helper) {
        BasicGeneratorBlockEntity generator = placeGenerator(helper, WEST);
        LaboratoryWorkbenchBlockEntity workbench = placeWorkbench(helper, CENTER);
        generator.inventory().insertItem(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL), false);

        helper.succeedWhen(() -> {
            int received = workbench.energy().getEnergyStored();
            helper.assertTrue(received >= 1_000, "the workbench has only " + received + " FE");
            // Energy is conserved: everything the fuel produced is in one of the two buffers.
            int produced = (1600 - generator.burnTime()) * BasicGeneratorBlockEntity.GENERATION;
            helper.assertValueEqual(generator.energy().getEnergyStored() + received, produced, "FE in both buffers");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void basicGeneratorPowersASiliconCraft(GameTestHelper helper) {
        BasicGeneratorBlockEntity generator = placeGenerator(helper, WEST);
        LaboratoryWorkbenchBlockEntity workbench = placeWorkbench(helper, CENTER);
        generator.inventory().insertItem(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL), false);
        workbench.inventory().setStackInSlot(0, new ItemStack(Items.SAND, 2));
        workbench.inventory().setStackInSlot(1, new ItemStack(Items.CHARCOAL));

        helper.succeedWhen(() -> {
            ItemStack output = workbench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT);
            helper.assertTrue(output.is(QMItems.SILICON.get()) && output.getCount() == 1, "output is " + output);
            helper.assertTrue(workbench.inventory().getStackInSlot(0).isEmpty() && workbench.inventory().getStackInSlot(1).isEmpty(),
                    "the ingredients were not consumed");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void laboratoryWorkbenchSurvivesSaveAndLoad(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = placeWorkbench(helper, CENTER);
        UUID owner = UUID.randomUUID();
        workbench.setOwner(owner);
        workbench.setRedstoneControl(RedstoneControl.LOW);
        workbench.energy().setEnergy(10_000);
        workbench.inventory().setStackInSlot(0, new ItemStack(Items.SAND, 5));
        workbench.inventory().setStackInSlot(4, new ItemStack(Items.COAL, 3));

        helper.runAfterDelay(100, () -> {
            int progress = workbench.progress();
            helper.assertTrue(progress >= 90, "progress after 100 ticks is " + progress);

            ServerLevel level = helper.getLevel();
            BlockPos pos = helper.absolutePos(CENTER);
            CompoundTag saved = workbench.saveWithFullMetadata(level.registryAccess());
            BlockEntity loaded = BlockEntity.loadStatic(pos, workbench.getBlockState(), saved, level.registryAccess());
            if (!(loaded instanceof LaboratoryWorkbenchBlockEntity reloaded)) {
                helper.fail("loading the saved data gave " + loaded);
                return;
            }
            helper.assertValueEqual(reloaded.energy().getEnergyStored(), workbench.energy().getEnergyStored(), "energy");
            helper.assertValueEqual(reloaded.progress(), progress, "progress");
            helper.assertValueEqual(reloaded.redstoneControl(), RedstoneControl.LOW, "redstone control");
            helper.assertValueEqual(reloaded.owner(), owner, "owner");
            for (int slot = 0; slot < workbench.inventory().getSlots(); slot++) {
                ItemStack expected = workbench.inventory().getStackInSlot(slot);
                ItemStack actual = reloaded.inventory().getStackInSlot(slot);
                helper.assertTrue(ItemStack.matches(expected, actual), "slot " + slot + " holds " + actual + " instead of " + expected);
            }

            // The loaded block entity carries on from the saved progress: the craft finishes in the remaining ticks, not in a full 200.
            level.setBlockEntity(reloaded);
            int remaining = LaboratoryRecipe.DEFAULT_TIME - progress;
            helper.runAfterDelay(remaining + 5, () -> {
                helper.assertTrue(level.getBlockEntity(pos) == reloaded, "the reloaded block entity was replaced");
                ItemStack output = reloaded.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT);
                helper.assertTrue(output.is(QMItems.SILICON.get()), "no silicon " + (remaining + 5) + " ticks after loading; output is " + output);
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void laboratoryWorkbenchWaitsForPower(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = placeWorkbench(helper, CENTER);
        loadSiliconIngredients(workbench);

        helper.runAfterDelay(20, () -> {
            helper.assertTrue(workbench.recipe() != null, "the recipe was not found");
            helper.assertValueEqual(workbench.progress(), 0, "progress without power");
            helper.assertBlockProperty(CENTER, MachineBlock.ACTIVE, false);
            workbench.energy().setEnergy(1_000);
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(workbench.progress() > 0, "no progress with power");
                helper.assertValueEqual(workbench.energy().getEnergyStored(), 1_000 - workbench.progress() * LaboratoryRecipe.DEFAULT_ENERGY_PER_TICK,
                        "energy left after " + workbench.progress() + " ticks of work");
                helper.assertBlockProperty(CENTER, MachineBlock.ACTIVE, true);
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void laboratoryWorkbenchRefusesStrayItems(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = placeWorkbench(helper, CENTER);
        workbench.energy().setEnergy(10_000);
        loadSiliconIngredients(workbench);
        workbench.inventory().setStackInSlot(8, new ItemStack(Items.DIRT));

        helper.runAfterDelay(10, () -> {
            helper.assertTrue(workbench.recipe() == null, "a stray dirt block should block the recipe");
            helper.assertValueEqual(workbench.progress(), 0, "progress");
            workbench.inventory().setStackInSlot(8, ItemStack.EMPTY);
            helper.runAfterDelay(5, () -> {
                helper.assertTrue(workbench.recipe() != null, "the recipe was not found once the dirt was removed");
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void laboratoryWorkbenchGathersAnIngredientFromSeveralSlots(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = placeWorkbench(helper, CENTER);
        workbench.energy().setEnergy(10_000);
        // A hopper spreads items over the slots: 1 + 1 sand make the recipe's 2, and the extra sand stack is not stray.
        workbench.inventory().setStackInSlot(0, new ItemStack(Items.SAND));
        workbench.inventory().setStackInSlot(4, new ItemStack(Items.SAND));
        workbench.inventory().setStackInSlot(5, new ItemStack(Items.SAND, 3));
        workbench.inventory().setStackInSlot(8, new ItemStack(Items.COAL));

        helper.succeedWhen(() -> {
            helper.assertTrue(workbench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT).is(QMItems.SILICON.get()), "no silicon yet");
            int sandLeft = workbench.inventory().getStackInSlot(0).getCount() + workbench.inventory().getStackInSlot(4).getCount()
                    + workbench.inventory().getStackInSlot(5).getCount();
            helper.assertValueEqual(sandLeft, 3, "sand left after one craft");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void shiftClickNeverFillsAnOutputSlot(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = placeWorkbench(helper, CENTER);
        for (int slot = 0; slot < LaboratoryWorkbenchBlockEntity.INPUT_SLOTS; slot++) {
            workbench.inventory().setStackInSlot(slot, new ItemStack(Items.SAND));
        }
        workbench.inventory().insertOutput(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, new ItemStack(QMItems.SILICON.get()), false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(PLAYER_MAIN_FIRST, new ItemStack(QMItems.SILICON.get(), 5));
        AbstractContainerMenu menu = workbench.createMenu(1, player.getInventory(), player);

        menu.clicked(menuSlotOfPlayerMainFirst(), 0, ClickType.QUICK_MOVE, player);
        helper.assertValueEqual(workbench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT).getCount(), 1, "silicon in the output");
        helper.assertValueEqual(player.getInventory().getItem(0).getCount(), 5, "silicon moved to the hotbar instead");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void shiftClickOntoAnInputStackFindsTheRecipe(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = placeWorkbench(helper, CENTER);
        workbench.inventory().setStackInSlot(0, new ItemStack(Items.SAND));
        workbench.inventory().setStackInSlot(1, new ItemStack(Items.COAL));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(PLAYER_MAIN_FIRST, new ItemStack(Items.SAND));
        AbstractContainerMenu menu = workbench.createMenu(1, player.getInventory(), player);

        helper.runAfterDelay(5, () -> {
            helper.assertTrue(workbench.recipe() == null, "a recipe with one sand short");
            menu.clicked(menuSlotOfPlayerMainFirst(), 0, ClickType.QUICK_MOVE, player);
            helper.assertValueEqual(workbench.inventory().getStackInSlot(0).getCount(), 2, "sand topped up in slot 0");
            helper.runAfterDelay(5, () -> {
                helper.assertTrue(workbench.recipe() != null, "the recipe was not found after the shift-click");
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void redstoneControlGatesWork(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = placeWorkbench(helper, CENTER);
        workbench.energy().setEnergy(10_000);
        loadSiliconIngredients(workbench);
        workbench.setRedstoneControl(RedstoneControl.HIGH);
        BlockPos lever = new BlockPos(1, 1, 0);

        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(workbench.progress(), 0, "HIGH without a signal: progress");
            helper.setBlock(lever, Blocks.REDSTONE_BLOCK);
            helper.runAfterDelay(10, () -> {
                int progress = workbench.progress();
                helper.assertTrue(progress > 0, "HIGH with a signal: no progress");
                workbench.setRedstoneControl(RedstoneControl.LOW);
                helper.runAfterDelay(10, () -> {
                    helper.assertValueEqual(workbench.progress(), progress, "LOW with a signal: progress");
                    helper.setBlock(lever, Blocks.AIR);
                    helper.runAfterDelay(10, () -> {
                        int unpowered = workbench.progress();
                        helper.assertTrue(unpowered > progress, "LOW without a signal: no progress");
                        workbench.setRedstoneControl(RedstoneControl.NEVER);
                        helper.runAfterDelay(10, () -> {
                            helper.assertValueEqual(workbench.progress(), unpowered, "NEVER: progress");
                            helper.succeed();
                        });
                    });
                });
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void automationRespectsSlotRoles(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = placeWorkbench(helper, CENTER);
        BasicGeneratorBlockEntity generator = placeGenerator(helper, WEST);
        ServerLevel level = helper.getLevel();
        IItemHandler workbenchItems = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CENTER), Direction.UP);
        IItemHandler generatorItems = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(WEST), Direction.UP);
        helper.assertTrue(workbenchItems != null && generatorItems != null, "item capability missing");

        helper.assertTrue(workbenchItems.insertItem(0, new ItemStack(Items.SAND, 4), false).isEmpty(), "inputs accept items");
        helper.assertValueEqual(workbenchItems.insertItem(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, new ItemStack(Items.SAND), false).getCount(), 1,
                "items refused by the output");
        helper.assertTrue(workbenchItems.extractItem(0, 1, false).isEmpty(), "inputs must not be extracted");
        workbench.inventory().insertOutput(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, new ItemStack(QMItems.SILICON.get(), 3), false);
        helper.assertValueEqual(workbenchItems.extractItem(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, 2, false).getCount(), 2, "silicon extracted");

        int fuel = BasicGeneratorBlockEntity.FUEL_SLOT;
        helper.assertValueEqual(generatorItems.insertItem(fuel, new ItemStack(Items.DIRT), false).getCount(), 1, "dirt refused as fuel");
        helper.assertTrue(generatorItems.insertItem(fuel, new ItemStack(Items.COAL), true).isEmpty(), "coal accepted as fuel");
        generator.inventory().setStackInSlot(fuel, new ItemStack(Items.BUCKET));
        helper.assertTrue(generatorItems.extractItem(fuel, 1, false).is(Items.BUCKET), "the bucket a lava bucket leaves can be extracted");
        generator.inventory().setStackInSlot(fuel, new ItemStack(Items.COAL));
        helper.assertTrue(generatorItems.extractItem(fuel, 1, false).isEmpty(), "fuel must not be extracted");

        IEnergyStorage workbenchEnergy = level.getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(CENTER), Direction.UP);
        IEnergyStorage generatorEnergy = level.getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(WEST), Direction.UP);
        helper.assertTrue(workbenchEnergy != null && workbenchEnergy.canReceive() && !workbenchEnergy.canExtract(), "the workbench only takes energy");
        helper.assertTrue(generatorEnergy != null && generatorEnergy.canExtract() && !generatorEnergy.canReceive(), "the generator only gives energy");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void brokenMachineDropsItsContents(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = placeWorkbench(helper, CENTER);
        workbench.inventory().setStackInSlot(0, new ItemStack(Items.SAND, 5));
        workbench.inventory().insertOutput(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, new ItemStack(QMItems.SILICON.get(), 2), false);

        // GameTestHelper.destroyBlock skips the loot table; break the block as a player would.
        helper.getLevel().destroyBlock(helper.absolutePos(CENTER), true);
        helper.assertItemEntityCountIs(Items.SAND, CENTER, 2.0, 5);
        helper.assertItemEntityCountIs(QMItems.SILICON.get(), CENTER, 2.0, 2);
        helper.assertItemEntityPresent(QMItems.LABORATORY_WORKBENCH.get(), CENTER, 2.0);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void menuActionsAreCheckedOnTheServer(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = placeWorkbench(helper, CENTER);
        BlockPos pos = helper.absolutePos(CENTER);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            player.moveTo(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 2.5);
            // Open the server-side menu directly: ServerPlayer.openMenu would also send the open-screen payload, which
            // the mock player's connection has not negotiated.
            int containerId = 7;
            player.containerMenu = workbench.createMenu(containerId, player.getInventory(), player);

            MenuActionPayload.dispatch(new SetRedstoneControlPayload(containerId + 1, RedstoneControl.NEVER), player);
            helper.assertValueEqual(workbench.redstoneControl(), RedstoneControl.IGNORED, "after an action for another menu");
            MenuActionPayload.dispatch(new SetRedstoneControlPayload(containerId, RedstoneControl.HIGH), player);
            helper.assertValueEqual(workbench.redstoneControl(), RedstoneControl.HIGH, "after a valid action");
            player.moveTo(pos.getX() + 100.5, pos.getY() + 1, pos.getZ() + 0.5);
            MenuActionPayload.dispatch(new SetRedstoneControlPayload(containerId, RedstoneControl.LOW), player);
            helper.assertValueEqual(workbench.redstoneControl(), RedstoneControl.HIGH, "after an action from out of reach");
        } finally {
            player.containerMenu = player.inventoryMenu;
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aRecipesCostLineGivesSecondsAndTotalEnergy(GameTestHelper helper) {
        List<SizedIngredient> sand = List.of(SizedIngredient.of(Items.SAND, 1));
        ItemStack silicon = new ItemStack(QMItems.SILICON.get());
        helper.assertValueEqual(costArguments(new LaboratoryRecipe(sand, silicon, 200, 20, Optional.empty())), List.of("10", "4000"), "200 t at 20 FE/t");
        helper.assertValueEqual(costArguments(new LaboratoryRecipe(sand, silicon, 30, 15, Optional.empty())), List.of("1.5", "450"), "30 t at 15 FE/t");
        helper.succeed();
    }

    private static List<Object> costArguments(LaboratoryRecipe recipe) {
        Component cost = recipe.cost();
        if (!(cost.getContents() instanceof TranslatableContents contents) || !contents.getKey().equals(QMLang.RECIPE_COST.key())) {
            throw new GameTestAssertException("the cost line is not " + QMLang.RECIPE_COST + ": " + cost);
        }
        return List.of(contents.getArgs());
    }

    private static BasicGeneratorBlockEntity placeGenerator(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, QMBlocks.BASIC_GENERATOR.get());
        return helper.getBlockEntity(pos);
    }

    private static LaboratoryWorkbenchBlockEntity placeWorkbench(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, QMBlocks.LABORATORY_WORKBENCH.get());
        return helper.getBlockEntity(pos);
    }

    /**
     * The workbench menu's slot showing {@link #PLAYER_MAIN_FIRST}: the main inventory follows the machine's slots.
     */
    private static int menuSlotOfPlayerMainFirst() {
        return LaboratoryWorkbenchBlockEntity.SLOTS.size();
    }

    private static void loadSiliconIngredients(LaboratoryWorkbenchBlockEntity workbench) {
        workbench.inventory().setStackInSlot(0, new ItemStack(Items.SAND, 2));
        workbench.inventory().setStackInSlot(1, new ItemStack(Items.COAL));
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void shiftClickingPartOfAnInputOutStopsTheRecipe(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity bench = placeWorkbench(helper, CENTER);
        bench.inventory().setStackInSlot(0, new ItemStack(Items.SAND, 2));
        bench.inventory().setStackInSlot(1, new ItemStack(Items.CHARCOAL));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }
        player.getInventory().setItem(1, new ItemStack(Items.SAND, 63));
        AbstractContainerMenu menu = bench.createMenu(1, player.getInventory(), player);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(bench.recipe() != null, "two sand and charcoal make no recipe");
            menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
            helper.assertValueEqual(bench.inventory().getStackInSlot(0).getCount(), 1, "sand left after the shift-click");
            bench.energy().setEnergy(5000);
            helper.runAfterDelay(10, () -> {
                helper.assertValueEqual(bench.energy().getEnergyStored(), 5000, "FE after 10 ticks with one sand, progress " + bench.progress());
                helper.succeed();
            });
        });
    }
}
